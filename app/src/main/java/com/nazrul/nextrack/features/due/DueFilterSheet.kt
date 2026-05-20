package com.nazrul.nextrack.features.due

import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.AppSearchBar
import com.nazrul.nextrack.core.ui.components.DateRangeFilterSection
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection

@Composable
fun DueFilterSheet(
    currentStatus: String?,
    currentSearch: String,
    currentStartDate: Long? = null,
    currentEndDate: Long? = null,
    onApply: (status: String?, search: String, startDate: Long?, endDate: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var status by remember { mutableStateOf(currentStatus) }
    var search by remember { mutableStateOf(currentSearch) }
    var startDate by remember { mutableStateOf(currentStartDate) }
    var endDate by remember { mutableStateOf(currentEndDate) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { onApply(null, "", null, null); onDismiss() },
        onApply = { onApply(status, search, startDate, endDate); onDismiss() }
    ) {
        AppSearchBar(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Search by name..."
        )

        FilterSection("Status") {
            FilterChipGroup(
                items = listOf("Overdue", "Partial", "Upcoming", "Completed"),
                selected = status,
                onSelect = { status = it },
                labelOf = { it }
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
