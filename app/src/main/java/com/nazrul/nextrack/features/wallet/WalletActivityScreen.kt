package com.nazrul.nextrack.features.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletActivityScreen(
    onBack: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    val pagedTransactions = viewModel.transactions.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsState()

    var selectedTransaction by remember { mutableStateOf<com.nazrul.nextrack.core.domain.model.Transaction?>(null) }

    var selectedType by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pickingStart by remember { mutableStateOf(true) }
    val fullDateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val shortDateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    val typeFilters = listOf("All" to null, "Income" to "Income", "Expense" to "Expense", "Transfer" to "Transfer")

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
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = datePickerState) }
    }

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            TopAppBar(
                title = { Text("All Activity", fontWeight = FontWeight.Bold, color = Neutral100) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Neutral100) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            // Date range selector at bottom
            Surface(color = Neutral850, tonalElevation = 4.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { pickingStart = true; showDatePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Neutral300),
                        border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = androidx.compose.ui.graphics.SolidColor(Neutral600))
                    ) {
                        Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(filter.startDate?.let { shortDateFormat.format(Date(it)) } ?: "From", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { pickingStart = false; showDatePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Neutral300),
                        border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = androidx.compose.ui.graphics.SolidColor(Neutral600))
                    ) {
                        Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(filter.endDate?.let { shortDateFormat.format(Date(it)) } ?: "To", fontSize = 12.sp)
                    }
                    if (filter.startDate != null || filter.endDate != null) {
                        IconButton(onClick = { viewModel.setDateRange(null, null) }, Modifier.size(36.dp)) {
                            Icon(Icons.Default.Close, "Clear", tint = Neutral400, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Type filter chips
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        label = { Text(label, fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Primary500,
                            selectedLabelColor = Color.White,
                            containerColor = Neutral750,
                            labelColor = Neutral300
                        ),
                        border = null
                    )
                }
            }

            // Transaction list with paging
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    count = pagedTransactions.itemCount,
                    key = pagedTransactions.itemKey { it.id }
                ) { index ->
                    val transaction = pagedTransactions[index] ?: return@items
                    val isIncome = transaction.type == "Income"
                    val isTransfer = transaction.type == "Transfer" || transaction.category.contains("Transfer", true)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Neutral800, RoundedCornerShape(12.dp))
                            .clickable { selectedTransaction = transaction }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(38.dp).background(
                                when {
                                    isTransfer -> Primary500.copy(alpha = 0.15f)
                                    isIncome -> Success500.copy(alpha = 0.15f)
                                    else -> Error500.copy(alpha = 0.15f)
                                }, RoundedCornerShape(10.dp)
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when {
                                    isTransfer -> Icons.Default.SwapHoriz
                                    isIncome -> Icons.Default.ArrowDownward
                                    else -> Icons.Default.ArrowUpward
                                },
                                null,
                                tint = when {
                                    isTransfer -> Primary500
                                    isIncome -> Success500
                                    else -> Error500
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                transaction.category.ifBlank { transaction.type },
                                color = Neutral100, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1
                            )
                            Text(
                                fullDateFormat.format(Date(transaction.date)),
                                color = Neutral500, fontSize = 11.sp
                            )
                        }

                        Text(
                            "${if (isIncome) "+" else "-"}${transaction.amount.formatToBDT()}",
                            color = if (isIncome) Success400 else if (isTransfer) Primary400 else Error400,
                            fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                    }
                }

                // Loading states
                when (pagedTransactions.loadState.append) {
                    is LoadState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = Primary500, strokeWidth = 2.dp)
                        }
                    }
                    else -> {}
                }

                when (pagedTransactions.loadState.refresh) {
                    is LoadState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Primary500)
                        }
                    }
                    else -> {}
                }

                if (pagedTransactions.itemCount == 0 && pagedTransactions.loadState.refresh is LoadState.NotLoading) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Receipt, null, tint = Neutral500, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("No transactions found", color = Neutral400, fontSize = 15.sp)
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    selectedTransaction?.let { txn ->
        com.nazrul.nextrack.features.common.TransactionDetailModal(
            transaction = txn,
            onDismiss = { selectedTransaction = null }
        )
    }
}
