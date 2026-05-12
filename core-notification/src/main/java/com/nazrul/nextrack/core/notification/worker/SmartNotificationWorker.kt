package com.nazrul.nextrack.core.notification.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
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
    private val workLogRepository: WorkLogRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour in 6..12) {
                // Morning: remind about today's work and approaching dues
                checkWorkReminder()
                checkApproachingDues()
            } else {
                // Evening: daily summary and overdue alerts
                checkDailySummary()
                checkOverdueDues()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private suspend fun checkDailySummary() {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 86_400_000L

        val summary = transactionRepository.getDashboardSummary(startOfDay, endOfDay).first()
        if (summary.income > 0 || summary.expense > 0) {
            notificationHelper.notifyDailySummary(summary.income, summary.expense, summary.income - summary.expense)
        }

        // Spending alert only if significantly over average
        val thirtyDaysAgo = startOfDay - (30L * 86_400_000L)
        val monthSummary = transactionRepository.getDashboardSummary(thirtyDaysAgo, startOfDay).first()
        val avgDaily = if (monthSummary.expense > 0) monthSummary.expense / 30.0 else 0.0
        if (avgDaily > 0 && summary.expense > avgDaily * 1.5) {
            notificationHelper.notifySpendingAlert(summary.expense, avgDaily)
        }
    }

    private suspend fun checkOverdueDues() {
        val now = System.currentTimeMillis()
        val count = dueRepository.getOverdueDueCount(now)
        if (count > 0) {
            val total = dueRepository.getOverdueTotalRemaining(now)
            notificationHelper.notifyOverdueDues(count, total)
        }
    }

    private suspend fun checkApproachingDues() {
        val now = System.currentTimeMillis()
        val threeDaysFromNow = now + (3L * 86_400_000L)
        val dues = dueRepository.getApproachingDueDetails(now, threeDaysFromNow)
        for ((personName, amount, dueDate) in dues) {
            val daysLeft = ((dueDate - now) / 86_400_000L).toInt()
            notificationHelper.notifyDueApproaching(personName, amount, daysLeft)
        }
    }

    private suspend fun checkWorkReminder() {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 86_400_000L

        val todayWork = workLogRepository.getWorkLogsByDateRange(startOfDay, endOfDay).first()
        val pending = todayWork.filter { it.status != "Completed" }
        if (pending.isNotEmpty()) {
            notificationHelper.notifyWorkReminder(
                count = pending.size,
                firstTitle = pending.first().title
            )
        }
    }
}
