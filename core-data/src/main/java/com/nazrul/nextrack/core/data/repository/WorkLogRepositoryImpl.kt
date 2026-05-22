package com.nazrul.nextrack.core.data.repository

import androidx.paging.PagingSource
import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.WorkLogDao
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WorkLogRepositoryImpl @Inject constructor(
    private val dao: WorkLogDao,
    private val syncTrigger: SyncTrigger
) : WorkLogRepository {
    override fun getAllWorkLogs(): Flow<List<WorkLog>> {
        return dao.getAllWorkLogs().map { list -> list.map { it.toModel() } }
    }

    override suspend fun getWorkLogById(id: Long): WorkLog? {
        return dao.getWorkLogById(id)?.toModel()
    }

    override fun getWorkLogFlow(id: Long): Flow<WorkLog?> {
        return dao.getWorkLogFlow(id).map { it?.toModel() }
    }

    override fun getWorkLogsByClient(networkEntityId: Long): Flow<List<WorkLog>> {
        return dao.getWorkLogsByClient(networkEntityId).map { list -> list.map { it.toModel() } }
    }

    override fun getTopClients(limit: Int): Flow<List<ClientInsight>> {
        return dao.getTopClients(limit).map { list ->
            list.map { ClientInsight(clientName = it.clientName ?: "Unknown", totalWorkCount = it.totalWorkCount, totalIncome = it.totalIncome) }
        }
    }

    override fun getWorkLogsByDateRange(start: Long, end: Long): Flow<List<WorkLog>> {
        return dao.getWorkLogsByDateRange(start, end).map { list -> list.map { it.toModel() } }
    }

    override fun getWorkLogsFilteredPaged(
        status: String?,
        category: String?,
        clientId: Long?,
        fromDate: Long?,
        toDate: Long?,
        minIncome: Double?,
        maxIncome: Double?,
        search: String?,
        sortBy: String
    ): PagingSource<Int, WorkLog> {
        return object : PagingSource<Int, WorkLog>() {
            private val delegate = dao.getWorkLogsFilteredPaged(status, category, clientId, fromDate, toDate, minIncome, maxIncome, search, sortBy)

            init {
                delegate.registerInvalidatedCallback { invalidate() }
            }

            override fun getRefreshKey(state: androidx.paging.PagingState<Int, WorkLog>): Int? = 
                state.anchorPosition

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, WorkLog> {
                return when (val result = delegate.load(params)) {
                    is LoadResult.Page -> LoadResult.Page(result.data.map { it.toModel() }, result.prevKey, result.nextKey)
                    is LoadResult.Error -> LoadResult.Error(result.throwable)
                    is LoadResult.Invalid -> LoadResult.Invalid()
                }
            }
        }
    }

    override fun searchWorkLogsFts(query: String): PagingSource<Int, WorkLog> {
        return object : PagingSource<Int, WorkLog>() {
            private val delegate = dao.searchWorkLogsFts(query)

            init {
                delegate.registerInvalidatedCallback { invalidate() }
            }

            override fun getRefreshKey(state: androidx.paging.PagingState<Int, WorkLog>): Int? = 
                state.anchorPosition

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, WorkLog> {
                return when (val result = delegate.load(params)) {
                    is LoadResult.Page -> LoadResult.Page(result.data.map { it.toModel() }, result.prevKey, result.nextKey)
                    is LoadResult.Error -> LoadResult.Error(result.throwable)
                    is LoadResult.Invalid -> LoadResult.Invalid()
                }
            }
        }
    }

    override fun getStatusCounts(): Flow<Map<String, Int>> {
        return dao.getStatusCounts().map { list -> list.associate { it.status to it.count } }
    }

    override fun getTotalProfit(): Flow<Double?> = dao.getTotalProfit()

    override fun getTotalCount(): Flow<Int> = dao.getTotalCount()

    override fun getOverdueCount(today: Long): Flow<Int> = dao.getOverdueCount(today)

    override fun getTodayCount(todayStart: Long, todayEnd: Long): Flow<Int> = dao.getTodayCount(todayStart, todayEnd)

    override fun getUnpaidTotal(): Flow<Double?> = dao.getUnpaidTotal()

    override fun getEmergencyCount(): Flow<Int> = dao.getEmergencyCount()

    override fun getUpcomingWorkLogs(fromDate: Long, limit: Int): Flow<List<WorkLog>> {
        return dao.getUpcomingWorkLogs(fromDate, limit).map { list -> list.map { it.toModel() } }
    }

    override suspend fun insertWorkLog(workLog: WorkLog): Long {
        val id = dao.insertWorkLog(workLog.toEntity())
        val saved = workLog.copy(id = id)
        syncTrigger.onDataChanged("work_logs", id.toString(), saved.toSyncMap())
        return id
    }

    override suspend fun updateWorkLog(workLog: WorkLog) {
        dao.updateWorkLog(workLog.toEntity())
        syncTrigger.onDataChanged("work_logs", workLog.id.toString(), workLog.toSyncMap())
    }

    override suspend fun deleteWorkLog(workLog: WorkLog) {
        dao.deleteWorkLog(workLog.toEntity())
        syncTrigger.onDataDeleted("work_logs", workLog.id.toString())
    }

    private fun WorkLog.toSyncMap(): Map<String, Any?> = mapOf(
        "id" to id, "networkEntityId" to networkEntityId, "title" to title,
        "description" to description, "category" to category, "location" to location,
        "date" to date, "startTime" to startTime, "endTime" to endTime,
        "income" to income, "advancePaid" to advancePaid, "expense" to expense,
        "workerCost" to workerCost, "equipmentCost" to equipmentCost,
        "transportCost" to transportCost, "paidAmount" to paidAmount,
        "status" to status, "priority" to priority,
        "progress" to progress, "notes" to notes
    )
}
