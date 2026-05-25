package com.nazrul.nextrack.core.data.repository

import com.nazrul.nextrack.core.data.mapper.toEntity
import com.nazrul.nextrack.core.data.mapper.toExternalModel
import com.nazrul.nextrack.core.database.dao.GoalDao
import com.nazrul.nextrack.core.database.dao.TransactionDao
import com.nazrul.nextrack.core.database.dao.WalletDao
import com.nazrul.nextrack.core.database.entity.TransactionEntity
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.money.Money
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import com.nazrul.nextrack.core.domain.sync.SyncTrigger
import androidx.room.withTransaction
import com.nazrul.nextrack.core.database.AppDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import android.util.Log
import javax.inject.Inject
import javax.inject.Provider

class GoalRepositoryImpl @Inject constructor(
    private val goalDao: GoalDao,
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val database: AppDatabase,
    private val automationService: Provider<AutomationService>,
    private val syncTrigger: SyncTrigger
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
        val id = goalDao.insertGoal(goal.toEntity())
        syncTrigger.onDataChanged("goals", id.toString(), goal.copy(id = id).toSyncMap())
        return id
    }

    override suspend fun updateGoal(goal: Goal) {
        goalDao.updateGoal(goal.toEntity())
        syncTrigger.onDataChanged("goals", goal.id.toString(), goal.toSyncMap())
    }

    override suspend fun deleteGoal(goal: Goal) {
        goalDao.deleteGoal(goal.toEntity())
        syncTrigger.onDataDeleted("goals", goal.id.toString())
    }

    override suspend fun addGoalContribution(goalId: Long, amount: Double, walletId: Long) {
        val currentGoal = goalDao.getGoalById(goalId) ?: return
        val amountCents = Money.toCents(amount)
        val newAmount = currentGoal.currentAmount + amountCents
        val isNowCompleted = newAmount >= currentGoal.targetAmount
        val updatedGoal = currentGoal.copy(
            currentAmount = newAmount, 
            isCompleted = isNowCompleted,
            updatedAt = System.currentTimeMillis()
        )

        // Atomic DB transaction: update goal + insert transaction
        database.withTransaction {
            goalDao.updateGoal(updatedGoal)

            val transaction = TransactionEntity(
                walletId = walletId,
                amount = amountCents,
                date = System.currentTimeMillis(),
                category = "Goal: ${currentGoal.title}",
                type = "Expense",
                note = "Contribution to goal"
            )
            transactionDao.insertTransaction(transaction)
        }

        // Sync triggers outside transaction (fire-and-forget, network calls)
        try {
            syncTrigger.onDataChanged("goals", goalId.toString(), updatedGoal.toExternalModel().toSyncMap())
            val wallet = walletDao.getWalletById(walletId)
            wallet?.let {
                syncTrigger.onDataChanged("wallets", it.id.toString(), mapOf(
                    "id" to it.id, "name" to it.name, "type" to it.type,
                    "accountNumber" to it.accountNumber, "balance" to it.balance, "isDefault" to it.isDefault
                ))
            }
        } catch (e: Exception) {
            Log.w("GoalRepository", "Sync failed after goal contribution", e)
        }

        // Trigger automation event
        val progress = if (currentGoal.targetAmount > 0)
            (newAmount.toFloat() / currentGoal.targetAmount.toFloat()).coerceIn(0f, 1f)
            else 0f
        automationService.get().onGoalProgressUpdated(currentGoal.title, progress)
    }

    private fun Goal.toSyncMap(): Map<String, Any?> = mapOf(
        "id" to id, "title" to title, "targetAmount" to Money.toCents(targetAmount),
        "currentAmount" to Money.toCents(currentAmount), "deadline" to deadline,
        "createdAt" to createdAt, "updatedAt" to updatedAt,
        "isCompleted" to isCompleted, "color" to color
    )
}
