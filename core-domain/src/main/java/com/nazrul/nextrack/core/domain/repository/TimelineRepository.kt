package com.nazrul.nextrack.core.domain.repository

import androidx.paging.PagingData
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import kotlinx.coroutines.flow.Flow

interface TimelineRepository {
    fun getAllTimelineEntries(): Flow<List<TimelineEntry>>
    fun getRecentTimelineEntries(limit: Int): Flow<List<TimelineEntry>>
    fun getTimelineEntriesPaged(type: String? = null, startTime: Long? = null, endTime: Long? = null, search: String? = null): Flow<PagingData<TimelineEntry>>
    fun getDaysWithData(): Flow<Set<Int>>
    suspend fun insertTimelineEntry(entry: TimelineEntry)
    suspend fun deleteTimelineEntry(entry: TimelineEntry)
    suspend fun deleteOldEntries(before: Long): Int
}
