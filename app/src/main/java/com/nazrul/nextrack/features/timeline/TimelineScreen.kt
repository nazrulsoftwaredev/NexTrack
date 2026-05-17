package com.nazrul.nextrack.features.timeline

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onOpenWorkLog: (Long) -> Unit = {},
    onOpenTransaction: (Long) -> Unit = {},
    onOpenDue: (Long) -> Unit = {},
    viewModel: TimelineViewModel = hiltViewModel()
) {
    val pagedEntries = viewModel.pagedEntries.collectAsLazyPagingItems()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val startDate by viewModel.startDate.collectAsState()
    val endDate by viewModel.endDate.collectAsState()
    val daysWithData by viewModel.daysWithData.collectAsState()

    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }
    val colors = NexTheme.colors

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pagedEntries.loadState.refresh) {
        if (pagedEntries.loadState.refresh is androidx.paging.LoadState.NotLoading && !showContent) {
            delay(50)
            showContent = true
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Layered radial glow background matching Dashboard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E3A8A).copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        radius = 600f
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            StaggeredEntrance(visible = showContent, index = 0) {
                TimelineFilterRow(
                    selectedFilter = selectedFilter,
                    onFilterSelected = viewModel::setFilter
                )
            }

            if (showFromDatePicker) {
                val datePickerState = rememberDatePickerState(initialSelectedDateMillis = startDate ?: System.currentTimeMillis())
                DatePickerDialog(
                    onDismissRequest = { showFromDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.setStartDate(datePickerState.selectedDateMillis)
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
                val datePickerState = rememberDatePickerState(initialSelectedDateMillis = endDate ?: System.currentTimeMillis())
                DatePickerDialog(
                    onDismissRequest = { showToDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.setEndDate(datePickerState.selectedDateMillis)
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

            if (pagedEntries.itemCount == 0 && pagedEntries.loadState.refresh is androidx.paging.LoadState.Loading) {
                TimelineSkeleton()
            } else if (pagedEntries.itemCount == 0) {
                EmptyTimelineState()
            } else {
                StaggeredEntrance(visible = showContent, index = 2) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        var lastDateGroup: String? = null
                        for (index in 0 until pagedEntries.itemCount) {
                            val entry = pagedEntries[index] ?: continue
                            val dateGroup = entry.timestamp.toDateGroup()
                            if (dateGroup != lastDateGroup) {
                                lastDateGroup = dateGroup
                                item(key = "header_$dateGroup") {
                                    DateGroupHeader(dateGroup)
                                }
                            }
                            item(key = "entry_${entry.id}") {
                                val nextEntry = if (index + 1 < pagedEntries.itemCount) pagedEntries.peek(index + 1) else null
                                val isLastInGroup = nextEntry == null || nextEntry.timestamp.toDateGroup() != dateGroup
                                ActivityRow(
                                    entry = entry,
                                    isLastInGroup = isLastInGroup,
                                    onClick = {
                                        when (entry.type) {
                                            "WORK" -> entry.linkedId?.let { onOpenWorkLog(it) }
                                            "TRANSACTION" -> entry.linkedId?.let { onOpenTransaction(it) }
                                            "DUE" -> entry.linkedId?.let { onOpenDue(it) }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom date range bar
        androidx.compose.material3.Surface(
            modifier = Modifier.align(Alignment.BottomCenter),
            color = Neutral850,
            tonalElevation = 4.dp
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).padding(bottom = 70.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shortDateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
                OutlinedButton(
                    onClick = { showFromDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Neutral300),
                    border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = androidx.compose.ui.graphics.SolidColor(Neutral600))
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(startDate?.let { shortDateFormat.format(Date(it)) } ?: "From", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showToDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Neutral300),
                    border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = androidx.compose.ui.graphics.SolidColor(Neutral600))
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(endDate?.let { shortDateFormat.format(Date(it)) } ?: "To", fontSize = 12.sp)
                }
                if (startDate != null || endDate != null) {
                    IconButton(onClick = { viewModel.clearDateRange() }, Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, "Clear", tint = Neutral400, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineFilterRow(
    selectedFilter: TimelineFilter,
    onFilterSelected: (TimelineFilter) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    LazyColumn(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.xs),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                TimelineFilter.entries.forEach { filter ->
                    val isSelected = filter == selectedFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { onFilterSelected(filter) },
                        label = {
                            Text(
                                filter.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primary,
                            selectedLabelColor = colors.background,
                            containerColor = colors.surfaceVariant.copy(alpha = 0.3f),
                            labelColor = colors.textSecondary
                        ),
                        border = null,
                        shape = RoundedCornerShape(NexTheme.radius.sm)
                    )
                }
            }
        }
    }
}

@Composable
fun ActivityRow(
    entry: TimelineEntry,
    isLastInGroup: Boolean,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val (icon, tint) = when (entry.type) {
        "TRANSACTION" -> {
            if (entry.title.contains("Income", ignoreCase = true))
                Icons.Rounded.ArrowUpward to Success400
            else
                Icons.Rounded.ArrowDownward to Error500
        }
        "WORK" -> Icons.Rounded.WorkOutline to colors.primary
        "DUE" -> Icons.Rounded.AccessTime to Warning400
        "TRANSFER" -> Icons.Rounded.SwapHoriz to colors.primary
        else -> Icons.Rounded.Circle to colors.textMuted
    }

    val amount = remember(entry.content) {
        val match = Regex("৳[\\d,.]+").find(entry.content)
        match?.value
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.screenPadding),
        verticalAlignment = Alignment.Top
    ) {
        // Timeline connector
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(tint.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (!isLastInGroup) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(32.dp)
                        .background(colors.textMuted.copy(alpha = 0.05f))
                )
            }
        }

        Spacer(modifier = Modifier.width(spacing.lg))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = spacing.xxl)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (entry.type == "TRANSACTION") entry.title.substringAfter(": ").trim() else entry.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    val subtitle = if (entry.type == "TRANSACTION") {
                        val note = entry.content.substringBefore(" [TxnID").let {
                            it.substringAfter(" - ").takeIf { part -> part != it } ?: ""
                        }
                        if (note.isNotBlank()) "$note • ${entry.timestamp.toTimeStr()}"
                        else entry.timestamp.toTimeStr()
                    } else {
                        "${entry.type.lowercase().replaceFirstChar { it.uppercase() }} • ${entry.timestamp.toTimeStr()}"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                }

                if (amount != null) {
                    val isIncome = tint == Success400
                    Text(
                        text = (if (isIncome) "+" else "-") + amount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = if (isIncome) Success400 else Error500
                    )
                }
            }
            
            if (entry.content.isNotBlank() && entry.type != "TRANSACTION") {
                 Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = spacing.xs),
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun DateGroupHeader(title: String) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    Text(
        text = title.uppercase(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.screenPadding, end = spacing.screenPadding, top = spacing.xxl, bottom = spacing.lg),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        color = colors.textMuted,
        letterSpacing = 1.sp
    )
}

@Composable
fun TimelineSkeleton() {
    val spacing = NexTheme.spacing
    Column(modifier = Modifier.padding(horizontal = spacing.screenPadding)) {
        repeat(8) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonLoader(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(NexTheme.radius.xl)
                )
                Spacer(modifier = Modifier.width(spacing.lg))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonLoader(modifier = Modifier.width(120.dp).height(16.dp))
                    Spacer(modifier = Modifier.height(spacing.sm))
                    SkeletonLoader(modifier = Modifier.width(80.dp).height(12.dp))
                }
            }
        }
    }
}

@Composable
fun EmptyTimelineState() {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = colors.surfaceVariant
        )
        Spacer(modifier = Modifier.height(spacing.xxl))
        Text(
            "No activity yet",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary
        )
        Text(
            "Transactions, dues, transfers, and work logs will appear here.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

// Helpers
fun Long.toTimeStr(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(this))
}

fun Long.toDateGroup(): String {
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val time = Calendar.getInstance().apply { timeInMillis = this@toDateGroup }

    return when {
        isSameDay(today, time) -> "Today"
        isSameDay(yesterday, time) -> "Yesterday"
        else -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(this))
    }
}

private fun isSameDay(c1: Calendar, c2: Calendar): Boolean {
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
