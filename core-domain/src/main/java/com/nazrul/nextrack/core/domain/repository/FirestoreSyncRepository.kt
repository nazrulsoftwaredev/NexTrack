package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.sync.SyncStatus
import kotlinx.coroutines.flow.Flow

interface FirestoreSyncRepository {
    val syncStatus: Flow<SyncStatus>
    suspend fun backupToFirestore(): Result<Unit>
    suspend fun restoreFromFirestore(): Result<Unit>
    suspend fun initialSync(): Result<Unit>
    suspend fun deleteAllUserData(): Result<Unit>
    fun startRealtimeSync()
    fun stopRealtimeSync()
}
