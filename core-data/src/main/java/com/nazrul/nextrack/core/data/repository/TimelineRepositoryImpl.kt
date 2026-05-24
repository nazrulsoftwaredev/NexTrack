package com.nazrul.nextrack.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.TimelineDao
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.repository.TimelineRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TimelineRepositoryImpl @Inject constructor(
    private val dao: TimelineDao,
    private val syncTrigger: SyncTrigger
) : TimelineRepository {
    override fun getAllTimelineEntries(): Flow<List<TimelineEntry>> {
        return dao.getAllTimelineEntries().map { list -> list.map { it.toModel() } }
    }

    override fun getRecentTimelineEntries(limit: Int): Flow<List<TimelineEntry>> {
        return dao.getRecentTimelineEntries(limit).map { list -> list.map { it.toModel() } }
    }

    override fun getTimelineEntriesPaged(type: String?, startTime: Long?, endTime: Long?, search: String?): Flow<PagingData<TimelineEntry>> {
        return Pager(
            config = PagingConfig(pageSize = 30, prefetchDistance = 10),
            pagingSourceFactory = { dao.getTimelineEntriesPaged(type, startTime, endTime, search) }
        ).flow.map { pagingData -> pagingData.map { it.toModel() } }
    }

    override fun getDaysWithData(): Flow<Set<Int>> {
        return dao.getDaysWithData().map { it.toSet() }
    }

    override suspend fun insertTimelineEntry(entry: TimelineEntry) {
        val id = dao.insertTimelineEntry(entry.toEntity())
        syncTrigger.onDataChanged("timeline", id.toString(), mapOf(
            "id" to id, "title" to entry.title, "content" to entry.content,
            "type" to entry.type, "timestamp" to entry.timestamp, "linkedId" to entry.linkedId
        ))
    }

    override suspend fun deleteTimelineEntry(entry: TimelineEntry) {
        dao.deleteTimelineEntry(entry.toEntity())
        syncTrigger.onDataDeleted("timeline", entry.id.toString())
    }

    override suspend fun deleteOldEntries(before: Long): Int {
        return dao.deleteOldEntries(before)
    }
}
