package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toModel
import com.nazrul.nextrack.core.database.dao.WorkLogDao
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WorkLogRepositoryImpl @Inject constructor(
    private val dao: WorkLogDao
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
        return dao.insertWorkLog(workLog.toEntity())
    }

    override suspend fun updateWorkLog(workLog: WorkLog) {
        dao.updateWorkLog(workLog.toEntity())
    }

    override suspend fun deleteWorkLog(workLog: WorkLog) {
        dao.deleteWorkLog(workLog.toEntity())
    }
}
