package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.UserRole
import com.example.domain.repository.AccessDeniedReason
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.AuthSessionState
import com.example.domain.repository.UserProfileLookup
import com.example.domain.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: FirebaseAuth,
    private val userRepository: UserRepository
) : AuthRepository {

    private val refreshTrigger = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    private fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val sessionState: Flow<AuthSessionState> =
        combine(authStateFlow().distinctUntilChanged(), refreshTrigger) { user, _ -> user }
            .flatMapLatest { firebaseUser ->
                if (firebaseUser == null) {
                    flowOf(AuthSessionState.Unauthenticated)
                } else {
                    observeApprovedSession(firebaseUser)
                }
            }

    private fun observeApprovedSession(firebaseUser: FirebaseUser): Flow<AuthSessionState> {
        val uid = firebaseUser.uid
        val email = firebaseUser.email?.trim()?.lowercase().orEmpty()
        val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: email
        val photoUrl = firebaseUser.photoUrl?.toString()

        if (email.isBlank() || !firebaseUser.isEmailVerified) {
            return flowOf(
                AuthSessionState.AccessDenied(
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    photoUrl = photoUrl,
                    reason = AccessDeniedReason.UNVERIFIED_EMAIL,
                    message = "Email Google Anda belum terverifikasi sehingga tidak dapat mengakses E-Modul Parijoto."
                )
            )
        }

        val path = "${FirestoreCollections.USERS}/$uid"
        return userRepository.observeUserProfile(uid)
            .map { lookup ->
                val tokenCheck = runCatching { firebaseUser.getIdToken(false).await() }
                val tokenErr = tokenCheck.exceptionOrNull()
                if (tokenErr != null && isTokenExpiredError(tokenErr)) {
                    auth.signOut()
                    return@map AuthSessionState.Unauthenticated
                }
                evaluateUserAccess(
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    photoUrl = photoUrl,
                    emailVerified = firebaseUser.isEmailVerified,
                    lookup = lookup
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                if (isTokenExpiredError(rootError)) {
                    auth.signOut()
                    emit(
                        AuthSessionState.Error(
                            "Sesi login Google Anda telah kedaluwarsa atau dicabut. Silakan keluar dan masuk kembali."
                        )
                    )
                    return@catch
                }
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(rootError, OperationType.GET, path)
                }
                emit(
                    AuthSessionState.Error(
                        rootError.localizedMessage
                            ?: "Gagal memeriksa profil pengguna di Firestore."
                    )
                )
            }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSessionState> = try {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        val firebaseUser = result.user
            ?: return Result.failure(IllegalStateException("Akun Google tidak tersedia setelah autentikasi."))
        val state = verifyCurrentUserOnce(firebaseUser)
        refreshTrigger.tryEmit(Unit)
        Result.success(state)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Gagal masuk dengan token Google", e)
        Result.failure(e)
    }

    override suspend fun refreshApprovalStatus(): Result<AuthSessionState> = try {
        val firebaseUser = auth.currentUser
        if (firebaseUser == null) {
            Result.success(AuthSessionState.Unauthenticated)
        } else {
            val tokenRefresh = runCatching { firebaseUser.getIdToken(true).await() }
            val tokenErr = tokenRefresh.exceptionOrNull()
            if (tokenErr != null && isTokenExpiredError(tokenErr)) {
                auth.signOut()
                refreshTrigger.tryEmit(Unit)
                return Result.failure(
                    IllegalStateException("Sesi login Google telah kedaluwarsa. Silakan masuk kembali.")
                )
            }
            val state = verifyCurrentUserOnce(firebaseUser)
            refreshTrigger.tryEmit(Unit)
            Result.success(state)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (isTokenExpiredError(e)) {
            auth.signOut()
            refreshTrigger.tryEmit(Unit)
        }
        Result.failure(e)
    }

    override suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Gagal membersihkan status Credential Manager: ${e.message}")
            } finally {
                auth.signOut()
                refreshTrigger.tryEmit(Unit)
            }
        }
    }

    private suspend fun verifyCurrentUserOnce(firebaseUser: FirebaseUser): AuthSessionState {
        val uid = firebaseUser.uid
        val email = firebaseUser.email?.trim()?.lowercase().orEmpty()
        val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: email
        val photoUrl = firebaseUser.photoUrl?.toString()

        if (email.isBlank() || !firebaseUser.isEmailVerified) {
            return evaluateUserAccess(
                uid = uid,
                email = email,
                displayName = displayName,
                photoUrl = photoUrl,
                emailVerified = false,
                lookup = UserProfileLookup.NotFound
            )
        }

        val lookupResult = userRepository.getUserProfile(uid)
        return lookupResult.fold(
            onSuccess = { lookup ->
                evaluateUserAccess(
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    photoUrl = photoUrl,
                    emailVerified = true,
                    lookup = lookup
                )
            },
            onFailure = { error ->
                if (isTokenExpiredError(error)) {
                    auth.signOut()
                    AuthSessionState.Unauthenticated
                } else {
                    AuthSessionState.Error(
                        error.localizedMessage ?: "Gagal membaca profil pengguna dari Firestore."
                    )
                }
            }
        )
    }

    companion object {
        private const val TAG = "FirebaseAuthRepo"

        /**
         * Fungsi murni evaluasi akses berdasarkan profil `users/{uid}`.
         * Tidak pernah membuat akun otomatis jika profil tidak ditemukan atau `isApproved = false`.
         */
        fun evaluateUserAccess(
            uid: String,
            email: String,
            displayName: String,
            photoUrl: String?,
            emailVerified: Boolean,
            lookup: UserProfileLookup
        ): AuthSessionState {
            if (email.isBlank() || !emailVerified) {
                return AuthSessionState.AccessDenied(
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    photoUrl = photoUrl,
                    reason = AccessDeniedReason.UNVERIFIED_EMAIL,
                    message = "Email akun Google tidak valid atau belum terverifikasi."
                )
            }

            return when (lookup) {
                is UserProfileLookup.NotFound -> AuthSessionState.AccessDenied(
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    photoUrl = photoUrl,
                    reason = AccessDeniedReason.PROFILE_NOT_FOUND,
                    message = "Profil pengguna belum terdaftar di Firestore (users/$uid). Aplikasi tidak membuat akun guru atau murid secara otomatis."
                )

                is UserProfileLookup.InvalidRole -> AuthSessionState.AccessDenied(
                    uid = uid,
                    email = email,
                    displayName = displayName,
                    photoUrl = photoUrl,
                    reason = AccessDeniedReason.INVALID_ROLE,
                    message = "Role '${lookup.rawRole}' tidak diizinkan. Sistem hanya menerima role TEACHER atau STUDENT."
                )

                is UserProfileLookup.Found -> {
                    val user = lookup.user
                    when {
                        !user.isApproved -> AuthSessionState.AccessDenied(
                            uid = uid,
                            email = user.email.ifBlank { email },
                            displayName = user.displayName.ifBlank { displayName },
                            photoUrl = user.photoUrl ?: photoUrl,
                            reason = AccessDeniedReason.NOT_APPROVED,
                            message = "Akun Anda berstatus nonaktif atau belum disetujui sekolah (isApproved = false)."
                        )

                        user.role != UserRole.TEACHER && user.role != UserRole.STUDENT -> AuthSessionState.AccessDenied(
                            uid = uid,
                            email = user.email.ifBlank { email },
                            displayName = user.displayName.ifBlank { displayName },
                            photoUrl = user.photoUrl ?: photoUrl,
                            reason = AccessDeniedReason.INVALID_ROLE,
                            message = "Role akun tidak valid untuk aplikasi ini."
                        )

                        else -> AuthSessionState.Authenticated(user)
                    }
                }
            }
        }

        fun isTokenExpiredError(error: Throwable): Boolean {
            return generateSequence(error) { it.cause }.any { err ->
                when (err) {
                    is FirebaseAuthInvalidUserException,
                    is FirebaseAuthInvalidCredentialsException -> true
                    is FirebaseAuthException -> err.errorCode in setOf(
                        "ERROR_USER_TOKEN_EXPIRED",
                        "ERROR_USER_DISABLED",
                        "ERROR_USER_NOT_FOUND",
                        "ERROR_INVALID_USER_TOKEN",
                        "ERROR_TOKEN_REFRESH_FAILED"
                    )
                    is FirebaseFirestoreException -> err.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
                    else -> {
                        val msg = err.message.orEmpty().lowercase()
                        msg.contains("token expired") ||
                            msg.contains("user token has expired") ||
                            msg.contains("unauthenticated")
                    }
                }
            }
        }
    }
}
