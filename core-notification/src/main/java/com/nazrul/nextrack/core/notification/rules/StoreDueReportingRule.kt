package com.nazrul.nextrack.core.notification.rules

import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.PayableSubType
import com.nazrul.nextrack.core.domain.money.formatMoneyWithSymbol
import com.nazrul.nextrack.core.domain.repository.DueRepository
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import com.nazrul.nextrack.core.notification.model.NotificationPriority
import com.nazrul.nextrack.core.notification.model.NotificationType
import com.nazrul.nextrack.core.notification.model.SmartNotification
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject

class StoreDueReportingRule @Inject constructor(
    private val dueRepository: DueRepository,
    private val settingsRepository: SettingsRepository
) : NotificationRule {
    override suspend fun evaluate(): List<SmartNotification> {
        val settings = settingsRepository.getSettings().first()
        if (!settings.reminders) return emptyList()

        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
        val dayOfYear = now.get(Calendar.DAY_OF_YEAR)

        val isSunday = dayOfWeek == Calendar.SUNDAY
        val isFirstOfMonth = dayOfMonth == 1
        val isFirstOfYear = dayOfYear == 1

        if (!isSunday && !isFirstOfMonth && !isFirstOfYear) return emptyList()

        val allDues = dueRepository.getAllDues().first()
        val allStoreDues = allDues.filter {
            it.type == DueType.Payable && it.subType == PayableSubType.Store
        }

        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val dateStr = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        val notifications = mutableListOf<SmartNotification>()

        // 1. Outstanding total (shown whenever a report is sent)
        val totalOutstanding = allStoreDues
            .filter { !it.isCompleted }
            .sumOf { it.remainingAmount }

        // 2. Weekly check
        if (isSunday) {
            val startOfLastWeek = todayStart - 7 * 86_400_000L
            val endOfLastWeek = todayStart
            val lastWeekPurchases = allStoreDues.flatMap { it.items }
                .filter { it.addedAt in startOfLastWeek until endOfLastWeek }
                .sumOf { it.totalPrice }

            notifications.add(SmartNotification(
                id = "store_due_weekly_purchases_${todayStart / 86400000}",
                type = NotificationType.STORE_DUE_REPORT,
                priority = NotificationPriority.MEDIUM,
                title = "Weekly Store Purchases",
                body = "You bought ${lastWeekPurchases.formatMoneyWithSymbol()} worth of items from stores last week.",
                destination = "dues",
                dedupeKey = "weekly_store_purchases_$dateStr",
                cooldownMs = 86_400_000L
            ))

            notifications.add(SmartNotification(
                id = "store_due_weekly_outstanding_${todayStart / 86400000}",
                type = NotificationType.STORE_DUE_REPORT,
                priority = NotificationPriority.MEDIUM,
                title = "Total Store Dues Outstanding",
                body = "You need to pay ${totalOutstanding.formatMoneyWithSymbol()} in total to stores.",
                destination = "dues",
                dedupeKey = "weekly_store_outstanding_$dateStr",
                cooldownMs = 86_400_000L
            ))
        }

        // 3. Monthly check
        if (isFirstOfMonth) {
            val startOfLastMonth = Calendar.getInstance().apply {
                add(Calendar.MONTH, -1)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfLastMonth = todayStart
            val lastMonthPurchases = allStoreDues.flatMap { it.items }
                .filter { it.addedAt in startOfLastMonth until endOfLastMonth }
                .sumOf { it.totalPrice }

            notifications.add(SmartNotification(
                id = "store_due_monthly_purchases_${todayStart / 86400000}",
                type = NotificationType.STORE_DUE_REPORT,
                priority = NotificationPriority.MEDIUM,
                title = "Monthly Store Purchases",
                body = "You bought ${lastMonthPurchases.formatMoneyWithSymbol()} worth of items from stores last month.",
                destination = "dues",
                dedupeKey = "monthly_store_purchases_$dateStr",
                cooldownMs = 86_400_000L
            ))

            notifications.add(SmartNotification(
                id = "store_due_monthly_outstanding_${todayStart / 86400000}",
                type = NotificationType.STORE_DUE_REPORT,
                priority = NotificationPriority.MEDIUM,
                title = "Total Store Dues Outstanding",
                body = "You need to pay ${totalOutstanding.formatMoneyWithSymbol()} in total to stores.",
                destination = "dues",
                dedupeKey = "monthly_store_outstanding_$dateStr",
                cooldownMs = 86_400_000L
            ))
        }

        // 4. Yearly check
        if (isFirstOfYear) {
            val startOfLastYear = Calendar.getInstance().apply {
                add(Calendar.YEAR, -1)
                set(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfLastYear = todayStart
            val lastYearPurchases = allStoreDues.flatMap { it.items }
                .filter { it.addedAt in startOfLastYear until endOfLastYear }
                .sumOf { it.totalPrice }

            notifications.add(SmartNotification(
                id = "store_due_yearly_purchases_${todayStart / 86400000}",
                type = NotificationType.STORE_DUE_REPORT,
                priority = NotificationPriority.MEDIUM,
                title = "Yearly Store Purchases",
                body = "You bought ${lastYearPurchases.formatMoneyWithSymbol()} worth of items from stores last year.",
                destination = "dues",
                dedupeKey = "yearly_store_purchases_$dateStr",
                cooldownMs = 86_400_000L
            ))

            notifications.add(SmartNotification(
                id = "store_due_yearly_outstanding_${todayStart / 86400000}",
                type = NotificationType.STORE_DUE_REPORT,
                priority = NotificationPriority.MEDIUM,
                title = "Total Store Dues Outstanding",
                body = "You need to pay ${totalOutstanding.formatMoneyWithSymbol()} in total to stores.",
                destination = "dues",
                dedupeKey = "yearly_store_outstanding_$dateStr",
                cooldownMs = 86_400_000L
            ))
        }

        return notifications
    }
}
