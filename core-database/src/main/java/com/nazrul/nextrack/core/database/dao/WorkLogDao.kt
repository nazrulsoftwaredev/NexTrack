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

    @Update
    suspend fun updateWorkLog(workLog: WorkLogEntity)

    @Delete
    suspend fun deleteWorkLog(workLog: WorkLogEntity)
}

data class WorkLogCategoryResult(
    val category: String,
    val count: Int,
    val total: Double
)

