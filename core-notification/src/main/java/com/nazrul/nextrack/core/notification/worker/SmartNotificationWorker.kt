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

        val summary = transactionRepository.getDashboardSummary(startOfDay, endOfDay).first()
        val income = summary.income
        val expense = summary.expense

        if (income > 0 || expense > 0) {
            notificationHelper.notifyDailySummary(income, expense, income - expense)
        }

        // Spending alert: compare today's expense to 30-day average
        val thirtyDaysAgo = startOfDay - (30L * 86_400_000L)
        val monthSummary = transactionRepository.getDashboardSummary(thirtyDaysAgo, startOfDay).first()
        val avgDaily = if (monthSummary.expense > 0) monthSummary.expense / 30.0 else 0.0

        if (avgDaily > 0 && expense > avgDaily * 1.5) {
            notificationHelper.notifySpendingAlert(expense, avgDaily)
        }
    }

    private suspend fun checkOverdueDues() {
        val now = System.currentTimeMillis()
        val overdueCount = dueRepository.getOverdueDueCount(now)

        if (overdueCount > 0) {
            val total = dueRepository.getOverdueTotalRemaining(now)
            notificationHelper.notifyOverdueDues(overdueCount, total)
        }
    }

    private suspend fun checkApproachingDues() {
        val now = System.currentTimeMillis()
        val threeDaysFromNow = now + (3L * 86_400_000L)
        val count = dueRepository.getApproachingDueCount(now, threeDaysFromNow)

        if (count > 0) {
            notificationHelper.notifyDueApproaching("Contact", 0.0, count)
        }
    }
}
