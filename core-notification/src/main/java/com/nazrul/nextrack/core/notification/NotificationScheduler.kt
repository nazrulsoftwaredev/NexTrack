package com.nazrul.nextrack.core.notification

import android.content.Context
import androidx.work.*
import com.nazrul.nextrack.core.notification.worker.SmartNotificationWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager = WorkManager.getInstance(context)

    /**
     * Schedule all smart notifications:
     * - Daily summary at 9 PM
     * - Overdue/approaching due checks twice daily
     */
    fun scheduleAll() {
        scheduleDailySmartCheck()
    }

    private fun scheduleDailySmartCheck() {
        // Calculate delay to next 9 PM
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 21)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
        }
        val delayMs = target.timeInMillis - now.timeInMillis

        val workRequest = PeriodicWorkRequestBuilder<SmartNotificationWorker>(
            1, TimeUnit.DAYS
        ).setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            ).build()

        workManager.enqueueUniquePeriodicWork(
            "smart_notifications",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    // Legacy compat
    fun scheduleOverdueChecks() = scheduleAll()
    fun scheduleDailyReminder() = scheduleAll()
}
