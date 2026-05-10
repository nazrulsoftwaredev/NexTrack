package com.nazrul.nextrack.features.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Success

@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val goals by viewModel.goals.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    
    var showAddGoal by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddGoal = true },
                containerColor = Primary,
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Goal")
            }
        },
        containerColor = Color.Transparent
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 16.dp,
                bottom = padding.calculateBottomPadding() + 80.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Your Financial Goals",
                    style = MaterialTheme.typography.titleLarge,
                    color = Primary
                )
            }

            if (goals.isEmpty()) {
                item {
                    Text(
                        text = "No goals set yet. Start by adding one!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(goals, key = { it.id }) { goal ->
                GoalItem(
                    goal = goal,
                    onContribute = { amount, walletId ->
                        viewModel.contributeToGoal(goal.id, amount, walletId)
                    },
                    wallets = wallets
                )
            }
        }

        if (showAddGoal) {
            AddGoalDialog(
                onDismiss = { showAddGoal = false },
                onConfirm = { title, amount ->
                    viewModel.addGoal(title, amount)
                    showAddGoal = false
                }
            )
        }
    }
}

@Composable
fun GoalItem(
    goal: Goal,
    onContribute: (Double, Long) -> Unit,
    wallets: List<Wallet>
) {
    var showContribute by remember { mutableStateOf(false) }

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Target: ৳${goal.targetAmount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${(goal.progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = Success
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = Success,
            trackColor = Success.copy(alpha = 0.2f),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Saved: ৳${goal.currentAmount}",
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = "Left: ৳${goal.remainingAmount}",
                style = MaterialTheme.typography.labelSmall,
                color = if (goal.remainingAmount > 0) Color.Unspecified else Success
            )
        }

        if (!goal.isCompleted) {
            Button(
                onClick = { showContribute = !showContribute },
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary.copy(alpha = 0.1f),
                    contentColor = Primary
                )
            ) {
                Text(if (showContribute) "Cancel" else "Contribute")
            }
        }

        if (showContribute) {
            ContributeSection(
                wallets = wallets,
                onContribute = { amount, walletId ->
                    onContribute(amount, walletId)
                    showContribute = false
                }
            )
        }
    }
}

@Composable
fun ContributeSection(
    wallets: List<Wallet>,
    onContribute: (Double, Long) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf<Long?>(wallets.firstOrNull()?.id) }
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(top = 16.dp)) {
        AppTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Amount to contribute",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text("Select Wallet:", style = MaterialTheme.typography.labelMedium)
        wallets.forEach { wallet ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = selectedWalletId == wallet.id,
                    onClick = { selectedWalletId = wallet.id }
                )
                Text(
                    text = "${wallet.name} (৳${wallet.balance})",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Button(
            onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (amt > 0 && selectedWalletId != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onContribute(amt, selectedWalletId!!)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            enabled = amount.isNotEmpty() && selectedWalletId != null,
            colors = ButtonDefaults.buttonColors(containerColor = Success)
        ) {
            Text("Confirm", color = Color.Black)
        }
    }
}

@Composable
fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set New Goal") },
        text = {
            Column {
                AppTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Goal Title (e.g., Laptop)"
                )
                Spacer(modifier = Modifier.height(12.dp))
                AppTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "Target Amount"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (title.isNotEmpty() && amt > 0) {
                    onConfirm(title, amt)
                }
            }) {
                Text("Create", color = Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
