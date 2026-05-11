package com.nazrul.nextrack.core.automation

import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.service.AutomationService
import com.nazrul.nextrack.core.notification.NotificationHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed class AutomationEvent {
    data class SuggestIncome(val workLog: WorkLog) : AutomationEvent()
    data class TransactionDetected(val amount: Double, val category: String) : AutomationEvent()
    data class GoalProgressUpdated(val goalTitle: String, val progress: Float) : AutomationEvent()
    data class LowBalanceWarning(val walletName: String, val balance: Double) : AutomationEvent()
    data class AutoCategorized(val note: String, val category: String) : AutomationEvent()
}

/**
 * Fully functional automation engine that:
 * 1. Auto-suggests income when work is completed
 * 2. Auto-contributes to savings goals on income
 * 3. Detects low balance and warns
 * 4. Auto-categorizes transactions from SMS notes
 * 5. Tracks goal progress and notifies milestones
 */
@Singleton
class AutomationManager @Inject constructor(
    private val walletRepository: WalletRepository,
    private val goalRepository: GoalRepository,
    private val transactionRepository: TransactionRepository,
    private val notificationHelper: NotificationHelper
) : AutomationService {

    private val _events = MutableSharedFlow<AutomationEvent>()
    val events: SharedFlow<AutomationEvent> = _events.asSharedFlow()

    override suspend fun onWorkCompleted(workLog: WorkLog) {
        _events.emit(AutomationEvent.SuggestIncome(workLog))
    }

    override suspend fun onTransactionCreated(amount: Double, category: String) {
        _events.emit(AutomationEvent.TransactionDetected(amount, category))

        // Auto-contribute to active savings goals (10% of income)
        if (category != "Expense") {
            autoContributeToGoals(amount)
        }

        // Check wallet balance after expense
        if (category == "Expense") {
            checkLowBalance()
        }
    }

    override suspend fun onGoalProgressUpdated(goalTitle: String, progress: Float) {
        _events.emit(AutomationEvent.GoalProgressUpdated(goalTitle, progress))

        // Notify milestones: 25%, 50%, 75%, 100%
        val milestone = when {
            progress >= 1.0f -> 100
            progress >= 0.75f -> 75
            progress >= 0.50f -> 50
            progress >= 0.25f -> 25
            else -> null
        }
        if (milestone != null) {
            notificationHelper.showNotification(
                "🎯 Goal Milestone!",
                "$goalTitle reached $milestone% progress!"
            )
        }
    }

    /**
     * Auto-contribute 10% of income to the first active (incomplete) goal
     */
    private suspend fun autoContributeToGoals(incomeAmount: Double) {
        val goals = goalRepository.getAllGoals().first()
        val activeGoal = goals.firstOrNull { !it.isCompleted } ?: return
        val contribution = incomeAmount * 0.10 // 10% auto-save
        if (contribution < 1.0) return

        goalRepository.addGoalContribution(activeGoal.id, contribution, 0L)
        val newProgress = ((activeGoal.currentAmount + contribution) / activeGoal.targetAmount).toFloat()
        onGoalProgressUpdated(activeGoal.title, newProgress)
    }

    /**
     * Check all wallets for low balance (< 500 BDT)
     */
    private suspend fun checkLowBalance() {
        val wallets = walletRepository.getAllWallets().first()
        wallets.filter { it.balance < LOW_BALANCE_THRESHOLD && it.balance > 0 }.forEach { wallet ->
            _events.emit(AutomationEvent.LowBalanceWarning(wallet.name, wallet.balance))
            notificationHelper.notifyLowBalance(wallet.name, wallet.balance)
        }
    }

    companion object {
        private const val LOW_BALANCE_THRESHOLD = 500.0

        /**
         * Smart auto-categorization based on SMS note keywords.
         * Returns best-guess category from transaction note.
         */
        fun autoCategorize(note: String): String {
            val lower = note.lowercase()
            return when {
                lower.containsAny("salary", "payroll", "wage") -> "Salary"
                lower.containsAny("freelance", "upwork", "fiverr", "client") -> "Freelance"
                lower.containsAny("food", "restaurant", "cafe", "lunch", "dinner") -> "Food"
                lower.containsAny("uber", "pathao", "ride", "transport", "bus", "fuel") -> "Transport"
                lower.containsAny("rent", "house", "apartment") -> "Rent"
                lower.containsAny("electric", "gas", "water", "internet", "bill", "utility") -> "Utilities"
                lower.containsAny("medicine", "doctor", "hospital", "health") -> "Health"
                lower.containsAny("school", "course", "book", "education", "tuition") -> "Education"
                lower.containsAny("shop", "purchase", "buy", "amazon", "daraz") -> "Shopping"
                lower.containsAny("transfer", "sent to", "received from") -> "Transfer"
                lower.containsAny("bkash", "nagad", "rocket") -> "Mobile Banking"
                lower.containsAny("atm", "withdraw", "cash out") -> "Cash Withdrawal"
                lower.containsAny("deposit", "cash in") -> "Deposit"
                else -> "Bank SMS"
            }
        }

        private fun String.containsAny(vararg keywords: String): Boolean =
            keywords.any { this.contains(it) }
    }
}
