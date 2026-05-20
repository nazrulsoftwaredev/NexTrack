package com.nazrul.nextrack.features.network

import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.AppSearchBar
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection

@Composable
fun NetworkFilterSheet(
    currentCategory: String?,
    currentSearch: String,
    onApply: (category: String?, search: String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(currentCategory) }
    var search by remember { mutableStateOf(currentSearch) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { onApply(null, ""); onDismiss() },
        onApply = { onApply(category, search); onDismiss() }
    ) {
        AppSearchBar(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Search contacts..."
        )

        FilterSection("Category") {
            FilterChipGroup(
                items = listOf("Client", "Partner", "Vendor", "Member"),
                selected = category,
                onSelect = { category = it },
                labelOf = { it }
            )
        }
    }
}
