package com.nazrul.nextrack.core.automation.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import timber.log.Timber

/**
 * Real-time SMS receiver. Triggers immediate processing when a bank SMS arrives.
 * Falls back to periodic WorkManager import for any missed messages.
 */
class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        for (smsMessage in messages) {
            val sender = smsMessage.displayOriginatingAddress ?: continue
            val body = smsMessage.messageBody ?: continue

            // Quick check: does this look like a financial SMS?
            if (!hasFinancialSignals(body)) continue

            Timber.d("SmsBroadcastReceiver: Financial SMS detected from $sender")

            // Enqueue immediate one-time import work
            val workRequest = OneTimeWorkRequestBuilder<SmsImportWorker>()
                .setInputData(
                    Data.Builder()
                        .putString("trigger", "broadcast")
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
            // Only need to trigger once per batch
            break
        }
    }

    private fun hasFinancialSignals(body: String): Boolean {
        val lower = body.lowercase()
        val signals = listOf(
            "trxid", "txnid", "bdt", " tk ", "credited", "debited",
            "payment", "received", "withdrawn", "transfer", "cash in",
            "cash out", "deposit", "balance"
        )
        return signals.any { lower.contains(it) }
    }
}
