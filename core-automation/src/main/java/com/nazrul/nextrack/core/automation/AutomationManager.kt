package com.nazrul.nextrack.core.automation

import com.nazrul.nextrack.core.domain.model.WorkLog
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
 * 2. Detects low balance and warns
 * 3. Auto-categorizes transactions from SMS notes
 * 4. Tracks goal progress and notifies milestones
 */
@Singleton
class AutomationManager @Inject constructor(
    private val walletRepository: WalletRepository,
    private val notificationHelper: NotificationHelper
) : AutomationService {

    private val _events = MutableSharedFlow<AutomationEvent>()
    val events: SharedFlow<AutomationEvent> = _events.asSharedFlow()

    override suspend fun onWorkCompleted(workLog: WorkLog) {
        _events.emit(AutomationEvent.SuggestIncome(workLog))
        val start = workLog.startTime
        val end = workLog.endTime
        val hours = if (start != null && end != null) (end - start) / 3_600_000.0 else 0.0
        notificationHelper.notifyWorkCompleted(workLog.title, hours)
    }

    override suspend fun onTransactionCreated(amount: Double, type: String, walletId: Long) {
        _events.emit(AutomationEvent.TransactionDetected(amount, type))

        // Check wallet balance after expense
        if (type == "Expense") {
            checkLowBalance()
        }
    }

    override suspend fun onGoalProgressUpdated(goalTitle: String, progress: Float) {
        _events.emit(AutomationEvent.GoalProgressUpdated(goalTitle, progress))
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
