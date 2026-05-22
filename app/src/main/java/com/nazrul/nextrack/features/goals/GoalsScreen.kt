package com.nazrul.nextrack.features.goals

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.GoalItem as CoreGoalItem
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.textField.AppTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    
    var showAddGoal by remember { mutableStateOf(false) }

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(goals) {
        if (!showContent) {
            delay(50)
            showContent = true
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = spacing.none,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.none)
        ) {
            item { Spacer(Modifier.height(spacing.lg)) }

            item(key = "goals_overview") {
                StaggeredEntrance(visible = showContent, index = 0) {
                    GoalsOverviewRow(goals = goals)
                }
            }

            item { Spacer(Modifier.height(spacing.sectionGap)) }

            item(key = "goals_header") {
                StaggeredEntrance(visible = showContent, index = 1) {
                    SectionHeader(
                        title = "Savings Goals",
                        modifier = Modifier.padding(horizontal = spacing.xs),
                        action = "Add New",
                        onAction = { showAddGoal = true }
                    )
                }
            }

            item { Spacer(Modifier.height(spacing.md)) }

            if (goals.isEmpty()) {
                item {
                    StaggeredEntrance(visible = showContent, index = 2) {
                        EmptyGoalsState(onAddClick = { showAddGoal = true })
                    }
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    StaggeredEntrance(visible = showContent, index = 2) {
                        GoalItem(
                            goal = goal,
                            onContribute = { amount, walletId ->
                                viewModel.contributeToGoal(goal.id, amount, walletId)
                            },
                            wallets = wallets
                        )
                    }
                    Spacer(Modifier.height(spacing.md))
                }
            }
        }

        // FAB
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = spacing.lg, bottom = 96.dp)) {
            com.nazrul.nextrack.core.ui.components.AppFAB(
                onClick = { showAddGoal = true },
                icon = Icons.Default.Add,
                label = "Add Goal"
            )
        }

        if (showAddGoal) {
            AppBottomSheet(
                onDismissRequest = { showAddGoal = false }
            ) {
                AddGoalSheetContent(
                    onDismiss = { showAddGoal = false },
                    onConfirm = { title, amount ->
                        viewModel.addGoal(title, amount)
                        showAddGoal = false
                    }
                )
            }
        }
    }
}

@Composable
fun GoalsOverviewRow(goals: List<Goal>) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val totalSaved = goals.sumOf { it.currentAmount }
    val completedCount = goals.count { it.isCompleted }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)
    ) {
        AppStatCard(
            label = "Goals",
            value = goals.size.toString(),
            icon = Icons.Default.Flag,
            modifier = Modifier.weight(1f)
        )
        AppStatCard(
            label = "Saved",
            value = "৳${totalSaved.toInt()}",
            icon = Icons.Default.Savings,
            valueColor = colors.success,
            modifier = Modifier.weight(1f)
        )
        AppStatCard(
            label = "Done",
            value = completedCount.toString(),
            icon = Icons.Default.CheckCircle,
            valueColor = colors.accent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun GoalItem(
    goal: Goal,
    onContribute: (Double, Long) -> Unit,
    wallets: List<Wallet>
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var showContribute by remember { mutableStateOf(false) }

    CoreGoalItem(
        title = goal.title,
        targetAmount = "৳${goal.targetAmount.toInt()}",
        currentAmount = "৳${goal.currentAmount.toInt()}",
        remainingAmount = "৳${goal.remainingAmount.toInt()}",
        progress = goal.progress,
        isCompleted = goal.isCompleted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        bottomContent = {
            if (!goal.isCompleted) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick contribute chips
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            listOf(500, 1000, 5000).forEach { amount ->
                                SuggestionChip(
                                    onClick = {
                                        wallets.firstOrNull()?.id?.let { walletId ->
                                            onContribute(amount.toDouble(), walletId)
                                        }
                                    },
                                    label = { Text("৳$amount", style = MaterialTheme.typography.labelSmall) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = colors.surfaceVariant.copy(alpha = 0.4f),
                                        labelColor = colors.primary
                                    ),
                                    border = SuggestionChipDefaults.suggestionChipBorder(
                                        enabled = true,
                                        borderColor = colors.primary.copy(alpha = 0.3f)
                                    )
                                )
                            }
                        }

                        IconButton(
                            onClick = { showContribute = !showContribute },
                            modifier = Modifier.background(colors.primary.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (showContribute) Icons.Default.Close else Icons.Default.Add,
                                contentDescription = "Contribute",
                                tint = colors.primary,
                                modifier = Modifier.size(spacing.xl)
                            )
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
        }
    )
}

@Composable
fun ContributeSection(
    wallets: List<Wallet>,
    onContribute: (Double, Long) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    var amount by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf<Long?>(wallets.firstOrNull()?.id) }
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(top = spacing.lg)) {
        AppTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Custom Amount",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(spacing.md))
        
        Text(
            "Select Wallet", 
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(bottom = spacing.sm)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            wallets.forEach { wallet ->
                AppChip(
                    label = wallet.name,
                    selected = selectedWalletId == wallet.id,
                    onClick = { selectedWalletId = wallet.id }
                )
            }
        }

        AppButton(
            onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (amt > 0 && selectedWalletId != null) {
                    onContribute(amt, selectedWalletId!!)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.lg),
            enabled = amount.isNotEmpty() && selectedWalletId != null,
            containerColor = colors.success,
            contentColor = Color.White
        ) {
            Text("Confirm Contribution", style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
fun AddGoalSheetContent(
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacing.lg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Text(
            text = "Set New Goal",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary
        )
        
        Spacer(modifier = Modifier.height(spacing.lg))

        AppTextField(
            value = title,
            onValueChange = { title = it },
            label = "What are you saving for?",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(spacing.md))

        AppTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Target Amount",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(spacing.xl))
        
        AppButton(
            onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (title.isNotEmpty() && amt > 0) {
                    onConfirm(title, amt)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            containerColor = colors.primary,
            contentColor = Color.White
        ) {
            Text("Create Goal")
        }
        
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel", color = colors.textMuted)
        }
    }
}

@Composable
fun EmptyGoalsState(onAddClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Flag,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = colors.surfaceVariant
        )
        Spacer(modifier = Modifier.height(spacing.md))
        Text(
            text = "🎯 Build your future",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = "Track savings for your next laptop,\nvacation, or emergency fund.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(spacing.xl))
        AppButton(
            onClick = onAddClick,
            containerColor = colors.primary.copy(alpha = 0.1f),
            contentColor = colors.primary
        ) {
            Text("Add Your First Goal")
        }
    }
}
