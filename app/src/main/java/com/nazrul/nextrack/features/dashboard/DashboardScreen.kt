package com.nazrul.nextrack.features.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.*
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
    @Suppress("UNUSED_PARAMETER")
    onProfileClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    var isBalanceVisible by rememberSaveable { mutableStateOf(true) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var isCashFlowExpanded by rememberSaveable { mutableStateOf(false) }
    var syncStatusLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var hasSyncedOnce by rememberSaveable { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    val netMonthly by remember(uiState.monthlyIncome, uiState.monthlyExpense) {
        derivedStateOf { uiState.monthlyIncome - uiState.monthlyExpense }
    }
    val savingsRate by remember(uiState.monthlyIncome, netMonthly) {
        derivedStateOf {
            if (uiState.monthlyIncome > 0) (netMonthly / uiState.monthlyIncome).coerceIn(0.0, 1.0).toFloat() else 0f
        }
    }
    val totalDue by remember(uiState.pendingPayables) {
        derivedStateOf { uiState.pendingPayables }
    }
    val syncStatusIcon = rememberDashboardStatusIcon(isRefreshing)

    // Staggered entrance animation state — persists across navigation
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!showContent && !uiState.isLoading) {
            delay(50)
            showContent = true
        }
    }
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading && !showContent) {
            delay(50)
            showContent = true
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            hasSyncedOnce = true
            syncStatusLabel = "Syncing…"
        } else if (hasSyncedOnce) {
            syncStatusLabel = "Saved locally"
            delay(3000)
            syncStatusLabel = null
        }
    }

    // Stable callback to prevent child recompositions
    val onActionClick = remember<(String) -> Unit> {
        { action ->
            when (action) {
                "income" -> onNavigateToAddTransaction("Income")
                "expense" -> onNavigateToAddTransaction("Expense")
                "work" -> onNavigateToAddWork(System.currentTimeMillis())
                "due" -> onNavigateToAddDue()
                "transfer" -> onNavigateToTransfer()
                "wallet" -> onNavigateToAddWallet()
                "goal" -> onNavigateToGoals()
            }
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = colors.primary, strokeWidth = 3.dp)
        }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            // Layered radial glow background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1E3A8A).copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            radius = 600f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .align(Alignment.TopEnd)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF7C3AED).copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            radius = 400f
                        )
                    )
            )

            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = spacing.none,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.none)
            ) {
                item(key = "top_spacer") { Spacer(Modifier.height(spacing.lg)) }

                item(key = "sync_status") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenPadding)
                    ) {
                        if (syncStatusLabel != null) {
                            DashboardStatusChip(
                                label = syncStatusLabel.orEmpty(),
                                icon = syncStatusIcon.first,
                                tint = syncStatusIcon.second,
                                modifier = Modifier.align(Alignment.CenterEnd),
                                trailing = if (isRefreshing) null else "Auto-hide"
                            )
                        }
                    }
                }

                item(key = "spacer_after_sync") { Spacer(Modifier.height(spacing.md)) }

                // Hero balance — entrance animation
                item(key = "hero_balance") {
                    StaggeredEntrance(visible = showContent, index = 0) {
                        HeroBalanceCard(
                            totalBalance = uiState.totalBalance,
                            netMonthly = netMonthly,
                            savingsRate = savingsRate,
                            isVisible = isBalanceVisible,
                            onToggleVisibility = { isBalanceVisible = !isBalanceVisible },
                            onClick = onNavigateToWallets,
                            monthlyIncome = uiState.monthlyIncome,
                            monthlyExpense = uiState.monthlyExpense
                        )
                    }
                }

                item(key = "spacer_after_hero") { Spacer(Modifier.height(spacing.lg)) }

                item(key = "due_warning") {
                    if (totalDue > 0) {
                        StaggeredEntrance(visible = showContent, index = 1) {
                            DueWarningChip(totalDue = totalDue, onClick = onNavigateToDues)
                        }
                    }
                }

                item(key = "spacer_after_due") { Spacer(Modifier.height(spacing.sectionGap)) }

                // Quick actions — entrance animation
                item(key = "quick_actions") {
                    StaggeredEntrance(visible = showContent, index = 2) {
                        QuickActionsSection(
                            onActionClick = onActionClick
                        )
                    }
                }

                item(key = "spacer_after_actions") { Spacer(Modifier.height(spacing.sectionGap)) }

                // Mini spending chart
                item(key = "spending_chart") {
                    StaggeredEntrance(visible = showContent, index = 3) {
                        MiniSpendingChart(
                            transactions = uiState.recentTransactions
                        )
                    }
                }

                item(key = "spacer_after_chart") { Spacer(Modifier.height(spacing.sectionGap)) }

                // Recent activity — entrance animation
                if (uiState.recentTimeline.isNotEmpty()) {
                    item(key = "recent_activity") {
                        StaggeredEntrance(visible = showContent, index = 4) {
                            Column {
                                SectionHeader(
                                    title = "Recent Activity",
                                    modifier = Modifier.padding(horizontal = spacing.xs),
                                    action = "See All",
                                    onAction = onNavigateToTimeline
                                )
                                Spacer(Modifier.height(spacing.md))
                                RecentTimelineList(
                                    entries = uiState.recentTimeline,
                                    onEntryClick = { entry ->
                                        when (entry.type) {
                                            "TRANSACTION" -> {
                                                uiState.recentTransactions.find { it.id == entry.linkedId }?.let {
                                                    selectedTransaction = it
                                                }
                                            }
                                            "DUE" -> entry.linkedId?.let { onNavigateToDueDetails(it) }
                                            "WORK" -> entry.linkedId?.let { onNavigateToWorkDetails(it) } ?: onNavigateToTimeline()
                                            else -> onNavigateToTimeline()
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = spacing.screenPadding)
                                )
                            }
                        }
                    }
                }

                item(key = "spacer_after_activity") { Spacer(Modifier.height(spacing.sectionGap)) }

                item(key = "weekly_work") {
                    StaggeredEntrance(visible = showContent, index = 5) {
                        WeeklyWorkCalendar(
                            workLogs = uiState.weeklyWorkLogs,
                            onWorkClick = { onNavigateToWorkDetails(it.id) },
                            onViewAll = onNavigateToWork
                        )
                    }
                }

                item(key = "spacer_after_work") { Spacer(Modifier.height(spacing.sectionGap)) }

                if (uiState.activeGoals.isNotEmpty()) {
                    item(key = "goals") {
                        StaggeredEntrance(visible = showContent, index = 6) {
                            GoalTrackingSection(
                                goals = uiState.activeGoals,
                                onViewAll = onNavigateToGoals,
                                onGoalClick = { onNavigateToGoalDetails(it.id) }
                            )
                        }
                    }
                    item(key = "spacer_after_goals") { Spacer(Modifier.height(spacing.sectionGap)) }
                }

                item(key = "cash_flow") {
                    StaggeredEntrance(visible = showContent, index = 7) {
                        CashFlowSection(
                            income = uiState.monthlyIncome,
                            expense = uiState.monthlyExpense,
                            isExpanded = isCashFlowExpanded,
                            onToggle = { isCashFlowExpanded = !isCashFlowExpanded }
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
