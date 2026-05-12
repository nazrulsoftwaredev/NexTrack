package com.nazrul.nextrack.features.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TimelineScreen(
    onOpenWorkLog: (Long) -> Unit = {},
    onOpenTransaction: (Long) -> Unit = {},
    onOpenDue: (Long) -> Unit = {},
    viewModel: TimelineViewModel = hiltViewModel()
) {
    val pagedEntries = viewModel.pagedEntries.collectAsLazyPagingItems()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val selectedDateRange by viewModel.selectedDateRange.collectAsState()
    val customDateMillis by viewModel.customDateMillis.collectAsState()
    val daysWithData by viewModel.daysWithData.collectAsState()

    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        DateRangeChipRow(
            selectedRange = selectedDateRange,
            customDateMillis = customDateMillis,
            onRangeSelected = viewModel::setDateRange,
            onPickCustomDate = { showDatePicker = true }
        )

        TimelineFilterRow(
            selectedFilter = selectedFilter,
            onFilterSelected = viewModel::setFilter
        )

        if (showDatePicker) {
            TimelineDatePickerDialog(
                initialSelectedDateMillis = customDateMillis ?: System.currentTimeMillis(),
                daysWithData = daysWithData,
                onDismiss = { showDatePicker = false },
                onDateSelected = { dateMillis ->
                    showDatePicker = false
                    viewModel.setCustomDate(dateMillis)
                }
            )
        }

        if (pagedEntries.itemCount == 0 && pagedEntries.loadState.refresh is androidx.paging.LoadState.Loading) {
            TimelineSkeleton()
        } else if (pagedEntries.itemCount == 0) {
            EmptyTimelineState()
        } else {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeChipRow(
    selectedRange: DateRange,
    customDateMillis: Long?,
    onRangeSelected: (DateRange) -> Unit,
    onPickCustomDate: () -> Unit
) {
    val ranges = listOf(
        DateRange.WEEK,
        DateRange.MONTH,
        DateRange.QUARTER,
        DateRange.YEAR,
        DateRange.ALL,
        DateRange.CUSTOM
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = NexTheme.spacing.xxl, vertical = NexTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
    ) {
        items(ranges) { range ->
            val isSelected = range == selectedRange
            val label = when (range) {
                DateRange.WEEK -> "7D"
                DateRange.MONTH -> "30D"
                DateRange.QUARTER -> "90D"
                DateRange.YEAR -> "1Y"
                DateRange.ALL -> "ALL"
                DateRange.CUSTOM -> customDateMillis?.let { formatChipDate(it) } ?: "DATE"
            }
            FilterChip(
                selected = isSelected,
                onClick = {
                    if (range == DateRange.CUSTOM) onPickCustomDate() else onRangeSelected(range)
                },
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary500,
                    selectedLabelColor = Neutral950,
                    containerColor = Neutral750.copy(alpha = 0.5f),
                    labelColor = Neutral100.copy(alpha = 0.6f)
                ),
                border = null,
                shape = RoundedCornerShape(NexTheme.radius.sm)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineFilterRow(
    selectedFilter: TimelineFilter,
    onFilterSelected: (TimelineFilter) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = NexTheme.spacing.xxl, vertical = NexTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
    ) {
        items(TimelineFilter.entries.toTypedArray()) { filter ->
            val isSelected = filter == selectedFilter
            FilterChip(
                selected = isSelected,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        filter.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary500,
                    selectedLabelColor = Neutral950,
                    containerColor = Neutral750.copy(alpha = 0.5f),
                    labelColor = Neutral100.copy(alpha = 0.6f)
                ),
                border = null,
                shape = RoundedCornerShape(NexTheme.radius.sm)
            )
        }
    }
}

@Composable
private fun TimelineDatePickerDialog(
    initialSelectedDateMillis: Long,
    daysWithData: Set<Int>,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var shownMonth by remember { mutableStateOf(monthAnchor(initialSelectedDateMillis)) }
    var selectedDateMillis by remember { mutableStateOf(initialSelectedDateMillis) }

    val monthLabel = remember(shownMonth.timeInMillis) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(shownMonth.time)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select date",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { shownMonth = shownMonth.shiftMonth(-1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                    }
                    IconButton(onClick = { shownMonth = shownMonth.shiftMonth(1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = colors.textPrimary)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )

                Row(Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }

                TimelineMonthGrid(
                    month = shownMonth,
                    selectedDateMillis = selectedDateMillis,
                    daysWithData = daysWithData,
                    onDayClick = { millis -> selectedDateMillis = millis }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = colors.primary)
                    Text("Selected", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.width(12.dp))
                    LegendDot(color = colors.success)
                    Text("Has history", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(selectedDateMillis) }) {
                Text("Apply", color = colors.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textMuted)
            }
        }
    )
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color.copy(alpha = 0.9f), CircleShape)
    )
}

