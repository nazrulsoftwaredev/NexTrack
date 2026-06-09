package com.nazrul.nextrack.core.domain.model

data class AppSettings(
    // Notifications
    val transactionAlerts: Boolean = true,
    val dailySummary: Boolean = true,
    val spendingAlerts: Boolean = true,
    val reminders: Boolean = true,
    val minAlertAmount: Int = 5000,
    val summaryHour: Int = 21,
    val summaryMinute: Int = 0,
    val overdueDueAlerts: Boolean = true,
    val lowBalanceWarning: Boolean = true,
    // SMS
    val smsAutoImport: Boolean = true,
    val smsRealtime: Boolean = true,
    val smsBackgroundScan: Boolean = true,
    val smsAllowedSenders: Set<String> = DEFAULT_SENDERS,
    // Data
    val autoArchive: Boolean = true,
    val balanceReconciliation: Boolean = true,
    // Appearance
    val currencySymbol: String = "৳",
    val numberFormat: String = "south_asian",
    val hapticFeedback: Boolean = true,
    val themeMode: String = "System",
    // Quick Due
    val quickDueStoreId: Long = 0L,
    val quickDueItemName: String = "",
    val quickDueItemPrice: Double = 0.0
) {
    companion object {
        val DEFAULT_SENDERS = setOf("bKash", "Nagad", "DBBL", "BRAC BANK", "NexusPay", "Rocket", "Astha")
        val CURRENCY_OPTIONS = listOf("৳", "$", "€", "£", "₹")
        val NUMBER_FORMAT_OPTIONS = listOf("south_asian" to "1,00,000", "international" to "100,000")
    }
}
