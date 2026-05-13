package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WorkLogStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkLogStepDao {
    @Query("SELECT * FROM work_log_steps WHERE workLogId = :workLogId ORDER BY stepOrder ASC")
    fun getStepsForWorkLog(workLogId: Long): Flow<List<WorkLogStepEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<WorkLogStepEntity>)

    @Update
    suspend fun updateStep(step: WorkLogStepEntity)

    @Query("DELETE FROM work_log_steps WHERE workLogId = :workLogId")
    suspend fun deleteStepsForWorkLog(workLogId: Long)
}
