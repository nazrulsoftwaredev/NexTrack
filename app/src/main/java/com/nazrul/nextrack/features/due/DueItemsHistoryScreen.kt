package com.nazrul.nextrack.features.due

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.DueItem
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.DueItemDetailModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueItemsHistoryScreen(
    onBack: () -> Unit,
    viewModel: DueDetailsViewModel = hiltViewModel()
) {
    val due by viewModel.due.collectAsState()
    var fromDate by remember { mutableStateOf<Long?>(null) }
    var toDate by remember { mutableStateOf<Long?>(null) }
    var selectedItemForDetails by remember { mutableStateOf<DueItem?>(null) }
    
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Neutral900,
        topBar = {
            AppTopBar(
                title = "Item History",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200)
                    }
                },
                actions = {
                    if (fromDate != null || toDate != null) {
                        IconButton(onClick = { 
                            fromDate = null
                            toDate = null
                        }) {
                            Icon(Icons.Default.Close, "Clear Filter", tint = Error400)
                        }
                    }
                }
            )
        }
    ) { padding ->
        due?.let { d ->
            val accentColor = if (d.type == DueType.Receivable) Success400 else Warning400
            
            val filteredItems = d.items.filter { item ->
                val afterFrom = fromDate?.let { item.addedAt >= it } ?: true
                val beforeTo = toDate?.let { 
                    // Set to end of day for To date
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
                // Date Range Picker Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateFilterChip(
                        label = "From",
                        date = fromDate,
                        onClick = { showFromDatePicker = true },
                        modifier = Modifier.weight(1f)
                    )
                    DateFilterChip(
                        label = "To",
                        date = toDate,
                        onClick = { showToDatePicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    groupedItems.forEach { (month, items) ->
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    month,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary400
                                )
                                Box(
                                    modifier = Modifier
                                        .height(1.dp)
                                        .weight(1f)
                                        .background(Neutral800)
                                )
                                Text(
                                    items.sumOf { it.totalPrice }.formatToBDT(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Neutral400
                                )
                            }
                        }

                        items(items, key = { it.id }) { item ->
                            DueItemCard(
                                item = item,
                                accentColor = accentColor,
                                onClick = { selectedItemForDetails = item }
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
                                    Icon(Icons.Default.DateRange, null, tint = Neutral700, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(16.dp))
                                    Text("No items in this range", color = Neutral500)
                                    if (fromDate != null || toDate != null) {
                                        TextButton(onClick = { fromDate = null; toDate = null }) {
                                            Text("Clear Filters", color = Primary400)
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
}

@Composable
fun DateFilterChip(
    label: String,
    date: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Neutral850,
        border = BorderStroke(1.dp, if (date != null) Primary400.copy(alpha = 0.5f) else Neutral800)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.CalendarToday, 
                null, 
                tint = if (date != null) Primary400 else Neutral500,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
                Text(
                    date?.let { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it)) } ?: "Select",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (date != null) Neutral100 else Neutral600
                )
            }
        }
    }
}
