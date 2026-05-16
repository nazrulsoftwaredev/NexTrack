package com.nazrul.nextrack.core.sync.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.nazrul.nextrack.core.domain.model.AuthState
import com.nazrul.nextrack.core.domain.model.User
import com.nazrul.nextrack.core.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import com.nazrul.nextrack.core.domain.repository.LocalDataCleaner
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val localDataCleaner: LocalDataCleaner,
    private val firestoreSyncRepository: com.nazrul.nextrack.core.domain.repository.FirestoreSyncRepository
) : AuthRepository {

    override val authState: Flow<AuthState> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            trySend(
                if (user != null) AuthState.Authenticated(user.toDomainUser())
                else AuthState.Unauthenticated
            )
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    override val currentUser: User?
        get() = firebaseAuth.currentUser?.toDomainUser()

    override suspend fun signInWithGoogle(idToken: String): Result<User> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val user = result.user?.toDomainUser()
                ?: return Result.failure(Exception("Sign-in succeeded but user is null"))
            Result.success(user)
        } catch (e: Exception) {
            Timber.e(e, "Google sign-in failed")
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        withContext(NonCancellable) {
            localDataCleaner.clearAll()
        }
        firebaseAuth.signOut()
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> = try {
        val profileUpdates = com.google.firebase.auth.userProfileChangeRequest { displayName = name }
        firebaseAuth.currentUser?.updateProfile(profileUpdates)?.await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    override suspend fun updatePhotoUrl(url: String): Result<Unit> = try {
        val profileUpdates = com.google.firebase.auth.userProfileChangeRequest { photoUri = android.net.Uri.parse(url) }
        firebaseAuth.currentUser?.updateProfile(profileUpdates)?.await()
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            // 1. Delete all Firestore data while still authenticated
            // Optimized to be faster in FirestoreSyncRepositoryImpl
            val firestoreResult = firestoreSyncRepository.deleteAllUserData()
            if (firestoreResult.isFailure) {
                return Result.failure(
                    firestoreResult.exceptionOrNull() ?: Exception("Failed to delete cloud data")
                )
            }

            // 2. Delete Firebase Auth account
            // This may throw FirebaseAuthRecentLoginRequiredException if the user has not logged in recently
            firebaseAuth.currentUser?.delete()?.await()

            // 3. Clear local database and stop workers (only if Auth deletion succeeded)
            withContext(NonCancellable) {
                localDataCleaner.clearAll()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Account deletion failed")
            val message = when (e) {
                is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException ->
                    "Sensitive operations require recent login. Please sign out and sign in again before deleting your account."
                else -> e.message ?: "Unknown error occurred"
            }
            Result.failure(Exception(message))
        }
    }

    private fun com.google.firebase.auth.FirebaseUser.toDomainUser() = User(
        uid = uid,
        displayName = displayName,
        email = email,
        photoUrl = photoUrl?.toString()
    )
}
