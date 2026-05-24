package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WorkLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkLogDao {
    @Query("SELECT * FROM work_logs WHERE isDeleted = 0 ORDER BY date DESC")
    fun getAllWorkLogs(): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE id = :id")
    suspend fun getWorkLogById(id: Long): WorkLogEntity?

    @Query("SELECT * FROM work_logs WHERE id = :id")
    fun getWorkLogFlow(id: Long): Flow<WorkLogEntity?>

    @Query("SELECT * FROM work_logs WHERE networkEntityId = :networkEntityId AND isDeleted = 0")
    fun getWorkLogsByClient(networkEntityId: Long): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE date BETWEEN :start AND :end AND isDeleted = 0 ORDER BY date DESC")
    fun getWorkLogsByDateRange(start: Long, end: Long): Flow<List<WorkLogEntity>>

    @Query("SELECT SUM(income) FROM work_logs WHERE date BETWEEN :start AND :end AND isDeleted = 0")
    fun getTotalIncome(start: Long, end: Long): Flow<Long?>

    @Query("SELECT SUM(expense) FROM work_logs WHERE date BETWEEN :start AND :end AND isDeleted = 0")
    fun getTotalExpense(start: Long, end: Long): Flow<Long?>

    @Query("SELECT category, COUNT(*) as count, SUM(income) as total FROM work_logs WHERE date BETWEEN :start AND :end AND status = 'COMPLETED' AND isDeleted = 0 GROUP BY category ORDER BY total DESC")
    fun getCategoryAnalytics(start: Long, end: Long): Flow<List<WorkLogCategoryResult>>

    @Query("""
        SELECT * FROM work_logs
        WHERE isDeleted = 0
        AND (:status IS NULL OR status = :status)
        AND (:category IS NULL OR category = :category)
        AND (:clientId IS NULL OR networkEntityId = :clientId)
        AND (:fromDate IS NULL OR date >= :fromDate)
        AND (:toDate IS NULL OR date <= :toDate)
        AND (:minIncome IS NULL OR income >= :minIncome)
        AND (:maxIncome IS NULL OR income <= :maxIncome)
        AND (:search IS NULL OR title LIKE '%' || :search || '%' OR category LIKE '%' || :search || '%')
        ORDER BY
            CASE WHEN :sortBy = 'DATE_DESC' THEN date END DESC,
            CASE WHEN :sortBy = 'DATE_ASC' THEN date END ASC,
            CASE WHEN :sortBy = 'INCOME_DESC' THEN income END DESC,
            CASE WHEN :sortBy = 'INCOME_ASC' THEN income END ASC,
            date DESC
    """)
    fun getWorkLogsFilteredPaged(
        status: String? = null,
        category: String? = null,
        clientId: Long? = null,
        fromDate: Long? = null,
        toDate: Long? = null,
        minIncome: Long? = null,
        maxIncome: Long? = null,
        search: String? = null,
        sortBy: String = "DATE_DESC"
    ): PagingSource<Int, WorkLogEntity>

    @Query("""
        SELECT work_logs.* FROM work_logs
        JOIN work_logs_fts ON work_logs.rowid = work_logs_fts.rowid
        WHERE work_logs_fts MATCH :query AND work_logs.isDeleted = 0
        ORDER BY work_logs.date DESC
    """)
    fun searchWorkLogsFts(query: String): PagingSource<Int, WorkLogEntity>

    @Query("SELECT status, COUNT(*) as count FROM work_logs WHERE isDeleted = 0 GROUP BY status")
    fun getStatusCounts(): Flow<List<StatusCountResult>>

    @Query("SELECT SUM(income - expense - workerCost - equipmentCost - transportCost) FROM work_logs WHERE status = 'Completed' AND isDeleted = 0")
    fun getTotalProfit(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM work_logs WHERE isDeleted = 0")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM work_logs WHERE status NOT IN ('Completed','Cancelled') AND date < :today AND isDeleted = 0")
    fun getOverdueCount(today: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM work_logs WHERE date BETWEEN :todayStart AND :todayEnd AND status NOT IN ('Completed','Cancelled') AND isDeleted = 0")
    fun getTodayCount(todayStart: Long, todayEnd: Long): Flow<Int>

    @Query("SELECT SUM(income - paidAmount) FROM work_logs WHERE income > paidAmount AND status = 'Completed' AND isDeleted = 0")
    fun getUnpaidTotal(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM work_logs WHERE priority = 'High' AND status NOT IN ('Completed','Cancelled') AND isDeleted = 0")
    fun getEmergencyCount(): Flow<Int>

    @Query("SELECT * FROM work_logs WHERE date >= :fromDate AND status NOT IN ('Completed','Cancelled') AND isDeleted = 0 ORDER BY date ASC LIMIT :limit")
    fun getUpcomingWorkLogs(fromDate: Long, limit: Int = 20): Flow<List<WorkLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkLog(workLog: WorkLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkLogs(workLogs: List<WorkLogEntity>)

    @Query("""
        SELECT w.networkEntityId, n.name as clientName, COUNT(*) as totalWorkCount, SUM(w.income) as totalIncome
        FROM work_logs w
        LEFT JOIN network_entities n ON w.networkEntityId = n.id
        WHERE w.networkEntityId IS NOT NULL AND w.isDeleted = 0
        GROUP BY w.networkEntityId
        ORDER BY totalIncome DESC
        LIMIT :limit
    """)
    fun getTopClients(limit: Int = 10): Flow<List<TopClientResult>>

    @Update
    suspend fun updateWorkLog(workLog: WorkLogEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWorkLogIgnore(workLog: WorkLogEntity): Long

    @Query("SELECT updatedAt FROM work_logs WHERE id = :id")
    suspend fun getUpdatedAt(id: Long): Long?

    @Transaction
    suspend fun upsertWorkLog(workLog: WorkLogEntity) {
        val id = insertWorkLogIgnore(workLog)
        if (id == -1L) {
            updateWorkLog(workLog)
        }
    }

    @Transaction
    suspend fun upsertIfNewer(workLog: WorkLogEntity) {
        val localUpdatedAt = getUpdatedAt(workLog.id)
        if (localUpdatedAt == null) {
            insertWorkLog(workLog)
        } else if (workLog.updatedAt >= localUpdatedAt) {
            updateWorkLog(workLog)
        }
    }

    @Delete
    suspend fun deleteWorkLog(workLog: WorkLogEntity)

    @Query("UPDATE work_logs SET isDeleted = 1, updatedAt = :now WHERE id = :id")
    suspend fun softDeleteById(id: Long, now: Long = System.currentTimeMillis())
}

data class StatusCountResult(
    val status: String,
    val count: Int
)

data class WorkLogCategoryResult(
    val category: String,
    val count: Int,
    val total: Long
)

data class TopClientResult(
    val networkEntityId: Long,
    val clientName: String?,
    val totalWorkCount: Int,
    val totalIncome: Long
)
