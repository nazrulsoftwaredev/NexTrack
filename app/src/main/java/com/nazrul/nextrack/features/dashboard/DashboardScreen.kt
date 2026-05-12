package com.nazrul.nextrack.features.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.EmptyState
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToWork: () -> Unit = {},
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onNavigateToGoalDetails: (Long) -> Unit = {},
    onNavigateToAddTransaction: (String) -> Unit = {},
    onNavigateToTransfer: () -> Unit = {},
    onNavigateToAddDue: () -> Unit = {},
    onNavigateToAddWallet: () -> Unit = {},
    onProfileClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var isBalanceVisible by remember { mutableStateOf(true) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var isCashFlowExpanded by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    // derivedStateOf — only recompute when uiState changes
    val netMonthly by remember { derivedStateOf { uiState.monthlyIncome - uiState.monthlyExpense } }
    val savingsRate by remember { derivedStateOf {
        if (uiState.monthlyIncome > 0) (netMonthly / uiState.monthlyIncome).coerceIn(0.0, 1.0).toFloat() else 0f
    } }
    val totalDue by remember { derivedStateOf { uiState.pendingPayables + uiState.pendingReceivables } }
    val recentTransactions by remember { derivedStateOf { uiState.recentTransactions.take(5) } }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.primary, strokeWidth = 3.dp)
        }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize().background(colors.background)
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = spacing.none,
                    bottom = 220.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.none)
            ) {
                item { Spacer(Modifier.height(spacing.lg)) }

                item {
                    HeroBalanceCard(
                        totalBalance = uiState.totalBalance,
                        netMonthly = netMonthly,
                        savingsRate = savingsRate,
                        isVisible = isBalanceVisible,
                        onToggleVisibility = { isBalanceVisible = !isBalanceVisible })
                }

                item {
                    Spacer(Modifier.height(spacing.sectionGap))
                }

                item {
                    // Alert chip (only when meaningful)
                    if (totalDue > 0) {
                        DueWarningChip(totalDue = totalDue, onClick = onNavigateToAddDue)
                    }
                }


                item { Spacer(Modifier.height(spacing.sectionGap)) }

                item {
                    // Quick actions (primary navigation)
                    QuickActionsSection(
                        onActionClick = { action ->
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
                    )
                }

                item { Spacer(Modifier.height(spacing.sectionGap)) }

                item {
                    WeeklyWorkCalendar(
                        workLogs = uiState.weeklyWorkLogs,
                        onWorkClick = { onNavigateToAddWork(it.date) },
                        onViewAll = onNavigateToWork
                    )
                }

                item { Spacer(Modifier.height(spacing.sectionGap)) }

                if (uiState.activeGoals.isNotEmpty()) {
                    item {
                        GoalTrackingSection(
                            goals = uiState.activeGoals,
                            onViewAll = onNavigateToGoals,
                            onGoalClick = { onNavigateToGoalDetails(it.id) }
                        )
                    }
                }
                item {
                    // Cash flow (primary insight)
                    CashFlowSection(
                        income = uiState.monthlyIncome,
                        expense = uiState.monthlyExpense,
                        isExpanded = isCashFlowExpanded,
                        onToggle = { isCashFlowExpanded = !isCashFlowExpanded }
                    )
                }


                if (recentTransactions.isNotEmpty()) {
                    item { Spacer(Modifier.height(spacing.sectionGap)) }
                    item {
                        SectionHeader(
                            title = "Recent Activity",
                            modifier = Modifier.padding(horizontal = spacing.xs),
                            action = "See All",
                            onAction = { /* TODO: wire when activity screen exists */ }
                        )
                    }
                    item { Spacer(Modifier.height(spacing.lg)) }
                    item {
                        AppCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenPadding),
                            containerColor = colors.surface.copy(alpha = 0.55f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                uiState.recentTransactions.forEach { transaction ->
                                    TransactionItem(
                                        transaction = transaction,
                                        onClick = { selectedTransaction = transaction }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item { Spacer(Modifier.height(spacing.sectionGap)) }
                    item {
                        EmptyState(
                            title = "No transactions yet",
                            subtitle = "Add your first income or expense to get started",
                            action = "Add Transaction",
                            onAction = { onNavigateToAddTransaction("Expense") }
                        )
                    }
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction,
            onDismiss = { selectedTransaction = null })
    }
}

