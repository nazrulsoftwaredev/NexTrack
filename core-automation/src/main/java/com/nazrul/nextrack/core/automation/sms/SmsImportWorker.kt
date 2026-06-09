package com.nazrul.nextrack.core.automation.sms

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.automation.AutomationManager
import com.nazrul.nextrack.core.notification.engine.NotificationEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class SmsImportWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val importer: SmsTransactionImporter,
    private val engine: NotificationEngine,
    private val automationManager: AutomationManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val result = importer.importNewMessages()
            if (result.skipped) {
                Timber.d("SMS import skipped; no sender rules configured.")
            } else {
                Timber.d("SMS import completed: ${result.importedCount} transactions.")

                if (result.importedCount > 0) {
                    // Real-time notification (bypasses quiet hours)
                    if (result.importedCount == 1) {
                        val txn = result.transactions.first()
                        val notification = engine.createTransactionNotification(txn.amount, txn.type, txn.walletName)
                        if (notification != null) {
                            engine.dispatchRealtime(notification)
                        }
                    } else {
                        val totalAmount = result.transactions.sumOf { it.amount }
                        val types = result.transactions.map { it.type }.distinct().joinToString("/")
                        val notification = engine.createBatchNotification(result.importedCount, totalAmount, types)
                        if (notification != null) {
                            engine.dispatchRealtime(notification)
                        }
                    }

                    // Trigger automation (goal contributions, low balance)
                    for (txn in result.transactions) {
                        automationManager.onTransactionCreated(txn.amount, txn.type, txn.walletId)
                    }
                }
            }
            Result.success()
        } catch (ex: Exception) {
            Timber.e(ex, "SMS import failed.")
            Result.retry()
        }
    }
}
