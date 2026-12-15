package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.AuthSessionState
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiFlags(
    val isSigningIn: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AuthSessionState.Loading
        )

    private val _uiFlags = MutableStateFlow(AuthUiFlags())
    val uiFlags: StateFlow<AuthUiFlags> = _uiFlags.asStateFlow()

    private var autoSignInAttempted = false

    fun attemptAutoSignIn(context: Context) {
        if (autoSignInAttempted) return
        autoSignInAttempted = true
        val activity = context.findActivity() ?: return
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
            ?: return

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        viewModelScope.launch {
            try {
                val credential = CredentialManager.create(context)
                    .getCredential(activity, request)
                    .credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    authRepository.signInWithGoogleIdToken(token)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Silent auto-login gagal secara normal jika belum ada kredensial tersimpan
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        val activity = context.findActivity()
        if (activity == null) {
            _uiFlags.value = AuthUiFlags(
                isSigningIn = false,
                errorMessage = "Tidak dapat membuka Google Sign-In tanpa konteks Activity."
            )
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _uiFlags.value = AuthUiFlags(
                isSigningIn = false,
                errorMessage = "Konfigurasi default_web_client_id belum tersedia di google-services.json."
            )
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        _uiFlags.value = AuthUiFlags(isSigningIn = true, errorMessage = null)

        viewModelScope.launch {
            try {
                val credential = CredentialManager.create(context)
                    .getCredential(activity, request)
                    .credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val result = authRepository.signInWithGoogleIdToken(token)
                    _uiFlags.value = result.fold(
                        onSuccess = { AuthUiFlags(isSigningIn = false, errorMessage = null) },
                        onFailure = { err ->
                            AuthUiFlags(
                                isSigningIn = false,
                                errorMessage = err.localizedMessage ?: "Gagal masuk ke Firebase."
                            )
                        }
                    )
                } else {
                    _uiFlags.value = AuthUiFlags(
                        isSigningIn = false,
                        errorMessage = "Jenis kredensial Google tidak sesuai."
                    )
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In dibatalkan atau ditutup: ${e.message}", e)
                _uiFlags.value = AuthUiFlags(isSigningIn = false, errorMessage = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In gagal", e)
                _uiFlags.value = AuthUiFlags(
                    isSigningIn = false,
                    errorMessage = e.localizedMessage ?: "Gagal melakukan Google Sign-In."
                )
            }
        }
    }

    fun refreshApproval() {
        viewModelScope.launch {
            _uiFlags.value = _uiFlags.value.copy(isSigningIn = true, errorMessage = null)
            val result = authRepository.refreshApprovalStatus()
            _uiFlags.value = result.fold(
                onSuccess = { AuthUiFlags(isSigningIn = false, errorMessage = null) },
                onFailure = { err ->
                    val message = if (com.example.data.repository.FirebaseAuthRepository.isTokenExpiredError(err)) {
                        "Sesi login Google Anda telah kedaluwarsa. Silakan masuk kembali dengan Google."
                    } else {
                        err.localizedMessage ?: "Gagal memeriksa status persetujuan."
                    }
                    AuthUiFlags(
                        isSigningIn = false,
                        errorMessage = message
                    )
                }
            )
        }
    }

    fun signOut() {
        autoSignInAttempted = true
        viewModelScope.launch {
            _uiFlags.value = AuthUiFlags(isSigningIn = true, errorMessage = null)
            authRepository.signOut()
            _uiFlags.value = AuthUiFlags(isSigningIn = false, errorMessage = null)
        }
    }

    fun clearError() {
        _uiFlags.value = _uiFlags.value.copy(errorMessage = null)
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
