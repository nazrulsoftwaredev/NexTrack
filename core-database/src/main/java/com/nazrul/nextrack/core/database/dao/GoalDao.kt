package com.nazrul.nextrack.core.database.dao

import androidx.room.*
import com.nazrul.nextrack.core.database.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class GoalDao {
    @Query("SELECT * FROM goals WHERE isDeleted = 0 ORDER BY createdAt DESC")
    abstract fun getAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    abstract suspend fun getGoalById(id: Long): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertGoal(goal: GoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertGoals(goals: List<GoalEntity>)

    @Update
    abstract suspend fun updateGoal(goal: GoalEntity)

    @Delete
    abstract suspend fun deleteGoal(goal: GoalEntity)

    @Transaction
    open suspend fun upsertIfNewer(goal: GoalEntity) {
        val localRecord = getGoalById(goal.id)
        if (localRecord == null) {
            insertGoal(goal)
        } else if (goal.updatedAt >= localRecord.updatedAt) {
            if (localRecord.isDeleted && !goal.isDeleted && localRecord.updatedAt > goal.updatedAt) {
                return
            }
            updateGoal(goal)
        }
    }

    @Query("UPDATE goals SET currentAmount = currentAmount + :amount WHERE id = :goalId")
    abstract suspend fun updateGoalProgress(goalId: Long, amount: Long)
}
