package com.nazrul.nextrack.features.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.nazrul.nextrack.features.common.TransactionDetailModal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onOpenWorkLog: (Long) -> Unit = {},
    onOpenTransaction: (Long) -> Unit = {},
    onOpenDue: (Long) -> Unit = {},
    searchQuery: String = "",
    viewModel: TimelineViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val pagedEntries = viewModel.pagedEntries.collectAsLazyPagingItems()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    val scope = rememberCoroutineScope()
    var selectedTransaction by remember { mutableStateOf<com.nazrul.nextrack.core.domain.model.Transaction?>(null) }

    LaunchedEffect(searchQuery) { viewModel.setSearchQuery(searchQuery) }

    // Production Optimization: Track filter/search changes for synchronized scroll reset
    var previousSearch by remember { mutableStateOf(searchQuery) }
    var previousFilter by remember { mutableStateOf(selectedFilter) }
    var pendingScrollToTop by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery, selectedFilter, startDate, endDate) {
        if (previousSearch != searchQuery || previousFilter != selectedFilter) {
            pendingScrollToTop = true
        }
        previousSearch = searchQuery
        previousFilter = selectedFilter
    }

    // ✅ FIX: Wait for Paging to finish loading before resetting scroll
    var isRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(pagedEntries.loadState.refresh) {
        if (pagedEntries.loadState.refresh is LoadState.Loading) {
            isRefreshing = true
        }
        if (pagedEntries.loadState.refresh is LoadState.NotLoading && isRefreshing && pendingScrollToTop) {
            listState.scrollToItem(0)
            pendingScrollToTop = false
            isRefreshing = false
        }
    }

    var showFilterSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Filter pills data
            val pills = remember(selectedFilter, startDate, endDate) {
                buildList {
                    if (selectedFilter != TimelineFilter.ALL) add(
                        com.nazrul.nextrack.core.ui.components.FilterPill(
                            "Type: ${
                                selectedFilter.name.lowercase().replaceFirstChar { it.uppercase() }
                            }"
                        ) { viewModel.setFilter(TimelineFilter.ALL) })
                    if (startDate != null || endDate != null) add(
                        com.nazrul.nextrack.core.ui.components.FilterPill(
                            "Date filtered"
                        ) { viewModel.clearDateRange() })
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                // Filter button + pills inside list for stable layout
                item(key = "filter_header") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (pills.isNotEmpty()) {
                                com.nazrul.nextrack.core.ui.components.AppFilterPills(
                                    pills = pills,
                                    onClearAll = { viewModel.setFilter(TimelineFilter.ALL); viewModel.clearDateRange() })
                            }
                        }
                        com.nazrul.nextrack.core.ui.components.AppFilterButton(
                            onClick = { showFilterSheet = true },
                            isActive = selectedFilter != TimelineFilter.ALL || startDate != null
                        )
                    }
                }

                if (pagedEntries.itemCount == 0 && pagedEntries.loadState.refresh is LoadState.Loading) {
                    item { TimelineSkeleton() }
                } else if (pagedEntries.itemCount == 0 && pagedEntries.loadState.refresh is LoadState.NotLoading) {
                    item { EmptyTimelineState() }
                } else {
                    var lastDateGroup: String? = null
                    for (index in 0 until pagedEntries.itemCount) {
                        val entry = pagedEntries[index] ?: continue
                        val dateGroup = entry.timestamp.toDateGroup()
                        if (dateGroup != lastDateGroup) {
                            lastDateGroup = dateGroup
                            item(key = "header_$dateGroup", contentType = "header") {
                                DateGroupHeader(dateGroup)
                            }
                        }
                        item(
                            key = "entry_${entry.id}",
                            contentType = "activity_row"
                        ) {
                            val prevEntry = if (index > 0) pagedEntries.peek(index - 1) else null
                            val isFirstInGroup = prevEntry == null || prevEntry.timestamp.toDateGroup() != dateGroup
                            val nextEntry = if (index + 1 < pagedEntries.itemCount) pagedEntries.peek(index + 1) else null
                            val isLastInGroup = nextEntry == null || nextEntry.timestamp.toDateGroup() != dateGroup
                            ActivityRow(
                                entry = entry,
                                isFirstInGroup = isFirstInGroup,
                                isLastInGroup = isLastInGroup,
                                onClick = {
                                    when (entry.type) {
                                        "WORK" -> entry.linkedId?.let { onOpenWorkLog(it) }
                                        "TRANSACTION", "TRANSFER" -> entry.linkedId?.let { txId ->
                                            scope.launch {
                                                selectedTransaction = viewModel.getTransactionById(txId)
                                            }
                                        }
                                        "DUE" -> entry.linkedId?.let { onOpenDue(it) }
                                    }
                                })
                        }
                    }
                }
            }
        }

        // Filter sheet
        if (showFilterSheet) {
            TimelineFilterSheet(
                currentFilter = selectedFilter,
                currentStartDate = startDate,
                currentEndDate = endDate,
                onApply = { filter, start, end ->
                    viewModel.applyFilter(filter, start, end)
                },
                onDismiss = { showFilterSheet = false })
        }

        // Transaction details modal
        selectedTransaction?.let { txn ->
            TransactionDetailModal(
                transaction = txn,
                onDismiss = { selectedTransaction = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineFilterRow(
    selectedFilter: TimelineFilter, onFilterSelected: (TimelineFilter) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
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
                        shape = RoundedCornerShape(radius.sm)
                    )
                }
            }
        }
    }
}

