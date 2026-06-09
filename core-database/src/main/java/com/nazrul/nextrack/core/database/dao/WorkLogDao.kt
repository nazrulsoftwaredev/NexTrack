package com.nazrul.nextrack.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.nazrul.nextrack.core.database.entity.WorkLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkLogDao {
    @Query("SELECT * FROM work_logs WHERE isDeleted = 0 ORDER BY date DESC")
    abstract fun getAllWorkLogs(): Flow<List<WorkLogEntity>>

    @Query(
        """
    SELECT * FROM work_logs
    WHERE id = :id
    AND isDeleted = 0
    LIMIT 1
"""
    )
    abstract suspend fun getWorkLogById(id: Long): WorkLogEntity?

    @Query(
        """
    SELECT * FROM work_logs
    WHERE id = :id
    AND isDeleted = 0
"""
    )
    abstract fun getWorkLogFlow(id: Long): Flow<WorkLogEntity?>

    @Query("SELECT * FROM work_logs WHERE networkEntityId = :networkEntityId AND isDeleted = 0")
    abstract fun getWorkLogsByClient(networkEntityId: Long): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE date BETWEEN :start AND :end AND isDeleted = 0 ORDER BY date DESC")
    abstract fun getWorkLogsByDateRange(start: Long, end: Long): Flow<List<WorkLogEntity>>

    @Query("SELECT SUM(income) FROM work_logs WHERE date BETWEEN :start AND :end AND isDeleted = 0")
    abstract fun getTotalIncome(start: Long, end: Long): Flow<Long?>

    @Query("SELECT SUM(expense) FROM work_logs WHERE date BETWEEN :start AND :end AND isDeleted = 0")
    abstract fun getTotalExpense(start: Long, end: Long): Flow<Long?>

    @Query("SELECT category, COUNT(*) as count, SUM(income) as total FROM work_logs WHERE date BETWEEN :start AND :end AND status = 'Completed' AND isDeleted = 0 GROUP BY category ORDER BY total DESC")
    abstract fun getCategoryAnalytics(start: Long, end: Long): Flow<List<WorkLogCategoryResult>>

    @Query(
        """
        SELECT * FROM work_logs
        WHERE isDeleted = 0
        AND (:status IS NULL OR status = :status)
        AND (:category IS NULL OR category = :category)
        AND (:clientId IS NULL OR networkEntityId = :clientId)
        AND (:fromDate IS NULL OR date >= :fromDate)
        AND (:toDate IS NULL OR date <= :toDate)
        AND (:minIncome IS NULL OR income >= :minIncome)
        AND (:maxIncome IS NULL OR income <= :maxIncome)
        AND (:search IS NULL OR title LIKE '%' || :search || '%' OR category LIKE '%' || :search || '%' OR CAST(id AS TEXT) LIKE :searchCleaned || '%')
        ORDER BY
            CASE WHEN :sortBy = 'DATE_DESC' THEN date END DESC,
            CASE WHEN :sortBy = 'DATE_ASC' THEN date END ASC,
            CASE WHEN :sortBy = 'INCOME_DESC' THEN income END DESC,
            CASE WHEN :sortBy = 'INCOME_ASC' THEN income END ASC,
            date DESC
    """
    )
    abstract fun getWorkLogsFilteredPaged(
        status: String? = null,
        category: String? = null,
        clientId: Long? = null,
        fromDate: Long? = null,
        toDate: Long? = null,
        minIncome: Long? = null,
        maxIncome: Long? = null,
        search: String? = null,
        searchCleaned: String? = null,
        sortBy: String = "DATE_DESC"
    ): PagingSource<Int, WorkLogEntity>

    @Query(
        """
        SELECT work_logs.* FROM work_logs
        WHERE work_logs.isDeleted = 0 AND (
            work_logs.rowid IN (SELECT rowid FROM work_logs_fts WHERE work_logs_fts MATCH :query)
            OR CAST(work_logs.id AS TEXT) LIKE :rawQuery || '%'
        )
        ORDER BY work_logs.date DESC
    """
    )
    abstract fun searchWorkLogsFts(query: String, rawQuery: String): PagingSource<Int, WorkLogEntity>

    @Query("SELECT status, COUNT(*) as count FROM work_logs WHERE isDeleted = 0 GROUP BY status")
    abstract fun getStatusCounts(): Flow<List<StatusCountResult>>

    @Query("SELECT SUM(income - expense - workerCost - equipmentCost - transportCost) FROM work_logs WHERE status = 'Completed' AND isDeleted = 0")
    abstract fun getTotalProfit(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM work_logs WHERE isDeleted = 0")
    abstract fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM work_logs WHERE status NOT IN ('Completed','Cancelled') AND date < :today AND isDeleted = 0")
    abstract fun getOverdueCount(today: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM work_logs WHERE date BETWEEN :todayStart AND :todayEnd AND status NOT IN ('Completed','Cancelled') AND isDeleted = 0")
    abstract fun getTodayCount(todayStart: Long, todayEnd: Long): Flow<Int>

    @Query("SELECT SUM(income - paidAmount) FROM work_logs WHERE income > paidAmount AND status = 'Completed' AND isDeleted = 0")
    abstract fun getUnpaidTotal(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM work_logs WHERE priority = 'High' AND status NOT IN ('Completed','Cancelled') AND isDeleted = 0")
    abstract fun getEmergencyCount(): Flow<Int>

    @Query("SELECT * FROM work_logs WHERE date >= :fromDate AND status NOT IN ('Completed','Cancelled') AND isDeleted = 0 ORDER BY date ASC LIMIT :limit")
    abstract fun getUpcomingWorkLogs(fromDate: Long, limit: Int = 20): Flow<List<WorkLogEntity>>

    @Query("SELECT DISTINCT location FROM work_logs WHERE isDeleted = 0 AND location != '' ORDER BY location ASC")
    abstract fun getDistinctLocations(): Flow<List<String>>

    @Upsert
    abstract suspend fun insertWorkLog(workLog: WorkLogEntity): Long

    @Upsert
    abstract suspend fun insertWorkLogs(workLogs: List<WorkLogEntity>)

    @Query(
        """
        SELECT w.networkEntityId, n.name as clientName, COUNT(*) as totalWorkCount, SUM(w.income) as totalIncome
        FROM work_logs w
        LEFT JOIN network_entities n ON w.networkEntityId = n.id
        WHERE w.networkEntityId IS NOT NULL AND w.isDeleted = 0
        GROUP BY w.networkEntityId
        ORDER BY totalIncome DESC
        LIMIT :limit
    """
    )
    abstract fun getTopClients(limit: Int = 10): Flow<List<TopClientResult>>

    @Update
    abstract suspend fun updateWorkLog(workLog: WorkLogEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertWorkLogIgnore(workLog: WorkLogEntity): Long

    @Query("SELECT updatedAt FROM work_logs WHERE id = :id")
    abstract suspend fun getUpdatedAt(id: Long): Long?

    @Query("SELECT isDeleted FROM work_logs WHERE id = :id")
    abstract suspend fun getIsDeleted(id: Long): Boolean?

    @Transaction
    open suspend fun upsertWorkLog(workLog: WorkLogEntity) {
        val id = insertWorkLogIgnore(workLog)
        if (id == -1L) {
            updateWorkLog(workLog)
        }
    }

    @Query("SELECT * FROM work_logs WHERE id = :id LIMIT 1")
    abstract suspend fun getWorkLogByIdRaw(id: Long): WorkLogEntity?

    @Transaction
    open suspend fun upsertIfNewer(workLog: WorkLogEntity) {
        val localRecord = getWorkLogByIdRaw(workLog.id)
        if (localRecord == null) {
            insertWorkLog(workLog)
        } else if (workLog.updatedAt >= localRecord.updatedAt) {
            // Special case: if local is deleted but incoming is not, 
            // only skip if local was deleted more recently than incoming's last update.
            // This prevents placeholders (with old updatedAt) from blocking real data.
            if (localRecord.isDeleted && !workLog.isDeleted && localRecord.updatedAt > workLog.updatedAt) {
                return
            }
            updateWorkLog(workLog)
        }
    }

    @Delete
    abstract suspend fun deleteWorkLog(workLog: WorkLogEntity)

    @Query("UPDATE work_logs SET isDeleted = 1, updatedAt = :now WHERE id = :id")
    abstract suspend fun softDeleteById(id: Long, now: Long): Int

    @Transaction
    open suspend fun cascadingSoftDelete(
        id: Long,
        now: Long,
        stepDao: WorkLogStepDao,
        dueDao: DueDao,
        transactionDao: TransactionDao
    ): Int {
        val affected = softDeleteById(id, now)
        if (affected > 0) {
            stepDao.softDeleteByWorkLogId(id, now)
            dueDao.softDeleteByWorkLogId(id, now)
            transactionDao.softDeleteByWorkLogId(id, now)
        }
        return affected
    }
}


data class StatusCountResult(
    val status: String, val count: Int
)

data class WorkLogCategoryResult(
    val category: String, val count: Int, val total: Long
)

data class TopClientResult(
    val networkEntityId: Long,
    val clientName: String?,
    val totalWorkCount: Int,
    val totalIncome: Long
)
