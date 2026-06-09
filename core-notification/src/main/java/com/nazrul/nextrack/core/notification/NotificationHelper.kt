package com.nazrul.nextrack.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.nazrul.nextrack.core.domain.money.formatMoneyWithSymbol
import com.nazrul.nextrack.core.notification.model.NotificationPriority
import com.nazrul.nextrack.core.notification.model.SmartNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UI-only notification renderer. Receives SmartNotification and renders it as Android notification.
 * All business logic, dedup, and policy are handled by NotificationEngine/Policy/Dispatcher.
 */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val EXTRA_DESTINATION = "navigate_to"
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channels = listOf(
            NotificationChannel("nextrack_transactions", "Transactions", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Real-time transaction alerts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 200, 100, 200)
            },
            NotificationChannel("nextrack_daily_summary", "Daily Summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Daily financial digest"
            },
            NotificationChannel("nextrack_alerts", "Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Spending alerts and overdue warnings"
                enableVibration(true)
            },
            NotificationChannel("nextrack_reminders", "Reminders", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Gentle reminders for dues, goals, and work"
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun show(notification: SmartNotification) {
        if (!hasPermission()) return

        val builder = NotificationCompat.Builder(context, notification.type.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setPriority(notification.priority.androidPriority)
            .setAutoCancel(true)
            .setContentIntent(createOpenIntent(notification.destination))
            .setGroup(notification.groupKey ?: notification.type.groupKey)

        // InboxStyle for multi-line notifications
        if (!notification.inboxLines.isNullOrEmpty()) {
            val style = NotificationCompat.InboxStyle()
            notification.inboxLines.forEach { style.addLine(it) }
            style.setSummaryText(notification.body)
            builder.setStyle(style)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
        }

        // Rich actions
        notification.actions?.take(2)?.forEach { action ->
            val intent = createOpenIntent(action.destination)
            builder.addAction(0, action.label, intent)
        }

        manager.notify(notification.id.hashCode(), builder.build())
    }

    // Legacy methods for backward compatibility with SmsImportWorker/AutomationManager
    fun notifyTransaction(amount: Double, type: String, walletName: String) {
        show(SmartNotification(
            id = "txn_${System.currentTimeMillis()}",
            type = com.nazrul.nextrack.core.notification.model.NotificationType.TRANSACTION,
            priority = if (amount >= 5000) NotificationPriority.HIGH else NotificationPriority.MEDIUM,
            title = "Transaction Detected",
            body = "${amount.formatMoneyWithSymbol()} ${type.lowercase(java.util.Locale.getDefault())} in $walletName",
            destination = "wallets",
            dedupeKey = "txn_${type}_${amount.toInt()}"
        ))
    }

    fun notifyBatchImport(count: Int, totalAmount: Double, type: String) {
        if (count == 0) return
        show(SmartNotification(
            id = "batch_${System.currentTimeMillis()}",
            type = com.nazrul.nextrack.core.notification.model.NotificationType.BATCH_IMPORT,
            priority = NotificationPriority.MEDIUM,
            title = "Import Completed",
            body = "$count transactions imported",
            destination = "wallets",
            dedupeKey = "batch_import"
        ))
    }

    fun notifyLowBalance(walletName: String, balance: Double) {
        show(SmartNotification(
            id = "low_bal_${walletName.hashCode()}",
            type = com.nazrul.nextrack.core.notification.model.NotificationType.LOW_BALANCE,
            priority = NotificationPriority.MEDIUM,
            title = "Balance Alert",
            body = "$walletName balance is ${balance.formatMoneyWithSymbol()}",
            destination = "wallets",
            dedupeKey = "low_balance_$walletName"
        ))
    }

    fun notifyWorkCompleted(projectTitle: String, hoursWorked: Double) {
        val content = if (hoursWorked > 0) {
            val hourStr = if (hoursWorked == hoursWorked.toLong().toDouble()) "${hoursWorked.toLong()}h" else "${"%.1f".format(hoursWorked)}h"
            "$hourStr recorded for $projectTitle"
        } else {
            "Activity recorded for $projectTitle"
        }
        show(SmartNotification(
            id = "work_${System.currentTimeMillis()}",
            type = com.nazrul.nextrack.core.notification.model.NotificationType.WORK_LOGGED,
            priority = NotificationPriority.LOW,
            title = "Work Logged",
            body = content,
            destination = "work",
            dedupeKey = "work_logged_$projectTitle"
        ))
    }

    fun showNotification(title: String, content: String) {
        show(SmartNotification(
            id = "generic_${System.currentTimeMillis()}",
            type = com.nazrul.nextrack.core.notification.model.NotificationType.WORK_REMINDER,
            priority = NotificationPriority.LOW,
            title = title,
            body = content,
            destination = "dashboard",
            dedupeKey = "generic_${title.hashCode()}"
        ))
    }

    private fun createOpenIntent(destination: String): PendingIntent {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent().apply { setClassName(context, "com.nazrul.nextrack.MainActivity") }
        launchIntent.putExtra(EXTRA_DESTINATION, destination)
        launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        return PendingIntent.getActivity(
            context, destination.hashCode(), launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }
}
