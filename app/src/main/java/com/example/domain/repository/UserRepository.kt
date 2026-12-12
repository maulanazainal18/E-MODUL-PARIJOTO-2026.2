package com.example.domain.repository

import com.example.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Hasil pembacaan profil pengguna pada koleksi Firestore `users/{uid}`.
 */
sealed interface UserProfileLookup {
    data object NotFound : UserProfileLookup
    data class InvalidRole(val rawRole: String) : UserProfileLookup
    data class Found(val user: User) : UserProfileLookup
}

/**
 * Repositori khusus pengelolaan profil pengguna dari Firestore `users/{uid}`.
 * Aplikasi tidak pernah membuat profil otomatis dan tidak pernah mengubah role/isApproved dari klien.
 */
interface UserRepository {
    suspend fun getUserProfile(uid: String): Result<UserProfileLookup>
    fun observeUserProfile(uid: String): Flow<UserProfileLookup>
    suspend fun updateBasicProfile(
        uid: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit>
}
