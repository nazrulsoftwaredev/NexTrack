package com.nazrul.nextrack.features.goals

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val goals by viewModel.goals.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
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
        // Layered radial glow background matching Dashboard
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
    val totalSaved = goals.sumOf { it.currentAmount }
    val completedCount = goals.count { it.isCompleted }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NexTheme.spacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.gridGap)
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
            valueColor = Success400,
            modifier = Modifier.weight(1f)
        )
        AppStatCard(
            label = "Done",
            value = completedCount.toString(),
            icon = Icons.Default.CheckCircle,
            valueColor = Accent400,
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
    var showContribute by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = goal.progress,
        label = "GoalProgress"
    )

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NexTheme.spacing.screenPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NexTheme.colors.textPrimary
                )
                Text(
                    text = "Target: ৳${goal.targetAmount.toInt()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexTheme.colors.textSecondary
                )
            }
            Text(
                text = "${(goal.progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = if (goal.isCompleted) Success400 else NexTheme.colors.primary
            )
        }

        Spacer(modifier = Modifier.height(NexTheme.spacing.md))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = if (goal.isCompleted) Success400 else NexTheme.colors.primary,
            trackColor = (if (goal.isCompleted) Success400 else NexTheme.colors.primary).copy(alpha = 0.1f),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(NexTheme.spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Saved: ৳${goal.currentAmount.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = NexTheme.colors.textMuted
            )
            Text(
                text = "Left: ৳${goal.remainingAmount.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = if (goal.remainingAmount > 0) NexTheme.colors.textMuted else Success400
            )
        }

        if (!goal.isCompleted) {
            Spacer(modifier = Modifier.height(NexTheme.spacing.md))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quick contribute chips
                Row(horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)) {
                    listOf(500, 1000, 5000).forEach { amount ->
                        SuggestionChip(
                            onClick = { 
                                wallets.firstOrNull()?.id?.let { walletId ->
                                    onContribute(amount.toDouble(), walletId)
                                }
                            },
                            label = { Text("৳$amount", style = MaterialTheme.typography.labelSmall) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = NexTheme.colors.surfaceVariant.copy(alpha = 0.4f),
                                labelColor = NexTheme.colors.primary
                            ),
                            border = SuggestionChipDefaults.suggestionChipBorder(
                                enabled = true,
                                borderColor = NexTheme.colors.primary.copy(alpha = 0.3f)
                            )
                        )
                    }
                }

                IconButton(
                    onClick = { showContribute = !showContribute },
                    modifier = Modifier.background(NexTheme.colors.primary.copy(alpha = 0.1f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (showContribute) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = "Contribute",
                        tint = NexTheme.colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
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

    Column(modifier = Modifier.padding(top = NexTheme.spacing.lg)) {
        AppTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Custom Amount",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(NexTheme.spacing.md))
        
        Text(
            "Select Wallet", 
            style = MaterialTheme.typography.labelMedium,
            color = NexTheme.colors.textSecondary,
            modifier = Modifier.padding(bottom = NexTheme.spacing.sm)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
        ) {
            wallets.forEach { wallet ->
                AppChip(
                    label = wallet.name,
                    selected = selectedWalletId == wallet.id,
                    onClick = { selectedWalletId = wallet.id }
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
                .padding(top = NexTheme.spacing.lg),
            enabled = amount.isNotEmpty() && selectedWalletId != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = Success400,
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(NexTheme.radius.md)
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
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(NexTheme.spacing.lg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Text(
            text = "Set New Goal",
            style = MaterialTheme.typography.headlineSmall,
            color = NexTheme.colors.textPrimary
        )
        
        Spacer(modifier = Modifier.height(NexTheme.spacing.lg))
        
        AppTextField(
            value = title,
            onValueChange = { title = it },
            label = "What are you saving for?",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(NexTheme.spacing.md))
        
        AppTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Target Amount",
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(NexTheme.spacing.xl))
        
        Button(
            onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (title.isNotEmpty() && amt > 0) {
                    onConfirm(title, amt)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NexTheme.colors.primary, contentColor = Color.White),
            shape = RoundedCornerShape(NexTheme.radius.md)
        ) {
            Text("Create Goal")
        }
        
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel", color = NexTheme.colors.textMuted)
        }
    }
}

@Composable
fun EmptyGoalsState(onAddClick: () -> Unit) {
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
            tint = NexTheme.colors.surfaceVariant
        )
        Spacer(modifier = Modifier.height(NexTheme.spacing.md))
        Text(
            text = "🎯 Build your future",
            style = MaterialTheme.typography.titleLarge,
            color = NexTheme.colors.textPrimary
        )
        Spacer(modifier = Modifier.height(NexTheme.spacing.xs))
        Text(
            text = "Track savings for your next laptop,\nvacation, or emergency fund.",
            style = MaterialTheme.typography.bodyMedium,
            color = NexTheme.colors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(NexTheme.spacing.xl))
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(containerColor = NexTheme.colors.primary.copy(alpha = 0.1f), contentColor = NexTheme.colors.primary)
        ) {
            Text("Add Your First Goal")
        }
    }
}
