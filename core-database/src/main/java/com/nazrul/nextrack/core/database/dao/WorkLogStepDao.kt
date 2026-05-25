package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.WorkLogStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkLogStepDao {
    @Query("SELECT * FROM work_log_steps WHERE workLogId = :workLogId AND isDeleted = 0 ORDER BY stepOrder ASC")
    abstract fun getStepsForWorkLog(workLogId: Long): Flow<List<WorkLogStepEntity>>

    @Query("SELECT * FROM work_log_steps WHERE workLogId = :workLogId AND isDeleted = 0")
    abstract suspend fun getStepsForWorkLogList(workLogId: Long): List<WorkLogStepEntity>

    @Query("SELECT * FROM work_log_steps WHERE id = :id LIMIT 1")
    abstract suspend fun getStepByIdRaw(id: Long): WorkLogStepEntity?

    @Transaction
    open suspend fun upsertIfNewer(step: WorkLogStepEntity) {
        val localRecord = getStepByIdRaw(step.id)
        if (localRecord == null) {
            insertStep(step)
        } else if (step.updatedAt >= localRecord.updatedAt) {
            if (localRecord.isDeleted && !step.isDeleted && localRecord.updatedAt > step.updatedAt) {
                return
            }
            updateStep(step)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertSteps(steps: List<WorkLogStepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertStep(step: WorkLogStepEntity): Long

    @Update
    abstract suspend fun updateStep(step: WorkLogStepEntity)

    @Delete
    abstract suspend fun deleteStep(step: WorkLogStepEntity)

    @Query("DELETE FROM work_log_steps WHERE workLogId = :workLogId")
    abstract suspend fun deleteStepsForWorkLog(workLogId: Long)

    @Query("UPDATE work_log_steps SET isDeleted = 1, updatedAt = :now WHERE workLogId = :workLogId")
    abstract suspend fun softDeleteByWorkLogId(workLogId: Long, now: Long = System.currentTimeMillis())
}
