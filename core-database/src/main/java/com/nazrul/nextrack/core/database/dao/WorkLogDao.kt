package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WorkLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkLogDao {
    @Query("SELECT * FROM work_logs ORDER BY date DESC")
    fun getAllWorkLogs(): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE id = :id")
    suspend fun getWorkLogById(id: Long): WorkLogEntity?

    @Query("SELECT * FROM work_logs WHERE networkEntityId = :networkEntityId")
    fun getWorkLogsByClient(networkEntityId: Long): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE date BETWEEN :start AND :end ORDER BY date DESC")
    fun getWorkLogsByDateRange(start: Long, end: Long): Flow<List<WorkLogEntity>>

    @Query("SELECT SUM(income) FROM work_logs WHERE date BETWEEN :start AND :end")
    fun getTotalIncome(start: Long, end: Long): Flow<Double?>

    @Query("SELECT SUM(expense) FROM work_logs WHERE date BETWEEN :start AND :end")
    fun getTotalExpense(start: Long, end: Long): Flow<Double?>

    @Query("SELECT category, COUNT(*) as count, SUM(income) as total FROM work_logs WHERE date BETWEEN :start AND :end AND status = 'COMPLETED' GROUP BY category ORDER BY total DESC")
    fun getCategoryAnalytics(start: Long, end: Long): Flow<List<WorkLogCategoryResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkLog(workLog: WorkLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkLogs(workLogs: List<WorkLogEntity>)

    @Query("""
        SELECT w.networkEntityId, n.name as clientName, COUNT(*) as totalWorkCount, SUM(w.income) as totalIncome
        FROM work_logs w
        LEFT JOIN network_entities n ON w.networkEntityId = n.id
        WHERE w.networkEntityId IS NOT NULL
        GROUP BY w.networkEntityId
        ORDER BY totalIncome DESC
        LIMIT :limit
    """)
    fun getTopClients(limit: Int = 10): Flow<List<TopClientResult>>

    @Update
    suspend fun updateWorkLog(workLog: WorkLogEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWorkLogIgnore(workLog: WorkLogEntity): Long

    @Transaction
    suspend fun upsertWorkLog(workLog: WorkLogEntity) {
        val id = insertWorkLogIgnore(workLog)
        if (id == -1L) {
            updateWorkLog(workLog)
        }
    }

    @Delete
    suspend fun deleteWorkLog(workLog: WorkLogEntity)
}

data class WorkLogCategoryResult(
    val category: String,
    val count: Int,
    val total: Double
)

data class TopClientResult(
    val networkEntityId: Long,
    val clientName: String?,
    val totalWorkCount: Int,
    val totalIncome: Double
)

