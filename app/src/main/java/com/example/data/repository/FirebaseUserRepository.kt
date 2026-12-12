package com.example.data.repository

import com.example.data.remote.FirestoreCollections
import com.example.data.remote.OperationType
import com.example.data.remote.UserDto
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.UserRole
import com.example.domain.repository.UserProfileLookup
import com.example.domain.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseUserRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : UserRepository {

    override suspend fun getUserProfile(uid: String): Result<UserProfileLookup> {
        if (uid.isBlank()) {
            return Result.success(UserProfileLookup.NotFound)
        }
        val path = "${FirestoreCollections.USERS}/$uid"
        return try {
            val snapshot = db.collection(FirestoreCollections.USERS)
                .document(uid)
                .get()
                .await()
            Result.success(mapSnapshot(snapshot))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override fun observeUserProfile(uid: String): Flow<UserProfileLookup> = flow {
        if (uid.isBlank()) {
            emit(UserProfileLookup.NotFound)
            return@flow
        }
        val path = "${FirestoreCollections.USERS}/$uid"
        db.collection(FirestoreCollections.USERS)
            .document(uid)
            .snapshots()
            .map { snapshot -> mapSnapshot(snapshot) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
            .collect { lookup -> emit(lookup) }
    }

    override suspend fun updateBasicProfile(
        uid: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != uid) {
            return Result.failure(IllegalStateException("Pengguna tidak memiliki sesi aktif untuk memperbarui profil."))
        }
        val cleanName = displayName.trim()
        if (cleanName.isEmpty() || cleanName.length > 100) {
            return Result.failure(IllegalArgumentException("Nama tampilan harus 1 sampai 100 karakter."))
        }
        val docRef = db.collection(FirestoreCollections.USERS).document(uid)
        return try {
            docRef.update(UserDto.toProfileUpdateMap(cleanName, photoUrl)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun mapSnapshot(snapshot: DocumentSnapshot): UserProfileLookup {
        if (!snapshot.exists()) return UserProfileLookup.NotFound
        val dto = snapshot.toObject(
            UserDto::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: return UserProfileLookup.NotFound
        val parsedRole = UserRole.fromRaw(dto.role)
            ?: return UserProfileLookup.InvalidRole(dto.role)
        val rawApproved = snapshot.getBoolean("isApproved")
        val domainUser = dto.toDomain(rawIsApproved = rawApproved)
            ?: return UserProfileLookup.InvalidRole(parsedRole.name)
        return UserProfileLookup.Found(domainUser)
    }
}
