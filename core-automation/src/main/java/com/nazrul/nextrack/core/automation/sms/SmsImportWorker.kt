package com.nazrul.nextrack.core.automation.sms

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nazrul.nextrack.core.notification.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class SmsImportWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val importer: SmsTransactionImporter,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val result = importer.importNewMessages()
            if (result.skipped) {
                Timber.d("SMS import skipped; no sender rules configured.")
            } else {
                Timber.d("SMS import completed: ${result.importedCount} transactions.")

                // Notify user about imported transactions
                result.transactions.forEach { txn ->
                    notificationHelper.notifyTransaction(txn.amount, txn.type, txn.walletName)
                }
            }
            Result.success()
        } catch (ex: Exception) {
            Timber.e(ex, "SMS import failed.")
            Result.retry()
        }
    }
}
