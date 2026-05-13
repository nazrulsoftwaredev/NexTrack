package com.nazrul.nextrack.core.automation.reconciliation

import android.content.Context
import androidx.work.*
import com.nazrul.nextrack.core.automation.worker.BalanceReconciliationWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReconciliationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun scheduleReconciliation() {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<BalanceReconciliationWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "BalanceReconciliation",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /** Trigger immediate balance reconciliation (e.g. after SMS import for a new wallet) */
    fun reconcileNow() {
        val request = OneTimeWorkRequestBuilder<BalanceReconciliationWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "BalanceReconciliationImmediate",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
