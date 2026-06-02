package com.nazrul.nextrack.features.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.features.common.AddExpenseModal
import com.nazrul.nextrack.features.common.AddIncomeModal
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.DashboardSkeleton
import com.nazrul.nextrack.features.dashboard.components.DueWarningChip
import com.nazrul.nextrack.features.dashboard.components.GoalTrackingSection
import com.nazrul.nextrack.features.dashboard.components.HeroBalanceCard
import com.nazrul.nextrack.features.dashboard.components.HeroBalanceUiState
import com.nazrul.nextrack.features.dashboard.components.InsightCardsSection
import com.nazrul.nextrack.features.dashboard.components.MiniSpendingChart
import com.nazrul.nextrack.features.dashboard.components.QuickActionsSection
import com.nazrul.nextrack.features.dashboard.components.RecentTimelineList
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.components.WeeklyWorkCalendar

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToWork: () -> Unit = {},
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToWorkDetails: (Long) -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onNavigateToGoalDetails: (Long) -> Unit = {},
    onNavigateToAddTransaction: (String) -> Unit = {},
    onNavigateToTransfer: () -> Unit = {},
    onNavigateToAddDue: () -> Unit = {},
    onNavigateToDueDetails: (Long) -> Unit = {},
    onNavigateToAddWallet: () -> Unit = {},
    onNavigateToTimeline: () -> Unit = {},
    onNavigateToDues: () -> Unit = {},
    onNavigateToWallets: () -> Unit = {}
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    DashboardContent(
        uiState = uiState,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        onAddTransaction = viewModel::addTransaction,
        onNavigateToWork = onNavigateToWork,
        onNavigateToAddWork = onNavigateToAddWork,
        onNavigateToWorkDetails = onNavigateToWorkDetails,
        onNavigateToGoals = onNavigateToGoals,
        onNavigateToGoalDetails = onNavigateToGoalDetails,
        onNavigateToAddTransaction = onNavigateToAddTransaction,
        onNavigateToTransfer = onNavigateToTransfer,
        onNavigateToAddDue = onNavigateToAddDue,
        onNavigateToDueDetails = onNavigateToDueDetails,
        onNavigateToAddWallet = onNavigateToAddWallet,
        onNavigateToTimeline = onNavigateToTimeline,
        onNavigateToDues = onNavigateToDues,
        onNavigateToWallets = onNavigateToWallets
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onAddTransaction: (Long, Double, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onNavigateToWork: () -> Unit = {},
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToWorkDetails: (Long) -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onNavigateToGoalDetails: (Long) -> Unit = {},
    onNavigateToAddTransaction: (String) -> Unit = {},
    onNavigateToTransfer: () -> Unit = {},
    onNavigateToAddDue: () -> Unit = {},
    onNavigateToDueDetails: (Long) -> Unit = {},
    onNavigateToAddWallet: () -> Unit = {},
    onNavigateToTimeline: () -> Unit = {},
    onNavigateToDues: () -> Unit = {},
    onNavigateToWallets: () -> Unit = {}
) {
    val listState = rememberLazyListState()

    var isBalanceVisible by rememberSaveable {
        mutableStateOf(true)
    }

    var selectedTransaction by remember {
        mutableStateOf<Transaction?>(null)
    }

    var showAddIncome by remember { mutableStateOf(false) }
    var showAddExpense by remember { mutableStateOf(false) }

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    val heroState = remember(
        uiState.totalBalance,
        uiState.netMonthly,
        uiState.savingsRate,
        uiState.monthlyIncome,
        uiState.monthlyExpense,
        isBalanceVisible
    ) {
        HeroBalanceUiState(
            totalBalance = uiState.totalBalance,
            netMonthly = uiState.netMonthly,
            savingsRate = uiState.savingsRate,
            monthlyIncome = uiState.monthlyIncome,
            monthlyExpense = uiState.monthlyExpense,
            isVisible = isBalanceVisible
        )
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            DashboardSkeleton()
        }

        return
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {

        LazyColumn(
            state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(
                bottom = BOTTOM_PADDING.dp
            ), verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
        ) {

            heroBalanceSection(
                state = heroState, onToggleVisibility = {
                    isBalanceVisible = !isBalanceVisible
                }, onClick = onNavigateToWallets
            )

            dueWarningSection(
                pendingPayables = uiState.pendingPayables, onClick = onNavigateToDues
            )

            quickActionsSection(
                onIncome = {
                    showAddIncome = true
                },
                onExpense = {
                    showAddExpense = true
                },
                onWork = {
                    onNavigateToAddWork(System.currentTimeMillis())
                },
                onDue = onNavigateToAddDue,
                onTransfer = onNavigateToTransfer,
                onWallet = onNavigateToAddWallet,
                onGoal = onNavigateToGoals
            )

            insightsSection(uiState)

            workSection(
                workLogs = uiState.weeklyWorkLogs, onWorkClick = {
                    onNavigateToWorkDetails(it.id)
                }, onViewAll = onNavigateToWork
            )

            spendingChartSection(
                transactions = uiState.recentTransactions
            )

            timelineSection(
                entries = uiState.recentTimeline,
                onViewAll = onNavigateToTimeline,
                onEntryClick = { entry ->

                    when (entry.type) {

                        "TRANSACTION" -> {
                            selectedTransaction = uiState.recentTransactions.find {
                                it.id == entry.linkedId
                            }
                        }

                        "DUE" -> {
                            entry.linkedId?.let(onNavigateToDueDetails)
                        }

                        "WORK" -> {
                            entry.linkedId?.let(onNavigateToWorkDetails)
                        }

                        else -> onNavigateToTimeline()
                    }
                })

            goalsSection(
                goals = uiState.activeGoals, onGoalClick = {
                    onNavigateToGoalDetails(it.id)
                }, onViewAll = onNavigateToGoals
            )
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction, onDismiss = {
                selectedTransaction = null
            })
    }

    if (showAddIncome) {
        AddIncomeModal(
            wallets = uiState.wallets,
            items = uiState.items,
            onDismiss = { showAddIncome = false },
            onConfirm = { walletId, amount, category, note ->
                onAddTransaction(walletId, amount, "Income", category, note)
                showAddIncome = false
            }
        )
    }

    if (showAddExpense) {
        AddExpenseModal(
            wallets = uiState.wallets,
            items = uiState.items,
            onDismiss = { showAddExpense = false },
            onConfirm = { walletId, amount, category, note ->
                onAddTransaction(walletId, amount, "Expense", category, note)
                showAddExpense = false
            }
        )
    }
}


private fun LazyListScope.heroBalanceSection(
    state: HeroBalanceUiState, onToggleVisibility: () -> Unit, onClick: () -> Unit
) {

    item(key = "hero_balance") {

        HeroBalanceCard(
            state = state, onToggleVisibility = onToggleVisibility, onClick = onClick
        )
    }
}

private fun LazyListScope.dueWarningSection(
    pendingPayables: Double, onClick: () -> Unit
) {

    if (pendingPayables <= 0) return

    item(key = "due_warning") {

        DueWarningChip(
            totalDue = pendingPayables, onClick = onClick
        )
    }
}

private fun LazyListScope.quickActionsSection(
    onIncome: () -> Unit,
    onExpense: () -> Unit,
    onWork: () -> Unit,
    onDue: () -> Unit,
    onTransfer: () -> Unit,
    onWallet: () -> Unit,
    onGoal: () -> Unit
) {

    item(key = "quick_actions") {

        QuickActionsSection(
            onActionClick = { action ->

                when (action) {
                    "income" -> onIncome()
                    "expense" -> onExpense()
                    "work" -> onWork()
                    "due" -> onDue()
                    "transfer" -> onTransfer()
                    "wallet" -> onWallet()
                    "goal" -> onGoal()
                }
            })
    }
}

private fun LazyListScope.insightsSection(
    uiState: DashboardUiState
) {

    item(key = "insights") {

        InsightCardsSection(
            pendingReceivables = uiState.pendingReceivables,
            pendingPayables = uiState.pendingPayables
        )
    }
}

private fun LazyListScope.workSection(
    workLogs: List<WorkLog>, onWorkClick: (WorkLog) -> Unit, onViewAll: () -> Unit
) {

    item(key = "weekly_work") {

        WeeklyWorkCalendar(
            workLogs = workLogs, onWorkClick = onWorkClick, onViewAll = onViewAll
        )
    }
}

private fun LazyListScope.spendingChartSection(
    transactions: List<Transaction>
) {

    item(key = "spending_chart") {

        MiniSpendingChart(
            transactions = transactions
        )
    }
}

private fun LazyListScope.timelineSection(
    entries: List<TimelineEntry>, onViewAll: () -> Unit, onEntryClick: (TimelineEntry) -> Unit
) {

    if (entries.isEmpty()) return

    item(key = "timeline") {

        Column(
            modifier = Modifier.padding(
                horizontal = NexTheme.spacing.screenPadding
            )
        ) {

            SectionHeader(
                title = "Recent Activity",
                action = "See All",
                onAction = onViewAll,
                modifier = Modifier.padding(
                    horizontal = NexTheme.spacing.xs
                )
            )

            Spacer(
                modifier = Modifier.height(
                    NexTheme.spacing.md
                )
            )

            RecentTimelineList(
                entries = entries, onEntryClick = onEntryClick,
            )
        }
    }
}

private fun LazyListScope.goalsSection(
    goals: List<Goal>, onGoalClick: (Goal) -> Unit, onViewAll: () -> Unit
) {

    if (goals.isEmpty()) return

    item(key = "goals") {

        GoalTrackingSection(
            goals = goals, onGoalClick = onGoalClick, onViewAll = onViewAll
        )
    }
}

@Immutable
private data class DashboardMetrics(
    val netMonthly: Double, val savingsRate: Float
)

private const val BOTTOM_PADDING = 120

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    NexTrackTheme {
        DashboardContent(
            uiState = DashboardUiState(
                totalBalance = 125000.0,
                netMonthly = 45000.0,
                savingsRate = 0.35f,
                monthlyIncome = 150000.0,
                monthlyExpense = 105000.0,
                isLoading = false,
            ), isRefreshing = false, onRefresh = {})
    }
}