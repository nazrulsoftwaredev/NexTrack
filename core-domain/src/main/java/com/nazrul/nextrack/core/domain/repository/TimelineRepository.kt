package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.TimelineEntry
import kotlinx.coroutines.flow.Flow

interface TimelineRepository {
    fun getAllTimelineEntries(): Flow<List<TimelineEntry>>
    suspend fun insertTimelineEntry(entry: TimelineEntry)
    suspend fun deleteTimelineEntry(entry: TimelineEntry)
}