@Composable
private fun TimelineMonthGrid(
    month: Calendar,
    selectedDateMillis: Long,
    daysWithData: Set<Int>,
    onDayClick: (Long) -> Unit
) {
    val days = remember(month.timeInMillis) { buildMonthCells(month) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.height(280.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false
    ) {
        items(days) { cell ->
            if (cell == null) {
                Spacer(modifier = Modifier.aspectRatio(1f))
            } else {
                val isSelected = isSameDayMillis(cell, selectedDateMillis)
                val hasData = daysWithData.contains(dayKey(cell))
                TimelineDayCell(
                    day = dayOfMonth(cell),
                    isSelected = isSelected,
                    hasData = hasData,
                    onClick = { onDayClick(cell) }
                )
            }
        }
    }
}

@Composable
private fun TimelineDayCell(
    day: Int,
    isSelected: Boolean,
    hasData: Boolean,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val container = when {
        isSelected -> colors.primary
        hasData -> colors.success.copy(alpha = 0.18f)
        else -> colors.surfaceVariant
    }
    val content = when {
        isSelected -> colors.background
        hasData -> colors.success
        else -> colors.textMuted
    }
    val border = when {
        isSelected -> Color.Transparent
        hasData -> colors.success.copy(alpha = 0.25f)
        else -> Color.Transparent
    }

    Surface(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = androidx.compose.foundation.BorderStroke(1.dp, border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected || hasData) FontWeight.Bold else FontWeight.Medium,
                color = content
            )
        }
    }
}

private fun formatChipDate(millis: Long): String {
    return SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(millis))
}

private fun monthAnchor(millis: Long): Calendar {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}

private fun Calendar.shiftMonth(delta: Int): Calendar {
    return (clone() as Calendar).apply { add(Calendar.MONTH, delta) }
}

private fun buildMonthCells(month: Calendar): List<Long?> {
    val cal = (month.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1..7, Sunday=1
    val leadingBlanks = firstDayOfWeek - Calendar.SUNDAY // 0..6
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val out = ArrayList<Long?>(42)
    repeat(leadingBlanks) { out.add(null) }
    for (d in 1..daysInMonth) {
        cal.set(Calendar.DAY_OF_MONTH, d)
        out.add(cal.timeInMillis)
    }
    while (out.size % 7 != 0) out.add(null)
    return out
}

private fun isSameDayMillis(a: Long, b: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = a }
    val c2 = Calendar.getInstance().apply { timeInMillis = b }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

private fun dayKey(millis: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return (y * 10000) + (m * 100) + d
}

private fun dayOfMonth(millis: Long): Int {
    return Calendar.getInstance().run {
        timeInMillis = millis
        get(Calendar.DAY_OF_MONTH)
    }
}

@Composable
fun ActivityRow(
    entry: TimelineEntry,
    isLastInGroup: Boolean,
    onClick: () -> Unit
) {
    val (icon, tint) = when (entry.type) {
        "TRANSACTION" -> {
            if (entry.title.contains("Income", ignoreCase = true))
                Icons.Rounded.ArrowUpward to Success400
            else
                Icons.Rounded.ArrowDownward to Error500
        }
        "WORK" -> Icons.Rounded.WorkOutline to Primary500
        "DUE" -> Icons.Rounded.AccessTime to Warning400
        "TRANSFER" -> Icons.Rounded.SwapHoriz to Primary500
        else -> Icons.Rounded.Circle to Neutral100.copy(alpha = 0.4f)
    }

    val amount = remember(entry.content) {
        val match = Regex("৳[\\d,.]+").find(entry.content)
        match?.value
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = NexTheme.spacing.xxl),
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
                        .background(Neutral100.copy(alpha = 0.05f))
                )
            }
        }

        Spacer(modifier = Modifier.width(NexTheme.spacing.lg))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = NexTheme.spacing.xxl)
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
                        color = Neutral100,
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
                        color = Neutral100.copy(alpha = 0.4f)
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
                    color = Neutral100.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = NexTheme.spacing.xs),
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun DateGroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = NexTheme.spacing.xxl, end = NexTheme.spacing.xxl, top = NexTheme.spacing.xxl, bottom = NexTheme.spacing.lg),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        color = Neutral100.copy(alpha = 0.4f),
        letterSpacing = 1.sp
    )
}

@Composable
fun TimelineSkeleton() {
    Column(modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl)) {
        repeat(8) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = NexTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonLoader(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(NexTheme.radius.xl)
                )
                Spacer(modifier = Modifier.width(NexTheme.spacing.lg))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonLoader(modifier = Modifier.width(120.dp).height(16.dp))
                    Spacer(modifier = Modifier.height(NexTheme.spacing.sm))
                    SkeletonLoader(modifier = Modifier.width(80.dp).height(12.dp))
                }
            }
        }
    }
}

@Composable
fun EmptyTimelineState() {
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
            tint = Neutral100.copy(alpha = 0.1f)
        )
        Spacer(modifier = Modifier.height(NexTheme.spacing.xxl))
        Text(
            "No activity yet",
            style = MaterialTheme.typography.titleMedium,
            color = Neutral100.copy(alpha = 0.6f)
        )
        Text(
            "Transactions, dues, transfers, and work logs will appear here.",
            style = MaterialTheme.typography.bodySmall,
            color = Neutral100.copy(alpha = 0.4f),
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
