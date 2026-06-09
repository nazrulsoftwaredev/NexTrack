package com.nazrul.nextrack.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.DueDao
import com.nazrul.nextrack.core.database.dao.TransactionDao
import com.nazrul.nextrack.core.database.dao.WorkLogDao
import com.nazrul.nextrack.core.database.dao.WorkLogStepDao
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WorkLogRepositoryImpl @Inject constructor(
    private val dao: WorkLogDao,
    private val stepDao: WorkLogStepDao,
    private val dueDao: DueDao,
    private val transactionDao: TransactionDao,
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
            list.map { ClientInsight(clientName = it.clientName ?: "Unknown", totalWorkCount = it.totalWorkCount, totalIncome = Money.toAmount(it.totalIncome)) }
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
    ): Flow<PagingData<WorkLog>> {
        val searchCleaned = search?.trim()?.removePrefix("#")
        return Pager(
            config = PagingConfig(pageSize = 50, prefetchDistance = 10)
        ) {
            dao.getWorkLogsFilteredPaged(
                status = status,
                category = category,
                clientId = clientId,
                fromDate = fromDate,
                toDate = toDate,
                minIncome = minIncome?.let { Money.toCents(it) },
                maxIncome = maxIncome?.let { Money.toCents(it) },
                search = search,
                searchCleaned = searchCleaned,
                sortBy = sortBy
            )
        }.flow.map { pagingData ->
            pagingData.map { it.toModel() }
        }
    }

    override fun searchWorkLogsFts(query: String): Flow<PagingData<WorkLog>> {
        val rawQueryCleaned = query.trim().removePrefix("#")
        return Pager(
            config = PagingConfig(pageSize = 50, prefetchDistance = 10)
        ) {
            dao.searchWorkLogsFts(query, rawQueryCleaned)
        }.flow.map { pagingData ->
            pagingData.map { it.toModel() }
        }
    }

    override fun getStatusCounts(): Flow<Map<String, Int>> {
        return dao.getStatusCounts().map { list -> list.associate { it.status to it.count } }
    }

    override fun getTotalProfit(): Flow<Double?> = dao.getTotalProfit().map { it?.let { Money.toAmount(it) } }

    override fun getTotalCount(): Flow<Int> = dao.getTotalCount()

    override fun getOverdueCount(today: Long): Flow<Int> = dao.getOverdueCount(today)

    override fun getTodayCount(todayStart: Long, todayEnd: Long): Flow<Int> = dao.getTodayCount(todayStart, todayEnd)

    override fun getUnpaidTotal(): Flow<Double?> = dao.getUnpaidTotal().map { it?.let { Money.toAmount(it) } }

    override fun getEmergencyCount(): Flow<Int> = dao.getEmergencyCount()

    override fun getUpcomingWorkLogs(fromDate: Long, limit: Int): Flow<List<WorkLog>> {
        return dao.getUpcomingWorkLogs(fromDate, limit).map { list -> list.map { it.toModel() } }
    }

    override fun getDistinctLocations(): Flow<List<String>> = dao.getDistinctLocations()

    override suspend fun insertWorkLog(workLog: WorkLog): Long {
        val now = System.currentTimeMillis()
        val entity = workLog.toEntity().copy(updatedAt = now)
        val id = dao.insertWorkLog(entity)
        val saved = workLog.copy(id = id)
        syncTrigger.onDataChanged("work_logs", id.toString(), saved.toSyncMap(now))
        return id
    }

    override suspend fun updateWorkLog(workLog: WorkLog) {
        val now = System.currentTimeMillis()
        dao.updateWorkLog(workLog.toEntity().copy(updatedAt = now))
        syncTrigger.onDataChanged("work_logs", workLog.id.toString(), workLog.toSyncMap(now))
    }

    override suspend fun deleteWorkLog(workLog: WorkLog) {
        val now = System.currentTimeMillis()
        val deletedLog = workLog.copy(isDeleted = true, updatedAt = now)
        val affected = dao.cascadingSoftDelete(
            id = workLog.id,
            now = now,
            stepDao = stepDao,
            dueDao = dueDao,
            transactionDao = transactionDao
        )
        if (affected <= 0) {
            error("Delete failed. No rows updated.")
        }
        syncTrigger.onDataChanged("work_logs", workLog.id.toString(), deletedLog.toSyncMap(now))
    }

    private fun WorkLog.toSyncMap(updatedAt: Long = System.currentTimeMillis()): Map<String, Any?> = mapOf(
        "id" to id, "networkEntityId" to networkEntityId, "title" to title,
        "description" to description, "category" to category, "location" to location,
        "date" to date, "startTime" to startTime, "endTime" to endTime,
        "income" to Money.toCents(income), "advancePaid" to Money.toCents(advancePaid), "expense" to Money.toCents(expense),
        "workerCost" to Money.toCents(workerCost), "equipmentCost" to Money.toCents(equipmentCost),
        "transportCost" to Money.toCents(transportCost), "paidAmount" to Money.toCents(paidAmount),
        "status" to status, "priority" to priority,
        "progress" to progress, "notes" to notes, "updatedAt" to updatedAt,
        "isDeleted" to isDeleted
    )
}
