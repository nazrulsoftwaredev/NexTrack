package com.nazrul.nextrack.core.automation

import com.nazrul.nextrack.core.automation.reconciliation.ReconciliationScheduler
import com.nazrul.nextrack.core.automation.sms.SmsImportScheduler
import com.nazrul.nextrack.core.notification.NotificationScheduler
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single entry point to schedule all background automation.
 * Called once from Application.onCreate() or MainActivity.
 */
@Singleton
class AutoWorkScheduler @Inject constructor(
    private val smsImportScheduler: SmsImportScheduler,
    private val notificationScheduler: NotificationScheduler,
    private val reconciliationScheduler: ReconciliationScheduler
) {
    fun initializeAll() {
        // Real-time SMS import (15-min fallback; BroadcastReceiver handles instant)
        smsImportScheduler.schedulePeriodicImports()
        // Smart notifications (daily summary at 9 PM, overdue checks, spending alerts)
        notificationScheduler.scheduleAll()
        // Daily balance verification
        reconciliationScheduler.scheduleReconciliation()
    }
}
