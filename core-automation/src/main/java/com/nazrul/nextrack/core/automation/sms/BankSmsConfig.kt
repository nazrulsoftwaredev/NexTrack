@file:Suppress("unused")

package com.nazrul.nextrack.core.automation.sms

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BankSmsConfig @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAllowedSenders(): Set<String> {
        val csv = prefs.getString(KEY_ALLOWED_SENDERS, "")?.trim().orEmpty()
        if (csv.isNotEmpty()) {
            return csv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        }
        return DEFAULT_ALLOWED_SENDERS
    }

    @Suppress("unused")
    fun setAllowedSenders(senders: Set<String>) {
        val csv = senders.joinToString(",")
        prefs.edit { putString(KEY_ALLOWED_SENDERS, csv) }
    }

    fun hasAllowedSenders(): Boolean = getAllowedSenders().isNotEmpty()

    companion object {
        private const val PREFS_NAME = "bank_sms_config"
        private const val KEY_ALLOWED_SENDERS = "allowed_senders"

        // Includes the sender names and short codes present in the provided SMS exports.
        private val DEFAULT_ALLOWED_SENDERS: Set<String> = setOf(
            "bKash",
            "BKASH",
            "16247",
            "Nagad",
            "NAGAD",
            "16167",
            "DBBL",
            "16216",
            "BRAC BANK",
            "BRAC-BANK",
            "BRAC Bank",
            "16221",
            "NexusPay",
            "Rocket",
            "Astha"
        )
    }
}


