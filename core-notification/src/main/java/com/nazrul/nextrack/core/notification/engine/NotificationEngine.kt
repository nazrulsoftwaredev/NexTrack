package com.nazrul.nextrack.core.notification.engine

import com.nazrul.nextrack.core.domain.money.formatMoneyWithSymbol
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.notification.dispatcher.NotificationDispatcher
import com.nazrul.nextrack.core.notification.model.NotificationType
import com.nazrul.nextrack.core.notification.model.NotificationPriority
import com.nazrul.nextrack.core.notification.model.SmartNotification
import com.nazrul.nextrack.core.notification.rules.*
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationEngine @Inject constructor(
    private val dispatcher: NotificationDispatcher,
    private val settingsRepository: SettingsRepository,
    private val overdueDueRule: OverdueDueRule,
    private val dueApproachingRule: DueApproachingRule,
    private val spendingAlertRule: SpendingAlertRule,
    private val dailySummaryRule: DailySummaryRule,
    private val goalMilestoneRule: GoalMilestoneRule,
    private val lowBalanceRule: LowBalanceRule,
    private val workReminderRule: WorkReminderRule,
    private val upcomingWorkReminderRule: UpcomingWorkReminderRule,
    private val workflowStepReminderRule: WorkflowStepReminderRule,
    private val storeDueReportingRule: StoreDueReportingRule
) {
    private val rules: List<NotificationRule> = listOf(
        overdueDueRule, dueApproachingRule, spendingAlertRule,
        dailySummaryRule, goalMilestoneRule, lowBalanceRule, workReminderRule,
        upcomingWorkReminderRule, workflowStepReminderRule, storeDueReportingRule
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
        notifications.forEach { dispatcher.dispatch(it) }
    }

    /** For real-time events (SMS transactions) — bypasses quiet hours */
    suspend fun dispatchRealtime(notification: SmartNotification) {
        dispatcher.dispatchImmediate(notification)
    }

    /** Helper to create transaction notification from SMS import */
    suspend fun createTransactionNotification(amount: Double, type: String, walletName: String): SmartNotification? {
        val settings = settingsRepository.getSettings().first()
        if (!settings.transactionAlerts || amount < settings.minAlertAmount) {
            Timber.d("Transaction alert skipped: alerts enabled=${settings.transactionAlerts}, amount=$amount (min=${settings.minAlertAmount})")
            return null
        }
        return SmartNotification(
            id = "txn_${System.currentTimeMillis()}",
            type = NotificationType.TRANSACTION,
            priority = if (amount >= settings.minAlertAmount) NotificationPriority.HIGH else NotificationPriority.MEDIUM,
            title = if (type == "Income") "Received ${amount.formatMoneyWithSymbol()}" else "Spent ${amount.formatMoneyWithSymbol()}",
            body = "$walletName • Auto-detected",
            destination = "wallets",
            dedupeKey = "txn_${type}_${amount.toInt()}_${System.currentTimeMillis() / 10000}",
            cooldownMs = 30_000L
        )
    }

    suspend fun createBatchNotification(count: Int, totalAmount: Double, types: String): SmartNotification? {
        val settings = settingsRepository.getSettings().first()
        if (!settings.transactionAlerts) {
            Timber.d("Batch import alert skipped: transaction alerts disabled")
            return null
        }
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
