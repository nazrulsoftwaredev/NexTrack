package com.nazrul.nextrack.features.wallet.components

import androidx.compose.runtime.*
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.AppSearchBar
import com.nazrul.nextrack.core.ui.components.DateRangeFilterSection
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection
import com.nazrul.nextrack.features.wallet.data.TransactionViewType
import com.nazrul.nextrack.features.wallet.data.WalletFilter
import com.nazrul.nextrack.features.wallet.data.WalletSortType

@Composable
fun WalletFilterSheet(
    currentFilter: WalletFilter,
    onApply: (WalletFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(currentFilter) }

    AppFilterSheet(
        onDismiss = onDismiss,
        onClear = { filter = WalletFilter(walletIds = currentFilter.walletIds); onApply(WalletFilter(walletIds = currentFilter.walletIds)); onDismiss() },
        onApply = { onApply(filter); onDismiss() }
    ) {
        AppSearchBar(
            query = filter.query,
            onQueryChange = { filter = filter.copy(query = it) },
            placeholder = "Search transactions..."
        )

        FilterSection("Transaction Type") {
            FilterChipGroup(
                items = TransactionViewType.entries,
                selected = filter.viewType.takeIf { it != TransactionViewType.ALL },
                onSelect = { filter = filter.copy(viewType = it ?: TransactionViewType.ALL) },
                labelOf = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
            )
        }

        FilterSection("Sort By") {
            FilterChipGroup(
                items = WalletSortType.entries,
                selected = filter.sortType.takeIf { it != WalletSortType.NEWEST },
                onSelect = { filter = filter.copy(sortType = it ?: WalletSortType.NEWEST) },
                labelOf = {
                    when (it) {
                        WalletSortType.NEWEST -> "Newest"
                        WalletSortType.OLDEST -> "Oldest"
                        WalletSortType.HIGHEST_AMOUNT -> "Highest"
                        WalletSortType.LOWEST_AMOUNT -> "Lowest"
                    }
                }
            )
        }

        DateRangeFilterSection(
            startDate = filter.startDate,
            endDate = filter.endDate,
            onStartDateChange = { filter = filter.copy(startDate = it) },
            onEndDateChange = { filter = filter.copy(endDate = it) }
        )
    }
}
