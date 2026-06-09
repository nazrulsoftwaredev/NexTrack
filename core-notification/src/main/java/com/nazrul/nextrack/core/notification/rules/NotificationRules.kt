package com.nazrul.nextrack.core.notification.rules

import com.nazrul.nextrack.core.domain.money.formatMoneyWithSymbol
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.GoalRepository
import com.nazrul.nextrack.core.domain.repository.TransactionRepository
import com.nazrul.nextrack.core.domain.repository.WalletRepository
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.domain.repository.WorkLogRepository
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.notification.model.*
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject

class OverdueDueRule @Inject constructor(
    private val dueRepository: DueRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.overdueDueAlerts) return emptyList()

        val now = System.currentTimeMillis()
        val count = dueRepository.getOverdueDueCount(now)
        if (count == 0) return emptyList()
        val total = dueRepository.getOverdueTotalRemaining(now)
        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

        return listOf(SmartNotification(
            id = "overdue_${now / 86400000}",
            type = NotificationType.OVERDUE_DUE,
            priority = NotificationPriority.HIGH,
            title = "$count Overdue Due${if (count > 1) "s" else ""}",
            body = "${total.formatMoneyWithSymbol()} pending collection",
            destination = "dues",
            dedupeKey = "overdue_daily_$dateStr",
            cooldownMs = 86_400_000L
        ))
    }
}

class DueApproachingRule @Inject constructor(
    private val dueRepository: DueRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.reminders) return emptyList()

        val now = System.currentTimeMillis()
        val threeDays = now + 3 * 86_400_000L
        val count = dueRepository.getApproachingDueCount(now, threeDays)
        if (count == 0) return emptyList()
        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

        return listOf(SmartNotification(
            id = "approaching_${now / 86400000}",
            type = NotificationType.DUE_APPROACHING,
            priority = NotificationPriority.MEDIUM,
            title = "$count payment${if (count > 1) "s" else ""} due soon",
            body = "Review upcoming dues in the next 3 days",
            destination = "dues",
            dedupeKey = "due_approaching_daily_$dateStr",
            cooldownMs = 21_600_000L // 6h
        ))
    }
}

class SpendingAlertRule @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.spendingAlerts) return emptyList()

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 86_400_000L
        val thirtyDaysAgo = startOfDay - 30 * 86_400_000L

        val todaySummary = transactionRepository.getDashboardSummary(startOfDay, endOfDay).first()
        val monthSummary = transactionRepository.getDashboardSummary(thirtyDaysAgo, startOfDay).first()
        val avgDaily = if (monthSummary.expense > 0) monthSummary.expense / 30.0 else return emptyList()

        if (todaySummary.expense <= avgDaily * 1.5) return emptyList()

        val pct = ((todaySummary.expense / avgDaily) * 100).toInt()
        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

        return listOf(SmartNotification(
            id = "spending_${startOfDay}",
            type = NotificationType.SPENDING_ALERT,
            priority = NotificationPriority.HIGH,
            title = "Spending Alert — ${pct}% of daily average",
            body = "Today ${todaySummary.expense.formatMoneyWithSymbol()} vs average ${avgDaily.formatMoneyWithSymbol()}/day",
            destination = "analytics",
            dedupeKey = "spending_alert_daily_$dateStr",
            cooldownMs = 86_400_000L
        ))
    }
}

class DailySummaryRule @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.dailySummary) return emptyList()

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 86_400_000L

        val summary = transactionRepository.getDashboardSummary(startOfDay, endOfDay).first()
        if (summary.income == 0.0 && summary.expense == 0.0) return emptyList()

        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

        return listOf(SmartNotification(
            id = "summary_${startOfDay}",
            type = NotificationType.DAILY_SUMMARY,
            priority = NotificationPriority.LOW,
            title = "Daily Financial Summary",
            body = "Income ${summary.income.formatMoneyWithSymbol()} • Expense ${summary.expense.formatMoneyWithSymbol()} • Net ${(summary.income - summary.expense).formatMoneyWithSymbol()}",
            destination = "analytics",
            dedupeKey = "daily_summary_$dateStr",
            cooldownMs = 86_400_000L
        ))
    }
}

class GoalMilestoneRule @Inject constructor(
    private val goalRepository: GoalRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.reminders) return emptyList()

        val goals = goalRepository.getAllGoals().first()
        return goals.filter { !it.isCompleted && it.targetAmount > 0 }.mapNotNull { goal ->
            val progress = (goal.currentAmount / goal.targetAmount).toFloat()
            val milestone = when {
                progress >= 1.0f -> "Completed"
                progress >= 0.75f -> "75% Reached"
                progress >= 0.50f -> "Halfway"
                progress >= 0.25f -> "25% Reached"
                else -> return@mapNotNull null
            }
            SmartNotification(
                id = "goal_${goal.id}_${(progress * 4).toInt()}",
                type = NotificationType.GOAL_MILESTONE,
                priority = NotificationPriority.LOW,
                title = "Goal Progress — $milestone",
                body = "${goal.title}: ${(progress * 100).toInt()}% of ${goal.targetAmount.formatMoneyWithSymbol()}",
                destination = "goals",
                dedupeKey = "goal_${goal.id}_milestone_${(progress * 4).toInt()}",
                cooldownMs = Long.MAX_VALUE // once per milestone
            )
        }
    }
}

