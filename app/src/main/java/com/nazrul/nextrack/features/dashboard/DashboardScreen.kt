package com.nazrul.nextrack.features.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.*
import com.nazrul.nextrack.features.dashboard.utils.DashboardDimens
import java.util.Calendar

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
) {
    val uiState by viewModel.uiState.collectAsState()
    var isBalanceVisible by remember { mutableStateOf(true) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    // Stable Callbacks
    val onToggleBalanceVisibility = remember { { isBalanceVisible = !isBalanceVisible } }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Primary)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(DashboardDimens.SectionSpacing)
        ) {
            // Hero Balance Card
            item {
                val netSavings = uiState.monthlyIncome - uiState.monthlyExpense
                val savingsRate = if (uiState.monthlyIncome > 0) {
                    (netSavings / uiState.monthlyIncome).coerceIn(0.0, 1.0).toFloat()
                } else 0f

                HeroBalanceCard(
                    totalBalance = uiState.totalBalance,
                    netMonthly = netSavings,
                    savingsRate = savingsRate,
                    isVisible = isBalanceVisible,
                    onToggleVisibility = onToggleBalanceVisibility,
                    insights = uiState.smartInsights
                )
            }

            // Quick Actions
            item {
                QuickActionsSection(onActionClick = { action ->
                    when (action) {
                        "income" -> onNavigateToAddTransaction("Income")
                        "expense" -> onNavigateToAddTransaction("Expense")
                        "due" -> onNavigateToAddDue()
                        "transfer" -> onNavigateToAddTransaction("Transfer")
                    }
                })
            }

            // Finance Snapshot
            item {
                DashboardFinanceSnapshot(
                    income = uiState.monthlyIncome,
                    expense = uiState.monthlyExpense,
                    pendingReceivables = uiState.pendingReceivables,
                    pendingPayables = uiState.pendingPayables
                )
            }

            // Goals Progress
            if (uiState.activeGoals.isNotEmpty()) {
                item {
                    GoalTrackingSection(
                        goals = uiState.activeGoals,
                        onViewAll = onNavigateToGoals,
                        onGoalClick = { onNavigateToGoalDetails(it.id) })
                }
            }

            // Recent Transactions (Limited to 5)
            if (uiState.recentTransactions.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Activity",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { /* Navigate to Timeline */ }) {
                            Text("See All")
                        }
                    }
                }
                items(
                    items = uiState.recentTransactions.take(5), key = { it.id }) { transaction ->
                    TransactionItem(
                        transaction = transaction, onClick = { selectedTransaction = transaction })
                }
            }
        }
    }

    selectedTransaction?.let { transaction ->
        TransactionDetailModal(
            transaction = transaction, onDismiss = { selectedTransaction = null })
    }
}
