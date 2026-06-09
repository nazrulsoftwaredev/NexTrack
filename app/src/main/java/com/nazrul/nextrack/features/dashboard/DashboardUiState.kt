package com.nazrul.nextrack.features.dashboard

import androidx.compose.runtime.Immutable
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog

@Immutable
data class DashboardUiState(
    val totalBalance: Double = 0.0,
    val pendingReceivables: Double = 0.0,
    val pendingPayables: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val todayWorkCount: Int = 0,
    val recentTransactions: List<Transaction> = emptyList(),
    val recentTimeline: List<TimelineEntry> = emptyList(),
    val upcomingWork: List<WorkLog> = emptyList(),
    val weeklyWorkLogs: List<WorkLog> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val activeGoals: List<Goal> = emptyList(),
    val items: List<Item> = emptyList(),
    val networkEntities: List<NetworkEntity> = emptyList(),
    val isLoading: Boolean = true,
    val netMonthly: Double = 0.0,
    val savingsRate: Float = 0f,
) {
    fun isEmpty(): Boolean = wallets.isEmpty() &&
            recentTransactions.isEmpty() &&
            recentTimeline.isEmpty() &&
            activeGoals.isEmpty() &&
            monthlyIncome == 0.0 &&
            monthlyExpense == 0.0 &&
            pendingReceivables == 0.0 &&
            pendingPayables == 0.0
}
