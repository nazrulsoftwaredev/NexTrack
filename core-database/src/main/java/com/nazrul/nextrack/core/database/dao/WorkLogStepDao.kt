package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WorkLogStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkLogStepDao {
    @Query("SELECT * FROM work_log_steps WHERE workLogId = :workLogId AND isDeleted = 0 ORDER BY stepOrder ASC")
    fun getStepsForWorkLog(workLogId: Long): Flow<List<WorkLogStepEntity>>

    @Query("SELECT * FROM work_log_steps WHERE workLogId = :workLogId AND isDeleted = 0")
    suspend fun getStepsForWorkLogList(workLogId: Long): List<WorkLogStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<WorkLogStepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStep(step: WorkLogStepEntity): Long

    @Update
    suspend fun updateStep(step: WorkLogStepEntity)

    @Delete
    suspend fun deleteStep(step: WorkLogStepEntity)

    @Query("DELETE FROM work_log_steps WHERE workLogId = :workLogId")
    suspend fun deleteStepsForWorkLog(workLogId: Long)

    @Query("UPDATE work_log_steps SET isDeleted = 1, updatedAt = :now WHERE workLogId = :workLogId")
    suspend fun softDeleteByWorkLogId(workLogId: Long, now: Long = System.currentTimeMillis())
}
