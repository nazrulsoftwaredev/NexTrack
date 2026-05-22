package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.DateRangeFilterSection
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection
import com.nazrul.nextrack.features.work.data.WorkFilter
import com.nazrul.nextrack.features.work.data.WorkSortType

@Composable
fun WorkFilterSheet(
    currentFilter: WorkFilter,
    onApply: (WorkFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(currentFilter) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { onApply(WorkFilter()); onDismiss() },
        onApply = { onApply(filter); onDismiss() }
    ) {
        FilterSection("Status") {
            FilterChipGroup(
                items = listOf("Pending", "Confirmed", "In Progress", "Completed", "Cancelled"),
                selected = filter.status,
                onSelect = { filter = filter.copy(status = it) },
                labelOf = { it }
            )
        }

        FilterSection("Sort By") {
            FilterChipGroup(
                items = WorkSortType.entries,
                selected = filter.sortBy.takeIf { it != WorkSortType.DATE_DESC },
                onSelect = { filter = filter.copy(sortBy = it ?: WorkSortType.DATE_DESC) },
                labelOf = {
                    when (it) {
                        WorkSortType.DATE_DESC -> "Newest"
                        WorkSortType.DATE_ASC -> "Oldest"
                        WorkSortType.INCOME_DESC -> "Highest Revenue"
                        WorkSortType.INCOME_ASC -> "Lowest Revenue"
                    }
                }
            )
        }

        DateRangeFilterSection(
            startDate = filter.fromDate,
            endDate = filter.toDate,
            onStartDateChange = { filter = filter.copy(fromDate = it) },
            onEndDateChange = { filter = filter.copy(toDate = it) }
        )
    }
}
