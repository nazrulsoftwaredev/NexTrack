package com.nazrul.nextrack.core.domain.repository

import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.WorkLog
import kotlinx.coroutines.flow.Flow

interface WorkLogRepository {
    fun getAllWorkLogs(): Flow<List<WorkLog>>
    suspend fun getWorkLogById(id: Long): WorkLog?
    fun getWorkLogsByClient(networkEntityId: Long): Flow<List<WorkLog>>
    fun getWorkLogsByDateRange(start: Long, end: Long): Flow<List<WorkLog>>
    fun getTopClients(limit: Int = 10): Flow<List<ClientInsight>>
    suspend fun insertWorkLog(workLog: WorkLog): Long
    suspend fun updateWorkLog(workLog: WorkLog)
    suspend fun deleteWorkLog(workLog: WorkLog)
}
