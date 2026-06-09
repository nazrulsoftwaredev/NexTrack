package com.nazrul.nextrack.core.domain.repository

import androidx.paging.PagingData
import com.nazrul.nextrack.core.domain.model.ClientInsight
import com.nazrul.nextrack.core.domain.model.WorkLog
import kotlinx.coroutines.flow.Flow

interface WorkLogRepository {
    fun getAllWorkLogs(): Flow<List<WorkLog>>
    suspend fun getWorkLogById(id: Long): WorkLog?
    fun getWorkLogFlow(id: Long): Flow<WorkLog?>
    fun getWorkLogsByClient(networkEntityId: Long): Flow<List<WorkLog>>
    fun getWorkLogsByDateRange(start: Long, end: Long): Flow<List<WorkLog>>
    fun getTopClients(limit: Int = 10): Flow<List<ClientInsight>>
    suspend fun insertWorkLog(workLog: WorkLog): Long
    suspend fun updateWorkLog(workLog: WorkLog)
    suspend fun deleteWorkLog(workLog: WorkLog)

    // Enterprise paged queries
    fun getWorkLogsFilteredPaged(
        status: String? = null,
        category: String? = null,
        clientId: Long? = null,
        fromDate: Long? = null,
        toDate: Long? = null,
        minIncome: Double? = null,
        maxIncome: Double? = null,
        search: String? = null,
        sortBy: String = "DATE_DESC"
    ): Flow<PagingData<WorkLog>>

    fun searchWorkLogsFts(query: String): Flow<PagingData<WorkLog>>
    fun getStatusCounts(): Flow<Map<String, Int>>
    fun getTotalProfit(): Flow<Double?>
    fun getTotalCount(): Flow<Int>

    // Smart chips
    fun getOverdueCount(today: Long): Flow<Int>
    fun getTodayCount(todayStart: Long, todayEnd: Long): Flow<Int>
    fun getUnpaidTotal(): Flow<Double?>
    fun getEmergencyCount(): Flow<Int>

    // Upcoming
    fun getUpcomingWorkLogs(fromDate: Long, limit: Int = 20): Flow<List<WorkLog>>

    fun getDistinctLocations(): Flow<List<String>>
}
