package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.AuthState
import com.nazrul.nextrack.core.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val authState: Flow<AuthState>
    val currentUser: User?
    suspend fun signInWithGoogle(idToken: String): Result<User>
    suspend fun signOut()
    suspend fun updateDisplayName(name: String): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
    suspend fun deleteAccountWithReauth(idToken: String): Result<Unit>
}
