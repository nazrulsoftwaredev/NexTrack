package com.nazrul.nextrack.core.domain.repository

import kotlinx.coroutines.flow.Flow

sealed class SyncStatus {
    object Idle : SyncStatus()
    object Syncing : SyncStatus()
    data class Success(val timestamp: Long) : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}

interface FirestoreSyncRepository {
    val syncStatus: Flow<SyncStatus>
    suspend fun backupToFirestore(): Result<Unit>
    suspend fun restoreFromFirestore(): Result<Unit>
    suspend fun initialSync(): Result<Unit>
    suspend fun deleteAllUserData(): Result<Unit>
    fun startRealtimeSync()
    fun stopRealtimeSync()
}
