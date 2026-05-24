package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.nazrul.nextrack.core.database.entity.TimelineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimelineDao {
    @Query("SELECT * FROM activity_timeline ORDER BY timestamp DESC")
    fun getAllTimelineEntries(): Flow<List<TimelineEntity>>

    @Query("SELECT * FROM activity_timeline ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentTimelineEntries(limit: Int): Flow<List<TimelineEntity>>

    @Query("""
        SELECT * FROM activity_timeline 
        WHERE (:type IS NULL OR type = :type)
        AND (:startTime IS NULL OR timestamp >= :startTime)
        AND (:endTime IS NULL OR timestamp <= :endTime)
        AND (:search IS NULL OR title LIKE '%' || :search || '%' OR content LIKE '%' || :search || '%')
        ORDER BY timestamp DESC
    """)
    fun getTimelineEntriesPaged(
        type: String? = null,
        startTime: Long? = null,
        endTime: Long? = null,
        search: String? = null
    ): PagingSource<Int, TimelineEntity>

    @Query("SELECT DISTINCT CAST(timestamp / 86400000 AS INTEGER) FROM activity_timeline")
    fun getDaysWithData(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimelineEntry(entry: TimelineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimelineEntries(entries: List<TimelineEntity>)

    @Delete
    suspend fun deleteTimelineEntry(entry: TimelineEntity)

    @Query("DELETE FROM activity_timeline WHERE timestamp < :before")
    suspend fun deleteOldEntries(before: Long): Int
}
