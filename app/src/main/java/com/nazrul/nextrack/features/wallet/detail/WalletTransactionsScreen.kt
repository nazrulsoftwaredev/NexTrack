package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.wallet.components.WalletFilterSheet
import com.nazrul.nextrack.features.wallet.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletTransactionsScreen(
    onBack: () -> Unit,
    viewModel: WalletTransactionsViewModel = hiltViewModel()
) {
    val walletName by viewModel.walletName.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val transactions = viewModel.transactions.collectAsLazyPagingItems()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    // Production Optimization: Track filter history to identify genuine filter switches
    // and preserve scroll state during configuration changes (e.g., screen rotation).
    var previousFilter by remember { mutableStateOf<WalletFilter?>(null) }
    var pendingScrollToTop by remember { mutableStateOf(false) }

    LaunchedEffect(filter) {
        if (previousFilter != null && previousFilter != filter) {
            pendingScrollToTop = true
        }
        previousFilter = filter
    }

    // ✅ FIX: Wait for the Paging library to finish loading fresh data before resetting scroll position
    var isRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(transactions.loadState.refresh) {
        if (transactions.loadState.refresh is LoadState.Loading) {
            isRefreshing = true
        }
        if (transactions.loadState.refresh is LoadState.NotLoading && isRefreshing && pendingScrollToTop) {
            listState.scrollToItem(0)
            pendingScrollToTop = false
            isRefreshing = false
        }
    }

    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = walletName,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    AppFilterButton(
                        onClick = { showFilterSheet = true },
                        isActive = filter.viewType != TransactionViewType.ALL || filter.startDate != null || filter.sortType != WalletSortType.NEWEST || filter.query.isNotBlank()
                    )
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Active filter pills data preparation
            val pills = remember(filter) {
                buildList {
                    if (filter.viewType != TransactionViewType.ALL) {
                        add(FilterPill(filter.viewType.name.lowercase().replaceFirstChar { it.uppercase() }) { 
                            viewModel.updateViewType(TransactionViewType.ALL) 
                        })
                    }
                    if (filter.startDate != null || filter.endDate != null) {
                        add(FilterPill("Date Range") { viewModel.updateDateRange(null, null) })
                    }
                    if (filter.sortType != WalletSortType.NEWEST) {
                        add(FilterPill(filter.sortType.name.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }) { 
                            viewModel.updateSortType(WalletSortType.NEWEST) 
                        })
                    }
                    if (filter.query.isNotBlank()) {
                        add(FilterPill("\"${filter.query}\"") { viewModel.applyFilter(filter.copy(query = "")) })
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                // Active filter pills inside list for stable layout
                if (pills.isNotEmpty()) {
                    item(key = "filter_pills") {
                        AppFilterPills(
                            pills = pills,
                            onClearAll = { viewModel.clearFilters() },
                            modifier = Modifier.padding(vertical = spacing.xs)
                        )
                    }
                }

                items(
                    count = transactions.itemCount,
                    key = { index ->
                        when (val item = transactions.peek(index)) {
                            is TransactionUiModel.TransactionItem -> item.transaction.id
                            null -> "placeholder_$index"
                            else -> "extra_$index"
                        }
                    },
                    contentType = { index ->
                        when (transactions.peek(index)) {
                            is TransactionUiModel.TransactionItem -> "transaction_item"
                            null -> "placeholder_item"
                            else -> "other"
                        }
                    }
                ) { index ->
                    when (val item = transactions[index]) {
                        is TransactionUiModel.TransactionItem -> {
                            val txn = item.transaction
                            AppTransactionItem(
                                category = txn.category,
                                amount = txn.amount.formatToBDT(),
                                timestamp = txn.date,
                                type = txn.type,
                                note = txn.note.ifBlank { null },
                                onClick = { selectedTransaction = txn },
                                modifier = Modifier
                            )
                        }
                        null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .background(colors.surface, shape = RoundedCornerShape(NexTheme.radius.md))
                            )
                        }
                        else -> {}
                    }
                }

                // Infinite Scroll Loading State (Append)
                when (transactions.loadState.append) {
                    is LoadState.Loading -> item(key = "append_loading", contentType = "loading") {
                        Box(Modifier.fillMaxWidth().padding(spacing.lg), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = colors.primary, strokeWidth = 2.dp)
                        }
                    }
                    else -> {}
                }

                // First-load / Refresh Loading Indicator
                when (transactions.loadState.refresh) {
                    is LoadState.Loading -> {
                        if (transactions.itemCount == 0) {
                            item(key = "refresh_loading", contentType = "loading") {
                                Box(Modifier.fillMaxWidth().padding(spacing.huge), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(24.dp), color = colors.primary, strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                    else -> {}
                }

                // Empty State Handler
                if (transactions.itemCount == 0 && transactions.loadState.refresh is LoadState.NotLoading) {
                    item(key = "empty_state", contentType = "empty") {
                        Box(Modifier.fillMaxWidth().padding(spacing.huge), contentAlignment = Alignment.Center) {
                            Text("No transactions", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                    }
                }
            }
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
