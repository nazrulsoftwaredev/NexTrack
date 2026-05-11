package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toExternalModel
import com.nazrul.nextrack.core.database.dao.GoalDao
import com.nazrul.nextrack.core.database.dao.TransactionDao
import com.nazrul.nextrack.core.database.dao.WalletDao
import com.nazrul.nextrack.core.database.entity.TransactionEntity
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Provider

class GoalRepositoryImpl @Inject constructor(
    private val goalDao: GoalDao,
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val automationService: Provider<AutomationService>
) : GoalRepository {

    override fun getAllGoals(): Flow<List<Goal>> {
        return goalDao.getAllGoals().map { entities ->
            entities.map { it.toExternalModel() }
        }
    }

    override suspend fun getGoalById(id: Long): Goal? {
        return goalDao.getGoalById(id)?.toExternalModel()
    }

    override suspend fun insertGoal(goal: Goal): Long {
        return goalDao.insertGoal(goal.toEntity())
    }

    override suspend fun updateGoal(goal: Goal) {
        goalDao.updateGoal(goal.toEntity())
    }

    override suspend fun deleteGoal(goal: Goal) {
        goalDao.deleteGoal(goal.toEntity())
    }

    override suspend fun addGoalContribution(goalId: Long, amount: Double, walletId: Long) {
        // 1. Update Goal Progress
        val currentGoal = goalDao.getGoalById(goalId) ?: return
        val newAmount = currentGoal.currentAmount + amount
        val isNowCompleted = newAmount >= currentGoal.targetAmount
        
        goalDao.updateGoal(currentGoal.copy(
            currentAmount = newAmount,
            isCompleted = isNowCompleted
        ))

        // 2. Create a transaction for history
        val transaction = TransactionEntity(
            walletId = walletId,
            amount = amount,
            date = System.currentTimeMillis(),
            category = "Goal: ${currentGoal.title}",
            type = "EXPENSE",
            note = "Contribution to goal"
        )
        transactionDao.insertTransaction(transaction)

        // 3. Update Wallet Balance
        val wallet = walletDao.getWalletById(walletId)
        wallet?.let {
            walletDao.updateWallet(it.copy(balance = it.balance - amount))
        }

        // 4. Trigger Automation Event
        val progress = if (currentGoal.targetAmount > 0) 
            (newAmount / currentGoal.targetAmount).toFloat().coerceIn(0f, 1f) 
            else 0f
        automationService.get().onGoalProgressUpdated(currentGoal.title, progress)
    }
}
