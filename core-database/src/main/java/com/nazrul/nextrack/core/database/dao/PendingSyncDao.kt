package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.PendingSyncActionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync_actions WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getAllPending(): List<PendingSyncActionEntity>

    @Query("SELECT * FROM pending_sync_actions WHERE status = 'PENDING' AND nextRetryAt <= :now ORDER BY createdAt ASC")
    suspend fun getRetryableActions(now: Long): List<PendingSyncActionEntity>

    @Query("SELECT COUNT(*) FROM pending_sync_actions WHERE status != 'DEAD_LETTER'")
    fun getPendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_sync_actions WHERE status = 'DEAD_LETTER'")
    suspend fun getDeadLetterCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(action: PendingSyncActionEntity)

    @Delete
    suspend fun delete(action: PendingSyncActionEntity)

    @Query("DELETE FROM pending_sync_actions WHERE collection = :collection AND documentId = :documentId")
    suspend fun deleteByCollectionAndDocId(collection: String, documentId: String)

    @Query("UPDATE pending_sync_actions SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM pending_sync_actions WHERE status = 'DEAD_LETTER'")
    suspend fun clearDeadLetters()

    @Query("DELETE FROM pending_sync_actions")
    suspend fun clearAll()
}
