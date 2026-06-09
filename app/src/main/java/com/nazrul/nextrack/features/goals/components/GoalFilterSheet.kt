package com.nazrul.nextrack.features.goals.components

import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection
import com.nazrul.nextrack.features.goals.GoalFilter
import com.nazrul.nextrack.features.goals.GoalSortType

@Composable
fun GoalFilterSheet(
    currentFilter: GoalFilter,
    onApply: (GoalFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(currentFilter) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { onApply(GoalFilter()); onDismiss() },
        onApply = { onApply(filter); onDismiss() }
    ) {
        FilterSection("Status") {
            FilterChipGroup(
                items = listOf("Active", "Completed"),
                selected = filter.status,
                onSelect = { filter = filter.copy(status = it) },
                labelOf = { it }
            )
        }

        FilterSection("Sort By") {
            FilterChipGroup(
                items = GoalSortType.entries,
                selected = filter.sortBy,
                onSelect = { filter = filter.copy(sortBy = it ?: GoalSortType.DATE_DESC) },
                labelOf = {
                    when (it) {
                        GoalSortType.DATE_DESC -> "Newest"
                        GoalSortType.DATE_ASC -> "Oldest"
                        GoalSortType.AMOUNT_DESC -> "Highest Amount"
                        GoalSortType.AMOUNT_ASC -> "Lowest Amount"
                        GoalSortType.PROGRESS_DESC -> "Most Progress"
                    }
                }
            )
        }
    }
}
