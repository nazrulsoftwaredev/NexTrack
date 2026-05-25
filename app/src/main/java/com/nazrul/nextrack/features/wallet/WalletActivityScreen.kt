package com.nazrul.nextrack.features.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import androidx.paging.compose.itemContentType
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.items.AppTransactionItem
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.wallet.data.WalletFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletActivityScreen(
    onBack: () -> Unit, viewModel: WalletViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val pagedTransactions = viewModel.transactions.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    // Production Optimization: Track filter history to identify genuine filter switches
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
    LaunchedEffect(pagedTransactions.loadState.refresh) {
        if (pagedTransactions.loadState.refresh is LoadState.Loading) {
            isRefreshing = true
        }
        if (pagedTransactions.loadState.refresh is LoadState.NotLoading && isRefreshing && pendingScrollToTop) {
            listState.scrollToItem(0)
            pendingScrollToTop = false
            isRefreshing = false
        }
    }

    var selectedTransaction by remember {
        mutableStateOf<com.nazrul.nextrack.core.domain.model.Transaction?>(
            null
        )
    }

    var selectedType by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pickingStart by remember { mutableStateOf(true) }
    val shortDateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    val typeFilters = listOf(
        "All" to null,
        "Income" to "Income",
        "Expense" to "Expense",
        "Transfer" to "Transfer"
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (pickingStart) viewModel.setDateRange(millis, filter.endDate)
                    else viewModel.setDateRange(filter.startDate, millis)
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDatePicker = false
                }) { Text("Cancel") }
            }) { DatePicker(state = datePickerState) }
    }

    NexTrackScaffold(topBar = {
        AppTopBar(
            title = "All Activity",
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.textPrimary)
                }
            },
        )
    }, bottomBar = {
        Surface(color = colors.surfaceVariant, tonalElevation = NexTheme.elevation.sm) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { pickingStart = true; showDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(radius.md),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                    border = ButtonDefaults.outlinedButtonBorder(true)
                        .copy(brush = SolidColor(colors.border))
                ) {
                    Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(spacing.xs))
                    Text(filter.startDate?.let { shortDateFormat.format(Date(it)) } ?: "From",
                        style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { pickingStart = false; showDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(radius.md),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                    border = ButtonDefaults.outlinedButtonBorder(true)
                        .copy(brush = SolidColor(colors.border))
                ) {
                    Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(spacing.xs))
                    Text(filter.endDate?.let { shortDateFormat.format(Date(it)) } ?: "To",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (filter.startDate != null || filter.endDate != null) {
                    IconButton(
                        onClick = { viewModel.setDateRange(null, null) },
                        Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            "Clear",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }) { padding ->
        Column(Modifier
            .fillMaxSize()
            .padding(padding)) {

            // Transaction list with paging
            LazyColumn(
                modifier = Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                // Type filter chips inside list for stable layout
                item(key = "type_filters") {
                    LazyRow(
                        modifier = Modifier.padding(vertical = spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        items(typeFilters.size) { idx ->
                            val (label, type) = typeFilters[idx]
                            val isSelected = selectedType == type
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedType = type
                                    viewModel.setTypeFilter(if (type != null) setOf(type) else emptySet())
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary,
                                    selectedLabelColor = Color.White,
                                    containerColor = colors.surfaceVariant,
                                    labelColor = colors.textSecondary
                                ),
                                border = null
                            )
                        }
                    }
                }

                items(
                    count = pagedTransactions.itemCount,
                    key = pagedTransactions.itemKey { it.id },
                    contentType = pagedTransactions.itemContentType { "transaction_item" }
                ) { index ->
                    val transaction = pagedTransactions[index]
                    if (transaction != null) {
                        AppTransactionItem(
                            category = transaction.category.ifBlank { transaction.type },
                            amount = transaction.amount.formatToBDT(),
                            timestamp = transaction.date,
                            type = transaction.type,
                            note = transaction.note.ifBlank { null },
                            onClick = { selectedTransaction = transaction },
                            modifier = Modifier
                        )
                    } else {
                        // Placeholder
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .background(colors.surface, shape = RoundedCornerShape(radius.md))
                        )
                    }
                }

                // Loading states
                when (pagedTransactions.loadState.append) {
                    is LoadState.Loading -> item(key = "append_loading", contentType = "loading") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(spacing.lg),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                Modifier.size(24.dp),
                                color = colors.primary,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    else -> {}
                }

                when (pagedTransactions.loadState.refresh) {
                    is LoadState.Loading -> {
                        if (pagedTransactions.itemCount == 0) {
                            item(key = "refresh_loading", contentType = "loading") {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(spacing.huge),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = colors.primary)
                                }
                            }
                        }
                    }

                    else -> {}
                }

                if (pagedTransactions.itemCount == 0 && pagedTransactions.loadState.refresh is LoadState.NotLoading) {
                    item(key = "empty_state", contentType = "empty") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(spacing.huge),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Receipt,
                                null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(spacing.md))
                            Text(
                                "No transactions found",
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(spacing.lg)) }
            }
        }
    }

    selectedTransaction?.let { txn ->
        com.nazrul.nextrack.features.common.TransactionDetailModal(
            transaction = txn, onDismiss = { selectedTransaction = null })
    }
}
