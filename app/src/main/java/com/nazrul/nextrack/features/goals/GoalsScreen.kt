package com.nazrul.nextrack.features.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppHeroCard
import com.nazrul.nextrack.core.ui.components.AppMiniStatCard
import com.nazrul.nextrack.core.ui.components.AppSectionHeader
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.ui.components.GoalItem as CoreGoalItem
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TaskAlt

@Composable
fun GoalsScreen(
    onGoalClick: (Long) -> Unit,
    onNavigateToAllGoals: () -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val activeGoals by viewModel.activeGoals.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    
    GoalsScreenContent(
        activeGoals = activeGoals,
        stats = stats,
        onAddGoal = viewModel::addGoal,
        onGoalClick = onGoalClick,
        onNavigateToAllGoals = onNavigateToAllGoals
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreenContent(
    activeGoals: List<Goal>,
    stats: GoalStats,
    onAddGoal: (String, Double) -> Unit,
    onGoalClick: (Long) -> Unit,
    onNavigateToAllGoals: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    var showAddGoal by remember { mutableStateOf(value = false) }

    // Staggered entrance animation state
    val isPreview = LocalInspectionMode.current
    var showContent by rememberSaveable { mutableStateOf(isPreview) }
    LaunchedEffect(activeGoals) {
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
            verticalArrangement = Arrangement.spacedBy(spacing.none),
        ) {
            item { Spacer(Modifier.height(spacing.lg)) }

            item(key = "goals_hero") {
                StaggeredEntrance(visible = showContent, index = 0) {
                    AppHeroCard(
                        title = "Savings Goals",
                        subtitle = "Plan your future",
                        icon = Icons.Rounded.Analytics,
                        mainLabel = "Total Saved",
                        mainValue = stats.totalSaved.formatToBDT(),
                        badgeValue = stats.totalGoals.toString(),
                        badgeLabel = "Goals",
                        modifier = Modifier.padding(horizontal = spacing.screenPadding)
                    )
                }
            }

            item { Spacer(Modifier.height(spacing.md)) }

            /**
             * QUICK STATS
             */
            item(key = "goals_quick_stats") {
                StaggeredEntrance(visible = showContent, index = 1) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.screenPadding),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        AppMiniStatCard(
                            modifier = Modifier.weight(1f),
                            title = "Active",
                            value = stats.activeCount.toString(),
                            icon = Icons.AutoMirrored.Rounded.Assignment,
                            color = colors.primary
                        )

                        AppMiniStatCard(
                            modifier = Modifier.weight(1f),
                            title = "Saved",
                            value = stats.totalSaved.formatToBDT(),
                            icon = Icons.Rounded.Savings,
                            color = colors.success
                        )

                        AppMiniStatCard(
                            modifier = Modifier.weight(1f),
                            title = "Done",
                            value = stats.completedCount.toString(),
                            icon = Icons.Rounded.TaskAlt,
                            color = colors.accent
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(spacing.sectionGap)) }

            item(key = "goals_header") {
                StaggeredEntrance(visible = showContent, index = 2) {
                    AppSectionHeader(
                        title = "Active Goals",
                        modifier = Modifier.padding(horizontal = spacing.screenPadding),
                        action = "View All",
                        onAction = onNavigateToAllGoals
                    )
                }
            }

            item { Spacer(Modifier.height(spacing.md)) }

            if (activeGoals.isEmpty()) {
                item {
                    StaggeredEntrance(visible = showContent, index = 3) {
                        EmptyGoalsState { showAddGoal = true }
                    }
                }
            } else {
                items(activeGoals, key = { it.id }) { goal ->
                    StaggeredEntrance(visible = showContent, index = 3) {
                        GoalItem(
                            goal = goal,
                            onClick = { onGoalClick(goal.id) }
                        )
                    }
                    Spacer(Modifier.height(spacing.md))
                }
            }
        }

        // FAB
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = spacing.lg, bottom = 96.dp)) {
            AppFAB(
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
                        onAddGoal(title, amount)
                        showAddGoal = false
                    }
                )
            }
        }
    }
}

@Composable
fun GoalItem(
    goal: Goal,
    onClick: () -> Unit
) {
    CoreGoalItem(
        title = goal.title,
        targetAmount = goal.targetAmount.formatToBDT(),
        currentAmount = goal.currentAmount.formatToBDT(),
        remainingAmount = goal.remainingAmount.formatToBDT(),
        progress = goal.progress,
        isCompleted = goal.isCompleted,
        modifier = Modifier.fillMaxWidth().padding(horizontal = NexTheme.spacing.screenPadding),
        onClick = onClick
    )
}

@Composable
fun AddGoalSheetContent(
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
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
                if (title.isNotEmpty() && (amt > 0)) {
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

@Preview(showBackground = true)
@Composable
private fun GoalsScreenPreview() {
    NexTrackTheme {
        GoalsScreenContent(
            activeGoals = listOf(
                Goal(id = 1, title = "MacBook Pro", targetAmount = 250000.0, currentAmount = 50000.0),
                Goal(id = 2, title = "Japan Trip", targetAmount = 300000.0, currentAmount = 150000.0)
            ),
            stats = GoalStats(
                activeCount = 2,
                completedCount = 1,
                totalSaved = 300000.0,
                totalGoals = 3
            ),
            onAddGoal = { _, _ -> },
            onGoalClick = { },
            onNavigateToAllGoals = { }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyGoalsScreenPreview() {
    NexTrackTheme {
        GoalsScreenContent(
            activeGoals = emptyList(),
            stats = GoalStats(),
            onAddGoal = { _, _ -> },
            onGoalClick = { },
            onNavigateToAllGoals = { }
        )
    }
}
