package com.nazrul.nextrack.core.notification.engine

import com.nazrul.nextrack.core.domain.money.formatMoneyWithSymbol
import com.nazrul.nextrack.core.notification.dispatcher.NotificationDispatcher
import com.nazrul.nextrack.core.notification.model.NotificationType
import com.nazrul.nextrack.core.notification.model.NotificationPriority
import com.nazrul.nextrack.core.notification.model.SmartNotification
import com.nazrul.nextrack.core.notification.rules.*
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationEngine @Inject constructor(
    private val dispatcher: NotificationDispatcher,
    private val overdueDueRule: OverdueDueRule,
    private val dueApproachingRule: DueApproachingRule,
    private val spendingAlertRule: SpendingAlertRule,
    private val dailySummaryRule: DailySummaryRule,
    private val goalMilestoneRule: GoalMilestoneRule,
    private val lowBalanceRule: LowBalanceRule,
    private val workReminderRule: WorkReminderRule
) {
    private val rules: List<NotificationRule> = listOf(
        overdueDueRule, dueApproachingRule, spendingAlertRule,
        dailySummaryRule, goalMilestoneRule, lowBalanceRule, workReminderRule
    )

    suspend fun run() {
        val notifications = rules.flatMap { rule ->
            try {
                rule.evaluate()
            } catch (e: Exception) {
                Timber.e(e, "Rule ${rule::class.simpleName} failed")
                emptyList()
            }
        }.sortedBy { it.priority.ordinal } // CRITICAL first

        Timber.d("NotificationEngine: ${notifications.size} notifications from ${rules.size} rules")
        notifications.forEach(dispatcher::dispatch)
    }

    /** For real-time events (SMS transactions) — bypasses quiet hours */
    fun dispatchRealtime(notification: SmartNotification) {
        dispatcher.dispatchImmediate(notification)
    }

    /** Helper to create transaction notification from SMS import */
    fun createTransactionNotification(amount: Double, type: String, walletName: String): SmartNotification {
        return SmartNotification(
            id = "txn_${System.currentTimeMillis()}",
            type = NotificationType.TRANSACTION,
            priority = if (amount >= 5000) NotificationPriority.HIGH else NotificationPriority.MEDIUM,
            title = if (type == "Income") "Received ${amount.formatMoneyWithSymbol()}" else "Spent ${amount.formatMoneyWithSymbol()}",
            body = "$walletName • Auto-detected",
            destination = "wallets",
            dedupeKey = "txn_${type}_${amount.toInt()}_${System.currentTimeMillis() / 10000}",
            cooldownMs = 30_000L
        )
    }

    fun createBatchNotification(count: Int, totalAmount: Double, types: String): SmartNotification {
        val incomeCount = types.split("/").count { it.equals("Income", true) }
        val summary = if (incomeCount > 0 && incomeCount < count) {
            "$incomeCount income, ${count - incomeCount} expense"
        } else types.lowercase()

        return SmartNotification(
            id = "batch_${System.currentTimeMillis()}",
            type = NotificationType.BATCH_IMPORT,
            priority = NotificationPriority.MEDIUM,
            title = "$count new transactions • ${totalAmount.formatMoneyWithSymbol()}",
            body = summary,
            destination = "wallets",
            dedupeKey = "batch_${System.currentTimeMillis() / 60000}",
            cooldownMs = 60_000L
        )
    }
}
