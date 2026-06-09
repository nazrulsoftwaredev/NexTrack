package com.nazrul.nextrack.core.notification.model

enum class NotificationType(val channelId: String, val groupKey: String) {
    TRANSACTION("nextrack_transactions", "finance"),
    BATCH_IMPORT("nextrack_transactions", "finance"),
    DAILY_SUMMARY("nextrack_daily_summary", "finance"),
    SPENDING_ALERT("nextrack_alerts", "finance"),
    OVERDUE_DUE("nextrack_alerts", "dues"),
    DUE_APPROACHING("nextrack_reminders", "dues"),
    LOW_BALANCE("nextrack_alerts", "finance"),
    GOAL_MILESTONE("nextrack_reminders", "goals"),
    WORK_LOGGED("nextrack_reminders", "work"),
    WORK_REMINDER("nextrack_reminders", "work"),
    UPCOMING_WORK("nextrack_reminders", "work"),
    WORKFLOW_REMINDER("nextrack_reminders", "work"),
    STORE_DUE_REPORT("nextrack_reminders", "dues"),
    PAYMENT_COLLECTION("nextrack_alerts", "work")
}

enum class NotificationPriority(val androidPriority: Int) {
    CRITICAL(2),  // PRIORITY_MAX
    HIGH(1),      // PRIORITY_HIGH
    MEDIUM(0),    // PRIORITY_DEFAULT
    LOW(-1),      // PRIORITY_LOW
    SILENT(-2);   // PRIORITY_MIN

    val isBypassQuietHours: Boolean
        get() = androidPriority >= 1
}

data class SmartNotification(
    val id: String,
    val type: NotificationType,
    val priority: NotificationPriority,
    val title: String,
    val body: String,
    val destination: String,
    val dedupeKey: String,
    val cooldownMs: Long = 86_400_000L, // default 24h
    val groupKey: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val inboxLines: List<String>? = null, // for InboxStyle
    val actions: List<NotificationAction>? = null
)

data class NotificationAction(
    val label: String,
    val destination: String
)