class LowBalanceRule @Inject constructor(
    private val walletRepository: WalletRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.lowBalanceWarning) return emptyList()

        val wallets = walletRepository.getAllWallets().first()
        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

        return wallets.filter { it.balance in 0.01..500.0 }.map { wallet ->
            SmartNotification(
                id = "low_bal_${wallet.id}_${System.currentTimeMillis() / 86400000}",
                type = NotificationType.LOW_BALANCE,
                priority = NotificationPriority.MEDIUM,
                title = "Low Balance — ${wallet.name}",
                body = "${wallet.balance.formatMoneyWithSymbol()} remaining",
                destination = "wallets",
                dedupeKey = "low_balance_${wallet.id}_$dateStr",
                cooldownMs = 43_200_000L // 12h
            )
        }
    }
}

class WorkReminderRule @Inject constructor(
    private val workLogRepository: com.nazrul.nextrack.core.domain.repository.WorkLogRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.reminders) return emptyList()

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 86_400_000L
        val logs = workLogRepository.getWorkLogsByDateRange(startOfDay, endOfDay).first()
        val pending = logs.filter { it.status.lowercase() == "in progress" || it.status.lowercase() == "pending" }
        if (pending.isEmpty()) return emptyList()

        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

        return listOf(SmartNotification(
            id = "work_${startOfDay}",
            type = NotificationType.WORK_REMINDER,
            priority = NotificationPriority.MEDIUM,
            title = "${pending.size} active project${if (pending.size > 1) "s" else ""} today",
            body = pending.take(3).joinToString(" • ") { it.title },
            destination = "work",
            dedupeKey = "work_reminder_daily_$dateStr",
            cooldownMs = 43_200_000L // 12h
        ))
    }
}

class UpcomingWorkReminderRule @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.reminders) return emptyList()

        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfTomorrow = tomorrow.timeInMillis
        val endOfTomorrow = startOfTomorrow + 86_400_000L

        val logs = workLogRepository.getWorkLogsByDateRange(startOfTomorrow, endOfTomorrow).first()
        val pendingUpcoming = logs.filter { it.status.lowercase() == "in progress" || it.status.lowercase() == "pending" }
        if (pendingUpcoming.isEmpty()) return emptyList()

        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(tomorrow.time)

        return if (pendingUpcoming.size == 1) {
            val project = pendingUpcoming.first()
            listOf(SmartNotification(
                id = "upcoming_work_${project.id}_${startOfTomorrow}",
                type = NotificationType.UPCOMING_WORK,
                priority = NotificationPriority.MEDIUM,
                title = "Upcoming Tomorrow: ${project.title}",
                body = "Scheduled tomorrow in category: ${project.category}.",
                destination = "project_details/${project.id}",
                dedupeKey = "upcoming_work_reminder_${project.id}_$dateStr",
                cooldownMs = 86_400_000L
            ))
        } else {
            listOf(SmartNotification(
                id = "upcoming_works_${startOfTomorrow}",
                type = NotificationType.UPCOMING_WORK,
                priority = NotificationPriority.MEDIUM,
                title = "${pendingUpcoming.size} upcoming projects tomorrow",
                body = pendingUpcoming.take(3).joinToString(" • ") { it.title },
                destination = "work",
                dedupeKey = "upcoming_work_reminder_summary_$dateStr",
                cooldownMs = 86_400_000L
            ))
        }
    }
}

class WorkflowStepReminderRule @Inject constructor(
    private val workLogRepository: WorkLogRepository,
    private val workflowRepository: WorkflowRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.reminders) return emptyList()

        val activeLogs = workLogRepository.getAllWorkLogs().first().filter {
            it.status.lowercase() == "in progress" || it.status.lowercase() == "pending"
        }
        if (activeLogs.isEmpty()) return emptyList()

        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        val notifications = mutableListOf<SmartNotification>()

        for (log in activeLogs) {
            val steps = workflowRepository.getStepsForWorkLog(log.id).first()
            val nextStep = steps.filter { !it.isCompleted && !it.isDeleted }.minByOrNull { it.order }
            if (nextStep != null) {
                notifications.add(
                    SmartNotification(
                        id = "workflow_step_${log.id}_${nextStep.id}",
                        type = NotificationType.WORKFLOW_REMINDER,
                        priority = NotificationPriority.MEDIUM,
                        title = "Next Step: ${nextStep.title}",
                        body = "Pending step for project '${log.title}'",
                        destination = "project_details/${log.id}",
                        dedupeKey = "workflow_step_reminder_${log.id}_${nextStep.id}_$dateStr",
                        cooldownMs = 86_400_000L
                    )
                )
            }
        }
        return notifications
    }
}
