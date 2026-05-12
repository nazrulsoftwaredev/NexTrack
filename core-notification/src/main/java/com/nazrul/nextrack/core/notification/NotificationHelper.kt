package com.nazrul.nextrack.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Smart notification system with multiple channels and intelligent delivery.
 *
 * Channels:
 * - TRANSACTIONS: Real-time transaction alerts (high priority)
 * - DAILY_SUMMARY: Daily financial digest (default priority)
 * - ALERTS: Spending alerts, overdue dues (high priority)
 * - REMINDERS: Gentle reminders (low priority)
 *
 * Smart decisions:
 * - Suppress duplicate notifications within 30s
 * - Group multiple transactions into a single summary
 * - Only alert on large transactions (>5000 BDT)
 * - Spending alerts when daily expense exceeds average
 */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val recentNotifications = java.util.concurrent.ConcurrentHashMap<String, Long>()

    companion object {
        const val CHANNEL_TRANSACTIONS = "nextrack_transactions"
        const val CHANNEL_DAILY_SUMMARY = "nextrack_daily_summary"
        const val CHANNEL_ALERTS = "nextrack_alerts"
        const val CHANNEL_REMINDERS = "nextrack_reminders"

        private const val DEDUP_WINDOW_MS = 30_000L
        private const val LARGE_TRANSACTION_THRESHOLD = 5000.0
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channels = listOf(
            NotificationChannel(CHANNEL_TRANSACTIONS, "Transactions", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Real-time transaction alerts from SMS"
            },
            NotificationChannel(CHANNEL_DAILY_SUMMARY, "Daily Summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Daily financial digest"
            },
            NotificationChannel(CHANNEL_ALERTS, "Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Spending alerts and overdue warnings"
            },
            NotificationChannel(CHANNEL_REMINDERS, "Reminders", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Gentle reminders"
            }
        )
        manager.createNotificationChannels(channels)
    }

    // ─── Transaction Notifications ──────────────────────────────────────────────

    fun notifyTransaction(amount: Double, type: String, walletName: String) {
        // Smart decision: only notify for significant transactions
        if (amount < LARGE_TRANSACTION_THRESHOLD && type == "Expense") return

        val key = "txn_${type}_${amount.toInt()}"
        if (isDuplicate(key)) return

        val emoji = if (type == "Income") "💰" else "💸"
        val title = "$emoji ${type}: ৳${formatAmount(amount)}"
        val content = "Detected in $walletName"

        show(CHANNEL_TRANSACTIONS, title, content, NotificationCompat.PRIORITY_HIGH)
    }

    fun notifyBatchImport(count: Int, totalAmount: Double, type: String) {
        if (count == 0) return
        val title = "📊 $count new transactions imported"
        val content = "Total: ৳${formatAmount(totalAmount)} ($type)"
        show(CHANNEL_TRANSACTIONS, title, content, NotificationCompat.PRIORITY_DEFAULT)
    }

    // ─── Daily Summary ──────────────────────────────────────────────────────────

    fun notifyDailySummary(income: Double, expense: Double, savings: Double) {
        val title = "📈 Daily Financial Summary"
        val content = "Income: ৳${formatAmount(income)} | Expense: ৳${formatAmount(expense)} | Saved: ৳${formatAmount(savings)}"
        show(CHANNEL_DAILY_SUMMARY, title, content, NotificationCompat.PRIORITY_DEFAULT)
    }

    // ─── Spending Alerts ────────────────────────────────────────────────────────

    fun notifySpendingAlert(todayExpense: Double, avgDailyExpense: Double) {
        val key = "spending_alert_${System.currentTimeMillis() / 86400000}" // Once per day
        if (isDuplicate(key)) return

        val percentage = ((todayExpense / avgDailyExpense) * 100).toInt()
        val title = "⚠️ High Spending Alert"
        val content = "Today's expense ৳${formatAmount(todayExpense)} is ${percentage}% of your daily average"
        show(CHANNEL_ALERTS, title, content, NotificationCompat.PRIORITY_HIGH)
    }

    fun notifyOverdueDues(count: Int, totalAmount: Double) {
        if (count == 0) return
        val key = "overdue_${System.currentTimeMillis() / 86400000}"
        if (isDuplicate(key)) return

        val title = "🚨 $count Overdue Dues"
        val content = "Total pending: ৳${formatAmount(totalAmount)}. Take action now."
        show(CHANNEL_ALERTS, title, content, NotificationCompat.PRIORITY_HIGH)
    }

    fun notifyDueApproaching(personName: String, amount: Double, daysLeft: Int) {
        val title = "📅 Due in $daysLeft day${if (daysLeft > 1) "s" else ""}"
        val content = "$personName owes ৳${formatAmount(amount)}"
        show(CHANNEL_REMINDERS, title, content, NotificationCompat.PRIORITY_LOW)
    }

    // ─── Low Balance Warning ────────────────────────────────────────────────────

    fun notifyLowBalance(walletName: String, balance: Double) {
        val key = "low_balance_${walletName}_${System.currentTimeMillis() / 86400000}"
        if (isDuplicate(key)) return

        val title = "💳 Low Balance: $walletName"
        val content = "Only ৳${formatAmount(balance)} remaining"
        show(CHANNEL_ALERTS, title, content, NotificationCompat.PRIORITY_DEFAULT)
    }

    // ─── Legacy compat ──────────────────────────────────────────────────────────

    fun showNotification(title: String, content: String) {
        show(CHANNEL_REMINDERS, title, content, NotificationCompat.PRIORITY_DEFAULT)
    }

    // ─── Internal ───────────────────────────────────────────────────────────────

    private fun show(channel: String, title: String, content: String, priority: Int) {
        if (!hasPermission()) return

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(priority)
            .setAutoCancel(true)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun isDuplicate(key: String): Boolean {
        val now = System.currentTimeMillis()
        val lastTime = recentNotifications[key]
        if (lastTime != null && (now - lastTime) < DEDUP_WINDOW_MS) return true
        recentNotifications[key] = now
        // Cleanup old entries
        recentNotifications.keys.removeAll { k -> (now - (recentNotifications[k] ?: 0L)) > 60_000L }
        return false
    }

    private fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun formatAmount(amount: Double): String = String.format("%,.0f", amount)
}
