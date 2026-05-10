package com.nazrul.nextrack.features.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.components.SectionTitle
import com.nazrul.nextrack.features.dashboard.components.TransactionItem
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.dashboard.utils.DashboardDimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    onBack: () -> Unit,
    viewModel: GoalDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showContributeModal by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    val goalColor = uiState.goal?.let { Color(it.color) } ?: MaterialTheme.colorScheme.surface
    val contentColor = if (uiState.goal != null) Color.Black else MaterialTheme.colorScheme.onSurface

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = uiState.goal?.title ?: "",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                containerColor = goalColor,
                contentColor = contentColor
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showContributeModal = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Contribute") },
                containerColor = Color(0xFF00E676), // NexTrack Green
                contentColor = Color.Black
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.goal == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Goal not found")
            }
        } else {
            val goal = uiState.goal!!
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 80.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Goal Card Header
                item {
                    GoalHeader(goal)
                }

                item { Spacer(Modifier.height(8.dp)) }

                // Statistics/Info
                item {
                    GoalStats(goal)
                }

                // Savings Trend Placeholder
                item {
                    SavingsTrendCard(goal)
                }

                // Recent Transactions
                item {
                    SectionTitle(
                        "Recent Contributions",
                        modifier = Modifier.padding(horizontal = DashboardDimens.ScreenPadding)
                    )
                }

                if (uiState.recentTransactions.isEmpty()) {
                    item {
                        Text(
                            "No contributions yet",
                            modifier = Modifier.padding(horizontal = DashboardDimens.ScreenPadding),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(uiState.recentTransactions) { transaction ->
                        TransactionItem(
                            transaction = transaction,
                            onClick = { selectedTransaction = transaction }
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

    if (showContributeModal && uiState.goal != null) {
        // Simple contribution dialog if AddGoalContributionModal doesn't exist
        var amount by remember { mutableStateOf("") }
        var selectedWalletId by remember { mutableStateOf(uiState.wallets.firstOrNull()?.id ?: 0L) }

        AlertDialog(
            onDismissRequest = { showContributeModal = false },
            title = { Text("Contribute to ${uiState.goal!!.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Text("Select Wallet", style = MaterialTheme.typography.labelLarge)
                    uiState.wallets.forEach { wallet ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = wallet.id == selectedWalletId,
                                onClick = { selectedWalletId = wallet.id }
                            )
                            Text(wallet.name)
                            Spacer(Modifier.weight(1f))
                            Text(wallet.balance.formatToBDT())
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0 && selectedWalletId != 0L) {
                        viewModel.contribute(amt, selectedWalletId)
                        showContributeModal = false
                    }
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showContributeModal = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GoalHeader(goal: Goal) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(goal.color),
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier.padding(bottom = 32.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Current Progress",
                color = Color.Black.copy(alpha = 0.5f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = goal.currentAmount.formatToBDT(),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = Color.Black
            )
            Spacer(Modifier.height(24.dp))
            LinearProgressIndicator(
                progress = { goal.progress },
                modifier = Modifier.fillMaxWidth().height(12.dp),
                color = Color.Black,
                trackColor = Color.Black.copy(alpha = 0.1f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${(goal.progress * 100).toInt()}% completed",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black.copy(alpha = 0.8f)
                )
                Text(
                    "Target: ${goal.targetAmount.formatToBDT()}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun SavingsTrendCard(goal: Goal) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DashboardDimens.ScreenPadding),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "Savings Trend",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Trend graph will be here",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TrendInfoItem("Total Saved", goal.currentAmount.formatToBDT())
                TrendInfoItem("Est. Completion", if (goal.isCompleted) "Done" else "In Progress")
            }
        }
    }
}

@Composable
private fun TrendInfoItem(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GoalStats(goal: Goal) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DashboardDimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StatCard(
            label = "Remaining",
            value = goal.remainingAmount.formatToBDT(),
            modifier = Modifier.weight(1f)
        )
        StatCard(
            label = "Target",
            value = goal.targetAmount.formatToBDT(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
