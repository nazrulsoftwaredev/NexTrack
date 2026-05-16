package com.nazrul.nextrack.core.data.repository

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
