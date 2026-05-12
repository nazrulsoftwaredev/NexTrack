package com.nazrul.nextrack.core.notification

import android.content.Context
import androidx.work.*
import com.nazrul.nextrack.core.notification.worker.DataArchivalWorker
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

    fun scheduleAll() {
        scheduleMorningCheck()
        scheduleEveningCheck()
        scheduleDataArchival()
    }

    private fun scheduleMorningCheck() {
        val delay = delayUntilHour(8)
        val request = PeriodicWorkRequestBuilder<SmartNotificationWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().build()) // No constraints - always run
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            "smart_notifications_morning",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun scheduleEveningCheck() {
        val delay = delayUntilHour(21)
        val request = PeriodicWorkRequestBuilder<SmartNotificationWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().build()) // No constraints - always run
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            "smart_notifications_evening",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun scheduleDataArchival() {
        val request = PeriodicWorkRequestBuilder<DataArchivalWorker>(7, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .setRequiresStorageNotLow(true)
                    .build()
            ).build()

        workManager.enqueueUniquePeriodicWork(
            "data_archival",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun delayUntilHour(hour: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
        }
        return target.timeInMillis - now.timeInMillis
    }

    // Legacy compat
    fun scheduleOverdueChecks() = scheduleAll()
    fun scheduleDailyReminder() = scheduleAll()
}
