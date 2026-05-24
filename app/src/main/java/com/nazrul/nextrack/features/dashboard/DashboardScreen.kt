package com.nazrul.nextrack.features.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.CashFlowSection
import com.nazrul.nextrack.features.dashboard.components.DashboardSkeleton
import com.nazrul.nextrack.features.dashboard.components.DashboardStatusChip
import com.nazrul.nextrack.features.dashboard.components.DueWarningChip
import com.nazrul.nextrack.features.dashboard.components.GoalTrackingSection
import com.nazrul.nextrack.features.dashboard.components.HeroBalanceCard
import com.nazrul.nextrack.features.dashboard.components.HeroBalanceUiState
import com.nazrul.nextrack.features.dashboard.components.MiniSpendingChart
import com.nazrul.nextrack.features.dashboard.components.QuickActionsSection
import com.nazrul.nextrack.features.dashboard.components.RecentTimelineList
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.components.WeeklyWorkCalendar
import com.nazrul.nextrack.features.dashboard.components.rememberDashboardStatusIcon
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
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
    onNavigateToWallets: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onProfileClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    // Capture stable instances of navigation references
    val currentOnNavigateToAddTransaction by rememberUpdatedState(onNavigateToAddTransaction)
    val currentOnNavigateToAddWork by rememberUpdatedState(onNavigateToAddWork)
    val currentOnNavigateToAddDue by rememberUpdatedState(onNavigateToAddDue)
    val currentOnNavigateToTransfer by rememberUpdatedState(onNavigateToTransfer)
    val currentOnNavigateToAddWallet by rememberUpdatedState(onNavigateToAddWallet)
    val currentOnNavigateToGoals by rememberUpdatedState(onNavigateToGoals)
    val currentOnNavigateToDueDetails by rememberUpdatedState(onNavigateToDueDetails)
    val currentOnNavigateToWorkDetails by rememberUpdatedState(onNavigateToWorkDetails)
    val currentOnNavigateToTimeline by rememberUpdatedState(onNavigateToTimeline)
    val currentOnNavigateToWallets by rememberUpdatedState(onNavigateToWallets)
    val currentOnNavigateToDues by rememberUpdatedState(onNavigateToDues)
    val currentOnNavigateToWork by rememberUpdatedState(onNavigateToWork)
    val currentOnNavigateToGoalDetails by rememberUpdatedState(onNavigateToGoalDetails)

    var isBalanceVisible by rememberSaveable { mutableStateOf(true) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var isCashFlowExpanded by rememberSaveable { mutableStateOf(false) }
    var syncStatusLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var hasSyncedOnce by rememberSaveable { mutableStateOf(false) }
    var showContent by rememberSaveable { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    // Derive computations inside a singular structural block to drop main-thread footprint
    val metrics by remember(uiState.monthlyIncome, uiState.monthlyExpense) {
        derivedStateOf {
            val net = uiState.monthlyIncome - uiState.monthlyExpense
            val savings = if (uiState.monthlyIncome > 0) {
                (net / uiState.monthlyIncome).coerceIn(0.0, 1.0).toFloat()
            } else 0f
            DashboardMetrics(netMonthly = net, savingsRate = savings)
        }
    }

    val syncStatusIcon = rememberDashboardStatusIcon(isRefreshing)

    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading && !showContent) {
            delay(CONTENT_ANIMATION_DELAY_MS)
            showContent = true
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            hasSyncedOnce = true
            syncStatusLabel = "Syncing…"
        } else if (hasSyncedOnce) {
            syncStatusLabel = "Saved locally"
            delay(SYNC_LABEL_TIMEOUT_MS)
            syncStatusLabel = null
        }
    }

    // Memoized Action Router Lambda
    val onActionClick = remember {
        { action: String ->
            when (action) {
                "income" -> currentOnNavigateToAddTransaction("Income")
                "expense" -> currentOnNavigateToAddTransaction("Expense")
                "work" -> currentOnNavigateToAddWork(System.currentTimeMillis())
                "due" -> currentOnNavigateToAddDue()
                "transfer" -> currentOnNavigateToTransfer()
                "wallet" -> currentOnNavigateToAddWallet()
                "goal" -> currentOnNavigateToGoals()
            }
        }
    }

    // Memoized Component Interactivity Callbacks
    val onToggleBalanceVisibility = remember { { isBalanceVisible = !isBalanceVisible } }
    val onToggleCashFlowExpansion = remember { { isCashFlowExpanded = !isCashFlowExpanded } }
    val onRefreshRequested = remember { { viewModel.refresh() } }
    val onTimelineHeaderAction = remember { { currentOnNavigateToTimeline() } }
    val onGoalsViewAllAction = remember { { currentOnNavigateToGoals() } }
    val onDueWarningClick = remember { { currentOnNavigateToDues() } }
    val onHeroBalanceClick = remember { { currentOnNavigateToWallets() } }
    val onWorkViewAllAction = remember { { currentOnNavigateToWork() } }

    val onWorkClick = remember {
        { log: com.nazrul.nextrack.core.domain.model.WorkLog ->
            currentOnNavigateToWorkDetails(log.id)
        }
    }

    val onGoalClick = remember {
        { goal: com.nazrul.nextrack.core.domain.model.Goal ->
            currentOnNavigateToGoalDetails(goal.id)
        }
    }

    val onTimelineEntryClick = remember {
        { entry: TimelineEntry ->
            when (entry.type) {
                "TRANSACTION" -> {
                    // Look up from current state at click time, not at composition time
                    viewModel.uiState.value.recentTransactions
                        .find { it.id == entry.linkedId }
                        ?.let { selectedTransaction = it }
                }
                "DUE" -> entry.linkedId?.let { currentOnNavigateToDueDetails(it) }
                "WORK" -> entry.linkedId?.let { currentOnNavigateToWorkDetails(it) } ?: currentOnNavigateToTimeline()
                else -> currentOnNavigateToTimeline()
            }
            Unit
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            DashboardSkeleton()
        }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefreshRequested,
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = spacing.none,
                    bottom = BOTTOM_CONTENT_PADDING_DP.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.none)
            ) {
                item(key = "top_spacer") {
                    Spacer(Modifier.height(spacing.lg))
                }

                item(key = "sync_status") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenPadding)
                    ) {
                        val currentLabel = syncStatusLabel
                        if (currentLabel != null) {
                            DashboardStatusChip(
                                label = currentLabel,
                                icon = syncStatusIcon.first,
                                tint = syncStatusIcon.second,
                                modifier = Modifier.align(Alignment.CenterEnd),
                                trailing = if (isRefreshing) null else "Auto-hide"
                            )
                        }
                    }
                }

                item(key = "spacer_after_sync") {
                    Spacer(Modifier.height(spacing.lg))
                }

                item(key = "hero_balance") {
                    StaggeredEntrance(visible = showContent, index = 0) {
                        HeroBalanceCard(
                            state = HeroBalanceUiState(
                                totalBalance = uiState.totalBalance,
                                netMonthly = metrics.netMonthly,
                                savingsRate = metrics.savingsRate,
                                monthlyIncome = uiState.monthlyIncome,
                                monthlyExpense = uiState.monthlyExpense,
                                isVisible = isBalanceVisible
                            ),
                            onToggleVisibility = onToggleBalanceVisibility,
                            onClick = onHeroBalanceClick
                        )
                    }
                }

                item(key = "spacer_after_hero") {
                    Spacer(Modifier.height(spacing.lg))
                }

                item(key = "due_warning") {
                    val payables = uiState.pendingPayables
                    if (payables > 0) {
                        StaggeredEntrance(visible = showContent, index = 1) {
                            DueWarningChip(
                                totalDue = payables,
                                onClick = onDueWarningClick
                            )
                        }
                    }
                }

                item(key = "spacer_after_due") {
                    Spacer(Modifier.height(spacing.sectionGap))
                }

                item(key = "quick_actions") {
                    StaggeredEntrance(visible = showContent, index = 2) {
                        QuickActionsSection(onActionClick = onActionClick)
                    }
                }

                item(key = "spacer_after_actions") {
                    Spacer(Modifier.height(spacing.sectionGap))
                }

                item(key = "weekly_work") {
                    StaggeredEntrance(visible = showContent, index = 3) {
                        WeeklyWorkCalendar(
                            workLogs = uiState.weeklyWorkLogs,
                            onWorkClick = onWorkClick,
                            onViewAll = onWorkViewAllAction
                        )
                    }
                }

                item(key = "spacer_after_work") {
                    Spacer(Modifier.height(spacing.sectionGap))
                }

                item(key = "spending_chart") {
                    StaggeredEntrance(visible = showContent, index = 4) {
                        MiniSpendingChart(transactions = uiState.recentTransactions)
                    }
                }

                item(key = "spacer_after_chart") {
                    Spacer(Modifier.height(spacing.sectionGap))
                }

                item(key = "recent_activity") {
                    val timelineEntries = uiState.recentTimeline
                    if (timelineEntries.isNotEmpty()) {
                        StaggeredEntrance(visible = showContent, index = 5) {
                            Column {
                                SectionHeader(
                                    title = "Recent Activity",
                                    modifier = Modifier.padding(horizontal = spacing.xs),
                                    action = "See All",
                                    onAction = onTimelineHeaderAction
                                )
                                Spacer(Modifier.height(spacing.md))
                                RecentTimelineList(
                                    entries = timelineEntries,
                                    onEntryClick = onTimelineEntryClick,
                                    modifier = Modifier.padding(horizontal = spacing.screenPadding)
                                )
                            }
                        }
                    }
                }

                item(key = "spacer_after_activity") {
                    Spacer(Modifier.height(spacing.sectionGap))
                }

                item(key = "goals") {
                    val activeGoals = uiState.activeGoals
                    if (activeGoals.isNotEmpty()) {
                        StaggeredEntrance(visible = showContent, index = 6) {
                            Column {
                                GoalTrackingSection(
                                    goals = activeGoals,
                                    onViewAll = onGoalsViewAllAction,
                                    onGoalClick = onGoalClick
                                )
                                Spacer(Modifier.height(spacing.sectionGap))
                            }
                        }
                    }
                }

                item(key = "cash_flow") {
                    StaggeredEntrance(visible = showContent, index = 7) {
                        CashFlowSection(
                            income = uiState.monthlyIncome,
                            expense = uiState.monthlyExpense,
                            isExpanded = isCashFlowExpanded,
                            onToggle = onToggleCashFlowExpansion
                        )
                    }
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction,
            onDismiss = { selectedTransaction = null }
        )
    }
}

private data class DashboardMetrics(
    val netMonthly: Double,
    val savingsRate: Float
)

private const val CONTENT_ANIMATION_DELAY_MS = 50L
private const val SYNC_LABEL_TIMEOUT_MS = 3000L
private const val BOTTOM_CONTENT_PADDING_DP = 120