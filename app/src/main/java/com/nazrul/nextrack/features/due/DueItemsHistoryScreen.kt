package com.nazrul.nextrack.features.due

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.DateRangePickerRow
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import androidx.compose.foundation.ExperimentalFoundationApi
import com.nazrul.nextrack.core.ui.components.LongPressActionSheet
import com.nazrul.nextrack.core.ui.components.LongPressAction
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import androidx.compose.material.icons.filled.Delete
import com.nazrul.nextrack.features.common.DueItemDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueItemsHistoryScreen(
    onBack: () -> Unit,
    viewModel: DueDetailsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val due by viewModel.due.collectAsStateWithLifecycle()
    var fromDate by remember { mutableStateOf<Long?>(null) }
    var toDate by remember { mutableStateOf<Long?>(null) }
    var selectedItemForDetails by remember { mutableStateOf<DueItem?>(null) }
    var itemForActions by remember { mutableStateOf<DueItem?>(null) }
    var itemToDelete by remember { mutableStateOf<DueItem?>(null) }
    
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Item History",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (fromDate != null || toDate != null) {
                        IconButton(onClick = { 
                            fromDate = null
                            toDate = null
                        }) {
                            Icon(Icons.Default.Close, "Clear Filter", tint = colors.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        due?.let { d ->
            val accentColor = if (d.type == DueType.Receivable) colors.success else colors.warning
            
            val filteredItems = d.items.filter { item ->
                val afterFrom = fromDate?.let { item.addedAt >= it } ?: true
                val beforeTo = toDate?.let { 
                    val cal = Calendar.getInstance().apply { 
                        timeInMillis = it
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                    }
                    item.addedAt <= cal.timeInMillis 
                } ?: true
                afterFrom && beforeTo
            }.sortedByDescending { it.addedAt }

            val groupedItems = filteredItems.groupBy { item ->
                val cal = Calendar.getInstance().apply { timeInMillis = item.addedAt }
                SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                DateRangePickerRow(
                    startDate = fromDate,
                    endDate = toDate,
                    onStartDateClick = { showFromDatePicker = true },
                    onEndDateClick = { showToDatePicker = true }
                )

                LazyColumn(
                    contentPadding = PaddingValues(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg)
                ) {
                    groupedItems.forEach { (month, items) ->
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                Text(
                                    month,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary
                                )
                                Box(
                                    modifier = Modifier
                                        .height(1.dp)
                                        .weight(1f)
                                        .background(colors.surface)
                                )
                                Text(
                                    items.sumOf { it.totalPrice }.formatToBDT(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        items(items, key = { it.id }) { item ->
                            DueItemCard(
                                item = item,
                                accentColor = accentColor,
                                onClick = { selectedItemForDetails = item },
                                onLongClick = { itemForActions = item }
                            )
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillParentMaxSize()
                                    .padding(bottom = 100.dp), 
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.DateRange, null, tint = colors.border, modifier = Modifier.size(spacing.huge))
                                    Spacer(Modifier.height(spacing.lg))
                                    Text("No items in this range", color = colors.textMuted)
                                    if (fromDate != null || toDate != null) {
                                        TextButton(onClick = { fromDate = null; toDate = null }) {
                                            Text("Clear Filters", color = colors.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFromDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = fromDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    fromDate = datePickerState.selectedDateMillis
                    showFromDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showFromDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showToDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = toDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showToDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    toDate = datePickerState.selectedDateMillis
                    showToDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showToDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (selectedItemForDetails != null) DueItemDetailModal(item = selectedItemForDetails!!, onDismiss = { selectedItemForDetails = null })

    itemForActions?.let { item ->
        LongPressActionSheet(
            title = item.name,
            subtitle = "Item Options",
            actions = listOf(
                LongPressAction(
                    label = "Delete Item",
                    icon = Icons.Default.Delete,
                    destructive = true,
                    onClick = {
                        itemToDelete = item
                        itemForActions = null
                    }
                )
            ),
            onDismiss = { itemForActions = null }
        )
    }

    itemToDelete?.let { item ->
        DeleteConfirmDialog(
            title = "Delete Item?",
            message = "Are you sure you want to delete '${item.name}'? This cannot be undone.",
            onConfirm = {
                viewModel.deleteItem(item)
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }
}
