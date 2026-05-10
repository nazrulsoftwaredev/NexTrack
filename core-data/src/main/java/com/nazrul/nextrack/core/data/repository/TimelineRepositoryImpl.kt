package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.TimelineDao
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TimelineRepositoryImpl @Inject constructor(
    private val dao: TimelineDao
) : TimelineRepository {
    override fun getAllTimelineEntries(): Flow<List<TimelineEntry>> {
        return dao.getAllTimelineEntries().map { list -> list.map { it.toModel() } }
    }

    override suspend fun insertTimelineEntry(entry: TimelineEntry) {
        dao.insertTimelineEntry(entry.toEntity())
    }

    override suspend fun deleteTimelineEntry(entry: TimelineEntry) {
        dao.deleteTimelineEntry(entry.toEntity())
    }
}
