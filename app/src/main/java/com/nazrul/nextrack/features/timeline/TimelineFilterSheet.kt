package com.nazrul.nextrack.features.timeline

import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.DateRangeFilterSection
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection

@Composable
fun TimelineFilterSheet(
    currentFilter: TimelineFilter,
    currentStartDate: Long?,
    currentEndDate: Long?,
    onApply: (TimelineFilter, Long?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(currentFilter) }
    var startDate by remember { mutableStateOf(currentStartDate) }
    var endDate by remember { mutableStateOf(currentEndDate) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { onApply(TimelineFilter.ALL, null, null); onDismiss() },
        onApply = { onApply(filter, startDate, endDate); onDismiss() }
    ) {
        FilterSection("Type") {
            FilterChipGroup(
                items = TimelineFilter.entries,
                selected = filter.takeIf { it != TimelineFilter.ALL },
                onSelect = { filter = it ?: TimelineFilter.ALL },
                labelOf = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
            )
        }

        DateRangeFilterSection(
            startDate = startDate,
            endDate = endDate,
            onStartDateChange = { startDate = it },
            onEndDateChange = { endDate = it }
        )
    }
}
