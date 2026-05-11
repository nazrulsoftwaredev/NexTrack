package com.nazrul.nextrack.features.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.SmartHeader
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.*
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlin.math.min

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToWallets: () -> Unit = {},
    onNavigateToWork: () -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onNavigateToGoalDetails: (Long) -> Unit = {},
    onNavigateToAddTransaction: (String) -> Unit = {},
    onNavigateToAddDue: () -> Unit = {},
    onNavigateToAddWallet: () -> Unit = {},
    onProfileClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    var isBalanceVisible by remember { mutableStateOf(true) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    val lazyListState = rememberLazyListState()
    
    val scrollOffset by remember {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex == 0) {
                lazyListState.firstVisibleItemScrollOffset.toFloat()
            } else 500f
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Primary500)
        }
    } else {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 0.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                // Header shrink effect
                val headerScale = (1f - (scrollOffset / 1000f)).coerceAtLeast(0.92f)
                val headerAlpha = (1f - (scrollOffset / 800f)).coerceAtLeast(0.7f)

                Box(modifier = Modifier
                    .graphicsLayer {
                        scaleX = headerScale
                        scaleY = headerScale
                        alpha = headerAlpha
                    }
                ) {
                    SmartHeader(
                        userName = "Naz",
                        onProfileClick = onProfileClick,
                        insight = if (uiState.pendingPayables > 0) "2 dues" else null
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) } // Reduced from 28dp

            item {
                // Parallax effect for Hero card
                Box(modifier = Modifier
                    .graphicsLayer {
                        translationY = scrollOffset * 0.15f
                    }
                ) {
                    val netSavings = uiState.monthlyIncome - uiState.monthlyExpense
                    val savingsRate = if (uiState.monthlyIncome > 0) (netSavings / uiState.monthlyIncome).coerceIn(0.0, 1.0).toFloat() else 0f
                    HeroBalanceCard(
                        totalBalance = uiState.totalBalance,
                        netMonthly = netSavings,
                        savingsRate = savingsRate,
                        isVisible = isBalanceVisible,
                        onToggleVisibility = { isBalanceVisible = !isBalanceVisible }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) } // Removed Insights row

            item {
                QuickActionsSection(onActionClick = { action ->
                    when (action) {
                        "income" -> onNavigateToAddTransaction("Income")
                        "expense" -> onNavigateToAddTransaction("Expense")
                        "due" -> onNavigateToAddDue()
                        "transfer" -> onNavigateToAddTransaction("Transfer")
                        "wallet" -> onNavigateToAddWallet()
                        "goal" -> onNavigateToGoals()
                    }
                })
            }

            item { Spacer(Modifier.height(20.dp)) } // Reduced from 24dp

            item {
                DashboardFinanceSnapshot(
                    income = uiState.monthlyIncome,
                    expense = uiState.monthlyExpense,
                    pendingReceivables = uiState.pendingReceivables,
                    pendingPayables = uiState.pendingPayables
                )
            }

            item { Spacer(Modifier.height(24.dp)) } // Reduced from 32dp

            if (uiState.activeGoals.isNotEmpty()) {
                item {
                    GoalTrackingSection(
                        goals = uiState.activeGoals,
                        onViewAll = onNavigateToGoals,
                        onGoalClick = { onNavigateToGoalDetails(it.id) }
                    )
                }
            }

            if (uiState.recentTransactions.isNotEmpty()) {
                item { Spacer(Modifier.height(24.dp)) } // Reduced from 32dp
                item { 
                    SectionHeader(
                        title = "Recent Activity",
                        modifier = Modifier.padding(horizontal = 4.dp),
                        action = "See All"
                    ) 
                }
                item { Spacer(Modifier.height(12.dp)) }
                items(uiState.recentTransactions.take(5), key = { it.id }) { transaction ->
                    TransactionItem(
                        transaction = transaction, 
                        modifier = Modifier.padding(horizontal = 24.dp),
                        onClick = { selectedTransaction = transaction }
                    )
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(transaction = transaction, onDismiss = { selectedTransaction = null })
    }
}

// Removed FinancialInsightsRow and InsightChip

