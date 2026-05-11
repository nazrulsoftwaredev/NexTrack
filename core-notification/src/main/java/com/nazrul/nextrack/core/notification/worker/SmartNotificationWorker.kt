package com.nazrul.nextrack.core.notification.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.notification.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.Calendar

@HiltWorker
class SmartNotificationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val transactionRepository: TransactionRepository,
    private val dueRepository: DueRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        checkDailySummary()
        checkOverdueDues()
        checkApproachingDues()
        return Result.success()
    }

    private suspend fun checkDailySummary() {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 86_400_000L

        val transactions = transactionRepository.getAllTransactions().first()
        val todayTxns = transactions.filter { it.date in startOfDay until endOfDay }

        val income = todayTxns.filter { it.type == "Income" }.sumOf { it.amount }
        val expense = todayTxns.filter { it.type == "Expense" }.sumOf { it.amount }

        if (income > 0 || expense > 0) {
            notificationHelper.notifyDailySummary(income, expense, income - expense)
        }

        // Spending alert: compare today's expense to 30-day average
        val thirtyDaysAgo = startOfDay - (30L * 86_400_000L)
        val recentExpenses = transactions.filter { it.type == "Expense" && it.date >= thirtyDaysAgo }
        val avgDaily = if (recentExpenses.isNotEmpty()) recentExpenses.sumOf { it.amount } / 30.0 else 0.0

        if (avgDaily > 0 && expense > avgDaily * 1.5) {
            notificationHelper.notifySpendingAlert(expense, avgDaily)
        }
    }

    private suspend fun checkOverdueDues() {
        val now = System.currentTimeMillis()
        val dues = dueRepository.getAllDues().first()
        val overdue = dues.filter { it.status != "Paid" && it.dueDate < now }

        if (overdue.isNotEmpty()) {
            val total = overdue.sumOf { it.remainingAmount }
            notificationHelper.notifyOverdueDues(overdue.size, total)
        }
    }

    private suspend fun checkApproachingDues() {
        val now = System.currentTimeMillis()
        val threeDaysFromNow = now + (3L * 86_400_000L)
        val dues = dueRepository.getAllDues().first()

        dues.filter { it.status != "Paid" && it.dueDate in now..threeDaysFromNow }
            .take(3)
            .forEach { due ->
                val daysLeft = ((due.dueDate - now) / 86_400_000L).toInt().coerceAtLeast(1)
                notificationHelper.notifyDueApproaching("Contact", due.remainingAmount, daysLeft)
            }
    }
}
