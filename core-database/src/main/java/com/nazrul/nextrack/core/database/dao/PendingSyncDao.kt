package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.PendingSyncActionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync_actions ORDER BY createdAt ASC")
    suspend fun getAllPending(): List<PendingSyncActionEntity>

    @Query("SELECT COUNT(*) FROM pending_sync_actions")
    fun getPendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(action: PendingSyncActionEntity)

    @Delete
    suspend fun delete(action: PendingSyncActionEntity)

    @Query("DELETE FROM pending_sync_actions WHERE collection = :collection AND documentId = :documentId")
    suspend fun deleteByCollectionAndDocId(collection: String, documentId: String)

    @Query("DELETE FROM pending_sync_actions")
    suspend fun clearAll()
}
