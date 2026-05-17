package com.nazrul.nextrack.core.automation.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * Real-time SMS receiver. Triggers immediate processing when a bank SMS arrives.
 * Fix 10: Debounced with 5-second initial delay to batch multiple SMS.
 */
class SmsBroadcastReceiver : BroadcastReceiver() {

    companion object {
        private val FINANCIAL_SIGNALS = arrayOf(
            "trxid", "txnid", "bdt", "tk ", "tk.", " tk",
            "credited", "debited",
            "payment", "received", "withdrawn", "transfer", "cash in",
            "cash out", "deposit", "balance", "netbal", "paid"
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        for (smsMessage in messages) {
            val body = smsMessage.messageBody ?: continue

            if (!hasFinancialSignals(body)) continue

            Timber.d("SmsBroadcastReceiver: Financial SMS detected")

            // Fix 10: Debounce with 5-second delay to batch multiple SMS arrivals
            val workRequest = OneTimeWorkRequestBuilder<SmsImportWorker>()
                .setInitialDelay(5, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "sms_broadcast_import",
                ExistingWorkPolicy.KEEP,
                workRequest
            )
            break
        }
    }

    private fun hasFinancialSignals(body: String): Boolean {
        val lower = body.lowercase()
        return FINANCIAL_SIGNALS.any { lower.contains(it) }
    }
}
