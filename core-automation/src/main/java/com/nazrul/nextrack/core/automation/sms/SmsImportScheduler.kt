package com.nazrul.nextrack.core.automation.sms

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsImportScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager = WorkManager.getInstance(context)

    /**
     * Periodic fallback import every 15 minutes.
     * The BroadcastReceiver handles real-time detection;
     * this catches any SMS missed while the receiver was inactive.
     */
    fun schedulePeriodicImports() {
        val workRequest = PeriodicWorkRequestBuilder<SmsImportWorker>(
            15, TimeUnit.MINUTES
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(true)
                .setRequiresStorageNotLow(true)
                .build()
        ).build()

        workManager.enqueueUniquePeriodicWork(
            "sms_import",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }
}
