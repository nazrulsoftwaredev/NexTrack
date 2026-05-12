package com.nazrul.nextrack.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Smart notification system — only meaningful, actionable notifications.
 *
 * What we send:
 * - Daily financial summary (evening)
 * - Spending alert when significantly over average
 * - Overdue dues reminder
 * - Approaching due reminders with person names
 * - Work day reminder (morning)
 * - Low balance warning
 *
 * What we DON'T send:
 * - Per-transaction alerts (noisy, not helpful)
 * - Goal milestone spam
 * - Batch import counts
 */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val prefs: SharedPreferences = context.getSharedPreferences("nextrack_notif_dedup", Context.MODE_PRIVATE)

    companion object {
        const val CHANNEL_DAILY_SUMMARY = "nextrack_daily_summary"
        const val CHANNEL_ALERTS = "nextrack_alerts"
        const val CHANNEL_REMINDERS = "nextrack_reminders"

        private const val GROUP_DUES = "com.nazrul.nextrack.DUES"

        private const val NOTIF_ID_DAILY_SUMMARY = 1001
        private const val NOTIF_ID_SPENDING_ALERT = 1002
        private const val NOTIF_ID_OVERDUE = 1003
        private const val NOTIF_ID_WORK_REMINDER = 1004
        private const val NOTIF_ID_DUE_BASE = 2000
        private const val NOTIF_ID_LOW_BALANCE = 3000
    }

    init { createChannels() }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        manager.createNotificationChannels(listOf(
            NotificationChannel(CHANNEL_DAILY_SUMMARY, "Daily Summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "End-of-day financial report"
            },
            NotificationChannel(CHANNEL_ALERTS, "Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Overdue dues and spending warnings"
                setShowBadge(true)
            },
            NotificationChannel(CHANNEL_REMINDERS, "Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Work and due date reminders"
            }
        ))
    }

    // ─── Daily Summary (evening) ────────────────────────────────────────────────

    fun notifyDailySummary(income: Double, expense: Double, savings: Double) {
        val key = "daily_summary_${todayKey()}"
        if (isDuplicate(key)) return

        val body = buildString {
            append("Income ৳${fmt(income)} • Expense ৳${fmt(expense)}")
            if (savings > 0) append("\nYou saved ৳${fmt(savings)} today")
            else if (savings < 0) append("\nOverspent by ৳${fmt(-savings)}")
        }
        show(
            id = NOTIF_ID_DAILY_SUMMARY,
            channel = CHANNEL_DAILY_SUMMARY,
            title = "Today's Financial Report",
            content = body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            deepLink = "analytics"
        )
    }

    // ─── Spending Alert ─────────────────────────────────────────────────────────

    fun notifySpendingAlert(todayExpense: Double, avgDailyExpense: Double) {
        val key = "spending_alert_${todayKey()}"
        if (isDuplicate(key)) return

        val pct = ((todayExpense / avgDailyExpense) * 100).toInt()
        show(
            id = NOTIF_ID_SPENDING_ALERT,
            channel = CHANNEL_ALERTS,
            title = "Spending ${pct}% above your daily average",
            content = "৳${fmt(todayExpense)} spent today vs ৳${fmt(avgDailyExpense)} usual",
            priority = NotificationCompat.PRIORITY_HIGH,
            deepLink = "analytics"
        )
    }

    // ─── Overdue Dues ───────────────────────────────────────────────────────────

    fun notifyOverdueDues(count: Int, totalAmount: Double) {
        if (count == 0) return
        val key = "overdue_${todayKey()}"
        if (isDuplicate(key)) return

        show(
            id = NOTIF_ID_OVERDUE,
            channel = CHANNEL_ALERTS,
            title = "$count overdue payment${if (count > 1) "s" else ""} pending",
            content = "৳${fmt(totalAmount)} to collect. Tap to review.",
            priority = NotificationCompat.PRIORITY_HIGH,
            group = GROUP_DUES,
            deepLink = "dues"
        )
    }

    // ─── Approaching Due Reminder ───────────────────────────────────────────────

    fun notifyDueApproaching(personName: String, amount: Double, daysLeft: Int) {
        val key = "due_${personName}_${daysLeft}_${todayKey()}"
        if (isDuplicate(key)) return

        val timeLabel = when (daysLeft) {
            0 -> "Due today"
            1 -> "Due tomorrow"
            else -> "Due in $daysLeft days"
        }
        show(
            id = NOTIF_ID_DUE_BASE + personName.hashCode().and(0xFF),
            channel = CHANNEL_REMINDERS,
            title = "$timeLabel — $personName",
            content = "৳${fmt(amount)} remaining",
            priority = NotificationCompat.PRIORITY_DEFAULT,
            group = GROUP_DUES,
            deepLink = "dues"
        )
    }

    // ─── Work Day Reminder (morning) ────────────────────────────────────────────

    fun notifyWorkReminder(count: Int, firstTitle: String) {
        val key = "work_reminder_${todayKey()}"
        if (isDuplicate(key)) return

        val content = if (count == 1) firstTitle
        else "$firstTitle + ${count - 1} more"

        show(
            id = NOTIF_ID_WORK_REMINDER,
            channel = CHANNEL_REMINDERS,
            title = "You have $count project${if (count > 1) "s" else ""} today",
            content = content,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            deepLink = "calendar"
        )
    }

    // ─── Low Balance Warning ────────────────────────────────────────────────────

    fun notifyLowBalance(walletName: String, balance: Double) {
        val key = "low_bal_${walletName}_${todayKey()}"
        if (isDuplicate(key)) return

        show(
            id = NOTIF_ID_LOW_BALANCE + walletName.hashCode().and(0xFF),
            channel = CHANNEL_ALERTS,
            title = "Low balance: $walletName",
            content = "Only ৳${fmt(balance)} remaining",
            priority = NotificationCompat.PRIORITY_DEFAULT,
            deepLink = "wallets"
        )
    }

    // ─── Legacy compat (used by AutomationManager) ──────────────────────────────

    fun showNotification(title: String, content: String) {
        show(
            id = (System.currentTimeMillis() % 9000 + 5000).toInt(),
            channel = CHANNEL_REMINDERS,
            title = title,
            content = content,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            deepLink = "dashboard"
        )
    }

    // Keep signature for compile compat but do nothing — we don't want these
    fun notifyTransaction(amount: Double, type: String, walletName: String) { /* no-op */ }
    fun notifyBatchImport(count: Int, totalAmount: Double, type: String) { /* no-op */ }

    // ─── Internal ───────────────────────────────────────────────────────────────

    private fun show(
        id: Int,
        channel: String,
        title: String,
        content: String,
        priority: Int,
        group: String? = null,
        deepLink: String? = null
    ) {
        if (!hasPermission()) return

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(getNotificationIcon())
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(priority)
            .setAutoCancel(true)
            .setColor(0xFF1B5E20.toInt())

        if (group != null) builder.setGroup(group)
        if (deepLink != null) builder.setContentIntent(createDeepLinkIntent(deepLink))

        manager.notify(id, builder.build())
    }

    private fun createDeepLinkIntent(route: String): PendingIntent {
        val intent = Intent().apply {
            setClassName(context.packageName, "com.nazrul.nextrack.MainActivity")
            putExtra("navigate_to", route)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, route.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getNotificationIcon(): Int {
        val resId = context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
        return if (resId != 0) resId else android.R.drawable.ic_popup_reminder
    }

    private fun isDuplicate(key: String): Boolean {
        val lastShown = prefs.getLong(key, 0L)
        val now = System.currentTimeMillis()
        if (now - lastShown < 6 * 3600_000L) return true
        prefs.edit().putLong(key, now).apply()
        return false
    }

    private fun todayKey(): String = (System.currentTimeMillis() / 86_400_000L).toString()

    private fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun fmt(amount: Double): String = String.format("%,.0f", amount)
}