@Composable
fun ActivityRow(
    entry: TimelineEntry,
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val (icon, tint) = when (entry.type) {
        "TRANSACTION" -> {
            if (entry.title.contains("Income", ignoreCase = true)) Icons.Rounded.ArrowUpward to colors.success
            else Icons.Rounded.ArrowDownward to colors.error
        }
        "WORK" -> Icons.Rounded.WorkOutline to colors.primary
        "DUE" -> Icons.Rounded.AccessTime to colors.warning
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
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.screenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Timeline connector
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(36.dp)
                .drawBehind {
                    val strokeWidth = 1.5.dp.toPx()
                    val color = colors.textMuted.copy(alpha = 0.15f)
                    val x = size.width / 2f

                    val topPadding = 8.dp.toPx() // spacing.sm
                    val iconRadius = 18.dp.toPx() // 36.dp / 2
                    val startY = if (isFirstInGroup) topPadding + iconRadius else 0f
                    val endY = if (isLastInGroup) topPadding + iconRadius else size.height

                    drawLine(
                        color = color,
                        start = Offset(x, startY),
                        end = Offset(x, endY),
                        strokeWidth = strokeWidth
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .padding(top = spacing.sm)
                    .size(36.dp)
                    .background(tint.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(spacing.sm))

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val smartTitle = remember(entry.title, entry.content) {
                    if (entry.type == "TRANSACTION") {
                        val category = entry.title.substringAfter(": ").trim()
                        val note = entry.content.substringBefore(" [TxnID").let {
                            it.substringAfter(" - ").takeIf { part -> part != it } ?: ""
                        }
                        if (note.isNotBlank()) "$category • $note" else category
                    } else {
                        entry.title
                    }
                }
                Text(
                    text = smartTitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = entry.timestamp.toDateTimeStr(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            amount?.let {
                Spacer(modifier = Modifier.width(spacing.md))
                val isIncome = tint == colors.success
                Text(
                    text = (if (isIncome) "+" else "-") + it,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isIncome) colors.success else colors.error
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
            .padding(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                top = spacing.xxl,
                bottom = spacing.lg
            ),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        color = colors.textMuted,
        letterSpacing = 1.sp
    )
}

@Composable
fun TimelineSkeleton() {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(modifier = Modifier.padding(horizontal = spacing.screenPadding)) {
        repeat(8) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonLoader(
                    modifier = Modifier.size(40.dp), shape = RoundedCornerShape(radius.xl)
                )
                Spacer(modifier = Modifier.width(spacing.lg))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonLoader(modifier = Modifier
                        .width(120.dp)
                        .height(spacing.lg))
                    Spacer(modifier = Modifier.height(spacing.sm))
                    SkeletonLoader(modifier = Modifier
                        .width(80.dp)
                        .height(spacing.md))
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
            .fillMaxWidth()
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
fun Long.toDateTimeStr(): String {
    val date = Date(this)
    val dayFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    return "${dayFormat.format(date)}, ${timeFormat.format(date)}"
}

fun Long.toDateGroup(): String {
    return SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date(this))
}
