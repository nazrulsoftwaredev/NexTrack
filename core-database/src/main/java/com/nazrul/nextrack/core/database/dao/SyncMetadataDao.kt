package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.SyncMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncMetadataDao {
    @Query("SELECT * FROM sync_metadata WHERE collection = :collection")
    suspend fun getForCollection(collection: String): SyncMetadataEntity?

    @Query("SELECT * FROM sync_metadata")
    fun observeAll(): Flow<List<SyncMetadataEntity>>

    @Query("SELECT lastSyncTimestamp FROM sync_metadata WHERE collection = :collection")
    suspend fun getLastSyncTimestamp(collection: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: SyncMetadataEntity)

    @Query("UPDATE sync_metadata SET lastSuccessfulUpload = :timestamp WHERE collection = :collection")
    suspend fun updateLastUpload(collection: String, timestamp: Long)

    @Query("UPDATE sync_metadata SET lastSuccessfulDownload = :timestamp, documentCount = :count WHERE collection = :collection")
    suspend fun updateLastDownload(collection: String, timestamp: Long, count: Int)

    @Query("UPDATE sync_metadata SET lastError = :error, lastErrorTimestamp = :timestamp WHERE collection = :collection")
    suspend fun updateError(collection: String, error: String, timestamp: Long)

    @Query("DELETE FROM sync_metadata")
    suspend fun clearAll()
}
