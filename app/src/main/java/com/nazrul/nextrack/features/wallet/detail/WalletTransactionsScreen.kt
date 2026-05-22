package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.wallet.components.WalletTimeline
import com.nazrul.nextrack.features.wallet.components.WalletFilterSheet
import com.nazrul.nextrack.features.wallet.data.TransactionViewType
import com.nazrul.nextrack.features.wallet.data.WalletSortType
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.core.domain.model.Transaction
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTransactionsScreen(
    onBack: () -> Unit,
    viewModel: WalletDetailViewModel = hiltViewModel()
) {
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val transactions = viewModel.transactions.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val collapsedHeaders by viewModel.collapsedHeaders.collectAsStateWithLifecycle()

    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // Initialize with last 30 days if no filter set
    LaunchedEffect(Unit) {
        if (filter.startDate == null) {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -30)
            viewModel.updateStartDate(calendar.timeInMillis)
        }
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = wallet?.name ?: "Transactions",
                subtitle = "History",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    com.nazrul.nextrack.core.ui.components.AppFilterButton(
                        onClick = { showFilterSheet = true },
                        isActive = filter.viewType != TransactionViewType.ALL || filter.startDate != null || filter.sortType != WalletSortType.NEWEST || filter.query.isNotBlank()
                    )
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Filter Pills
            val hasFilters = filter.viewType != TransactionViewType.ALL || filter.startDate != null || filter.sortType != WalletSortType.NEWEST || filter.query.isNotBlank()
            if (hasFilters) {
                com.nazrul.nextrack.core.ui.components.AppFilterPills(
                    pills = buildList {
                        if (filter.viewType != TransactionViewType.ALL) add(com.nazrul.nextrack.core.ui.components.FilterPill(filter.viewType.name.lowercase().replaceFirstChar { it.uppercase() }) { viewModel.updateViewType(TransactionViewType.ALL) })
                        if (filter.startDate != null) add(com.nazrul.nextrack.core.ui.components.FilterPill("Date Range") { viewModel.updateStartDate(null); viewModel.updateEndDate(null) })
                        if (filter.sortType != WalletSortType.NEWEST) add(com.nazrul.nextrack.core.ui.components.FilterPill("Sort: ${filter.sortType.name.lowercase().replace("_", " ")}") { viewModel.updateSortType(WalletSortType.NEWEST) })
                        if (filter.query.isNotBlank()) add(com.nazrul.nextrack.core.ui.components.FilterPill("\"${filter.query}\"") { viewModel.updateSearch("") })
                    },
                    onClearAll = { viewModel.clearFilters() },
                    modifier = Modifier.padding(horizontal = spacing.screenPadding, vertical = spacing.sm)
                )
            }

            WalletTimeline(
                transactions = transactions,
                onTransactionClick = { selectedTransaction = it },
                modifier = Modifier.fillMaxSize(),
                collapsedHeaders = collapsedHeaders,
                onHeaderClick = viewModel::toggleHeaderCollapse
            )
        }

        if (showFilterSheet) {
            WalletFilterSheet(
                currentFilter = filter,
                onApply = { viewModel.applyFilter(it) },
                onDismiss = { showFilterSheet = false }
            )
        }

        selectedTransaction?.let {
            TransactionDetailModal(transaction = it, onDismiss = { selectedTransaction = null })
        }
    }
}
