package com.nazrul.nextrack.features.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.goals.components.GoalFilterSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllGoalsScreen(
    onBack: () -> Unit,
    onGoalClick: (Long) -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val filteredGoals by viewModel.filteredAllGoals.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(value = false) }

    LaunchedEffect(searchQuery) {
        viewModel.setSearchQuery(searchQuery)
    }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "All Goals",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search goals...",
                    modifier = Modifier.weight(1f)
                )

                AppFilterButton(
                    onClick = { showFilterSheet = true },
                    isActive = (filter.status != null || filter.sortBy != GoalSortType.DATE_DESC)
                )
            }

            // Filter pills
            val pills = buildList {
                if (filter.status != null) add(FilterPill(filter.status!!) { viewModel.setStatusFilter("All") })
                if (filter.sortBy != GoalSortType.DATE_DESC) {
                    val label = when (filter.sortBy) {
                        GoalSortType.DATE_ASC -> "Oldest"
                        GoalSortType.AMOUNT_DESC -> "Highest Amount"
                        GoalSortType.AMOUNT_ASC -> "Lowest Amount"
                        GoalSortType.PROGRESS_DESC -> "Most Progress"
                        else -> ""
                    }
                    if (label.isNotEmpty()) add(FilterPill(label) { viewModel.setSort(GoalSortType.DATE_DESC) })
                }
            }
            if (pills.isNotEmpty()) {
                AppFilterPills(
                    pills = pills,
                    onClearAll = { viewModel.clearFilters() },
                    modifier = Modifier.padding(horizontal = spacing.screenPadding, vertical = spacing.xs)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = spacing.screenPadding,
                    vertical = spacing.sm
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                if (filteredGoals.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(spacing.huge), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No goals found",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    items(filteredGoals, key = { it.id }) { goal ->
                        GoalItem(
                            goal = goal
                        ) { onGoalClick(goal.id) }
                    }
                }
                
                item {
                    Spacer(modifier = Modifier.height(120.dp))
                }
            }
        }

        if (showFilterSheet) {
            GoalFilterSheet(
                currentFilter = filter,
                onApply = { newFilter ->
                    viewModel.applyFilter(newFilter)
                    showFilterSheet = false
                },
                onDismiss = { showFilterSheet = false }
            )
        }
    }
}
