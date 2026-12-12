package com.example.domain.repository

import com.example.domain.model.User
import kotlinx.coroutines.flow.Flow

enum class AccessDeniedReason {
    PROFILE_NOT_FOUND,
    NOT_APPROVED,
    INVALID_ROLE,
    UNVERIFIED_EMAIL
}

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class AccessDenied(
        val uid: String,
        val email: String,
        val displayName: String,
        val photoUrl: String?,
        val reason: AccessDeniedReason,
        val message: String
    ) : AuthSessionState

    data class Authenticated(val user: User) : AuthSessionState
    data class Error(val message: String) : AuthSessionState
}

/**
 * Antarmuka repositori autentikasi agar mudah diuji dan tidak bergantung langsung pada UI.
 * Role dan status persetujuan hanya dibaca dari dokumen Firestore `users/{uid}` milik sekolah.
 */
interface AuthRepository {
    val sessionState: Flow<AuthSessionState>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSessionState>
    suspend fun refreshApprovalStatus(): Result<AuthSessionState>
    suspend fun signOut()
}
