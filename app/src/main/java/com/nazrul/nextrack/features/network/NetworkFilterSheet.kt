package com.nazrul.nextrack.features.network

import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection

@Composable
fun NetworkFilterSheet(
    currentCategory: String?,
    currentDueStatus: String?,
    categories: List<String>,
    onApply: (category: String?, dueStatus: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(currentCategory) }
    var dueStatus by remember { mutableStateOf(currentDueStatus) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { onApply(null, null); onDismiss() },
        onApply = { onApply(category, dueStatus); onDismiss() }
    ) {
        FilterSection("Category") {
            FilterChipGroup(
                items = categories.ifEmpty { listOf("Client", "Vendor", "Friend", "Corporate", "Family", "Event") },
                selected = category,
                onSelect = { category = it },
                labelOf = { it }
            )
        }

        FilterSection("Due Status") {
            FilterChipGroup(
                items = listOf("Has Due", "No Due", "Receivable", "Payable"),
                selected = dueStatus,
                onSelect = { dueStatus = it },
                labelOf = { it }
            )
        }
    }
}
