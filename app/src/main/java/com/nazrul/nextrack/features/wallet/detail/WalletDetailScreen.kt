package com.nazrul.nextrack.features.wallet.detail

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.TransactionDetailModal
import com.nazrul.nextrack.features.wallet.components.*
import com.nazrul.nextrack.features.wallet.data.*
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailScreen(
    onBackClick: () -> Unit,
    viewModel: WalletDetailViewModel = hiltViewModel()
) {
    val wallet by viewModel.wallet.collectAsState()
    val transactions = viewModel.transactions.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsState()
    val analytics by viewModel.analytics.collectAsState()
    val collapsedHeaders by viewModel.collapsedHeaders.collectAsState()
    
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val locale = Locale.getDefault()

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp ->
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        cal.set(Calendar.HOUR_OF_DAY, 0)
                        cal.set(Calendar.MINUTE, 0)
                        cal.set(Calendar.SECOND, 0)
                        val start = cal.timeInMillis
                        cal.set(Calendar.HOUR_OF_DAY, 23)
                        cal.set(Calendar.MINUTE, 59)
                        cal.set(Calendar.SECOND, 59)
                        val end = cal.timeInMillis
                        
                        val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", locale)
                        viewModel.updateDateRange(DateRange(start, end, dateFormat.format(start)))
                    }
                    showDatePicker = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDateRangePicker) {
        val dateRangePickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val start = dateRangePickerState.selectedStartDateMillis
                    val end = dateRangePickerState.selectedEndDateMillis
                    if (start != null && end != null) {
                        val calStart = Calendar.getInstance().apply { timeInMillis = start }
                        calStart.set(Calendar.HOUR_OF_DAY, 0)
                        calStart.set(Calendar.MINUTE, 0)
                        calStart.set(Calendar.SECOND, 0)
                        
                        val calEnd = Calendar.getInstance().apply { timeInMillis = end }
                        calEnd.set(Calendar.HOUR_OF_DAY, 23)
                        calEnd.set(Calendar.MINUTE, 59)
                        calEnd.set(Calendar.SECOND, 59)
                        
                        val dateFormat = java.text.SimpleDateFormat("MMM d", locale)
                        val yearFormat = java.text.SimpleDateFormat("yyyy", locale)
                        val rangeLabel = "${dateFormat.format(calStart.time)} - ${dateFormat.format(calEnd.time)}, ${yearFormat.format(calEnd.time)}"
                        
                        viewModel.updateDateRange(DateRange(calStart.timeInMillis, calEnd.timeInMillis, rangeLabel))
                    }
                    showDateRangePicker = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = dateRangePickerState,
                modifier = Modifier.weight(1f).padding(16.dp),
                title = { Text("Select Range", modifier = Modifier.padding(16.dp)) },
                showModeToggle = false
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = wallet?.name ?: "Wallet Details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (wallet != null) {
                            val formattedBalance = remember(wallet!!.balance) {
                                String.format(locale, "%,.0f", wallet!!.balance)
                            }
                            Text(
                                text = "৳$formattedBalance",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(colors.surface)
                    ) {
                        if (wallet?.isRemovable == true) {
                            DropdownMenuItem(
                                text = { Text("Delete Wallet", color = colors.error) },
                                onClick = { 
                                    showMenu = false
                                    showDeleteDialog = true 
                                },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = colors.error) }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background.copy(alpha = 0.8f),
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary
                )
            )
        },
        containerColor = colors.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            WalletTimeline(
                transactions = transactions,
                onTransactionClick = { selectedTransaction = it },
                modifier = Modifier.fillMaxSize(),
                collapsedHeaders = collapsedHeaders,
                onHeaderClick = viewModel::toggleHeaderCollapse
            ) {
                Column {
                    Spacer(Modifier.height(spacing.md))
                    
                    // Floating Analytics Card
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        FloatingAnalyticsCard(
                            analytics = analytics,
                            modifier = Modifier.padding(bottom = spacing.lg)
                        )
                    }

                    // Redesigned Filter Bar
                    WalletFilterBar(
                        selectedDateRange = filter.dateRange,
                        onDateRangeClick = { showDateRangePicker = true },
                        onFilterClick = { showFilterSheet = true },
                        onSortClick = { showFilterSheet = true }
                    )
                    
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                }
            }
        }

        if (showFilterSheet) {
            FilterBottomSheet(
                selectedType = filter.viewType,
                selectedSort = filter.sortType,
                onTypeSelect = viewModel::updateViewType,
                onSortSelect = viewModel::updateSortType,
                onDismiss = { showFilterSheet = false }
            )
        }

        selectedTransaction?.let { transaction ->
            TransactionDetailModal(
                transaction = transaction,
                onDismiss = { selectedTransaction = null }
            )
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Wallet") },
                text = { Text("Are you sure you want to delete this wallet? This will also delete all associated transactions.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            wallet?.let { viewModel.deleteWallet(it) }
                            showDeleteDialog = false
                            onBackClick()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.error)
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel")
                    }
                },
                containerColor = colors.surface,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary
            )
        }
    }
}
