package com.nazrul.nextrack.features.work

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.work.components.CompactProjectRow
import com.nazrul.nextrack.features.work.components.SmartChips
import com.nazrul.nextrack.features.work.components.UpcomingRadar
import com.nazrul.nextrack.features.work.components.ActiveFilterPills
import com.nazrul.nextrack.features.work.components.ViewModeToggle
import com.nazrul.nextrack.features.work.components.WorkFilterSheet
import com.nazrul.nextrack.features.work.components.WorkTableHeader
import com.nazrul.nextrack.features.work.components.WorkTableRow
import com.nazrul.nextrack.features.work.components.WorkViewMode
import com.nazrul.nextrack.features.work.data.WorkFilter
import com.nazrul.nextrack.features.work.data.WorkSortType
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WorkScreen(
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToProjectDetails: (Long) -> Unit = {},
    viewModel: WorkViewModel = hiltViewModel()
) {
    val pagedItems = viewModel.pagedWorkLogs.collectAsLazyPagingItems()
    val stats by viewModel.stats.collectAsState()
    val categoryEarnings by viewModel.categoryEarnings.collectAsState()
    val statusCounts by viewModel.statusCounts.collectAsState()
    val selectedStatus by viewModel.selectedStatus.collectAsState()
    val clients by viewModel.clients.collectAsState()

    // Smart chip data
    val overdueCount by viewModel.overdueCount.collectAsState()
    val todayCount by viewModel.todayCount.collectAsState()
    val unpaidTotal by viewModel.unpaidTotal.collectAsState()
    val emergencyCount by viewModel.emergencyCount.collectAsState()
    val upcomingWork by viewModel.upcomingWork.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showEarnings by remember { mutableStateOf(false) }
    var viewMode by rememberSaveable { mutableStateOf(WorkViewMode.COMPACT) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val filter by viewModel.filter.collectAsState()

    val listState = rememberLazyListState()

    Scaffold(containerColor = NexTheme.colors.background) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item { CompactStats(stats) }

            item {
                SearchBar(searchQuery) { query ->
                    searchQuery = query
                    viewModel.setSearch(query)
                }
            }

            // Smart attention chips
            item {
                SmartChips(
                    overdueCount = overdueCount,
                    todayCount = todayCount,
                    unpaidTotal = unpaidTotal,
                    emergencyCount = emergencyCount,
                    onOverdueClick = { viewModel.setStatusFilter("All") /* TODO: overdue filter */ },
                    onTodayClick = { viewModel.setStatusFilter("All") /* TODO: today filter */ },
                    onUnpaidClick = { viewModel.setStatusFilter("Completed") },
                    onEmergencyClick = { viewModel.setStatusFilter("All") /* TODO: priority filter */ }
                )
            }

            // Upcoming work radar
            if (upcomingWork.isNotEmpty() && selectedStatus == "All" && searchQuery.isBlank()) {
                item {
                    UpcomingRadar(
                        workLogs = upcomingWork,
                        onWorkClick = { onNavigateToProjectDetails(it.id) }
                    )
                }
            }

            item { StatusTabs(selectedStatus, statusCounts) { viewModel.setStatusFilter(it) } }

            if (categoryEarnings.isNotEmpty() && selectedStatus == "All") {
                item {
                    Surface(
                        onClick = { showEarnings = !showEarnings },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        color = Color.Transparent
                    ) {
                        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (showEarnings) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = Neutral500, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Category Earnings", style = MaterialTheme.typography.labelMedium, color = Neutral400)
                            Spacer(Modifier.weight(1f))
                            Text("${categoryEarnings.size} categories", style = MaterialTheme.typography.labelSmall, color = Neutral600)
                        }
                    }
                }
                if (showEarnings) {
                    items(categoryEarnings.take(8)) { item ->
                        EarningRow(item)
                    }
                }
            }

            // Count header
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${pagedItems.itemCount} projects", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ViewModeToggle(current = viewMode, onModeChange = { viewMode = it })
                        Surface(onClick = { showFilterSheet = true }, shape = RoundedCornerShape(8.dp), color = Neutral750) {
                            Text("Filter", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = Neutral400)
                        }
                    }
                }
            }

            // Active filter pills
            item {
                ActiveFilterPills(
                    filter = filter,
                    onRemoveStatus = { viewModel.setStatusFilter("All") },
                    onRemoveDate = { viewModel.setDateRange(null, null) },
                    onRemoveSort = { viewModel.setSort(WorkSortType.DATE_DESC) },
                    onClearAll = { viewModel.clearFilters() }
                )
            }

            // Paged Project List
            when (pagedItems.loadState.refresh) {
                is LoadState.Loading -> items(6) { ProjectCardSkeleton() }
                else -> {}
            }

            if (pagedItems.itemCount == 0 && pagedItems.loadState.refresh is LoadState.NotLoading) {
                item { EmptyState(selectedStatus, searchQuery) }
            }

            // Table header (sticky)
            if (viewMode == WorkViewMode.TABLE && pagedItems.itemCount > 0) {
                item { WorkTableHeader() }
            }

            items(
                count = pagedItems.itemCount,
                key = pagedItems.itemKey { it.id }
            ) { index ->
                val log = pagedItems[index] ?: return@items
                val client = clients.find { it.id == log.networkEntityId }
                when (viewMode) {
                    WorkViewMode.COMPACT -> CompactProjectRow(log, client, onClick = { onNavigateToProjectDetails(log.id) }, onStatusChange = { viewModel.updateStatus(log, it) }, onDelete = { viewModel.deleteWorkLog(log) })
                    WorkViewMode.TABLE -> WorkTableRow(log, client, onClick = { onNavigateToProjectDetails(log.id) })
                }
            }

            // Append loading
            if (pagedItems.loadState.append is LoadState.Loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = NexTheme.colors.primary, strokeWidth = 2.dp)
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        WorkFilterSheet(
            currentFilter = filter,
            onApply = { newFilter ->
                newFilter.status?.let { viewModel.setStatusFilter(it) } ?: viewModel.setStatusFilter("All")
                viewModel.setSort(newFilter.sortBy)
                viewModel.setDateRange(newFilter.fromDate, newFilter.toDate)
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

// ─── Compact Stats ──────────────────────────────────────────────────────────────

@Composable
private fun CompactStats(stats: WorkStats) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profit card
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = (if (stats.totalProfit >= 0) Success400 else Error400).copy(alpha = 0.08f),
            border = BorderStroke(1.dp, (if (stats.totalProfit >= 0) Success400 else Error400).copy(alpha = 0.12f))
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Profit", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                Text(stats.totalProfit.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = if (stats.totalProfit >= 0) Success400 else Error400)
            }
        }
        // Revenue card
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = Primary400.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Primary400.copy(alpha = 0.1f))
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Revenue", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                Text(stats.totalRevenue.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
            }
        }
        // Count card
        Surface(
            modifier = Modifier.weight(0.6f),
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.06f)
        ) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${stats.activeCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Primary400)
                Text("Active", style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
        }
    }
}

// ─── Search ─────────────────────────────────────────────────────────────────────

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = Neutral600, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query, onValueChange = onQueryChange, singleLine = true,
                textStyle = TextStyle(color = Neutral200),
                modifier = Modifier.weight(1f),
                decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search projects...", color = Neutral600, style = MaterialTheme.typography.bodyMedium); inner() } }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Close, null, tint = Neutral500, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ─── Status Tabs ────────────────────────────────────────────────────────────────

@Composable
private fun StatusTabs(selected: String, counts: Map<String, Int>, onSelect: (String) -> Unit) {
    val tabs = listOf("All", "Pending", "Confirmed", "In Progress", "Completed", "Cancelled")
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 6.dp)
    ) {
        items(tabs) { tab ->
            val isSelected = selected == tab
            val count = counts[tab] ?: 0
            if (count > 0 || tab == "All") {
                val tabColor = getTabColor(tab)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(tab) },
                    label = { Text(if (tab == "All") "All" else "$count", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = if (tab != "All") {{ Box(Modifier.size(6.dp).clip(CircleShape).background(tabColor)) }} else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tabColor.copy(alpha = 0.12f),
                        selectedLabelColor = tabColor,
                        containerColor = Color.White.copy(alpha = 0.06f),
                        labelColor = Neutral500
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = isSelected,
                        borderColor = Color.Transparent,
                        selectedBorderColor = tabColor.copy(alpha = 0.2f)
                    )
                )
            }
        }
    }
}

private fun getTabColor(tab: String): Color = when (tab) {
    "Pending" -> Color(0xFFFFA500)
    "Confirmed" -> Color(0xFF4ECDC4)
    "In Progress" -> Color(0xFF6C9FFF)
    "Completed" -> Color(0xFF4CAF50)
    "Cancelled" -> Color(0xFFE53935)
    else -> Color(0xFF9E9E9E)
}

// ─── Earning Row ────────────────────────────────────────────────────────────────

@Composable
private fun EarningRow(item: CategoryEarning) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(item.category, style = MaterialTheme.typography.bodySmall, color = Neutral300, modifier = Modifier.weight(1f))
        Text("${item.projectCount}", style = MaterialTheme.typography.labelSmall, color = Neutral600)
        Spacer(Modifier.width(16.dp))
        Text(item.netProfit.formatToBDT(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (item.netProfit >= 0) Success400 else Error400)
    }
}

// ─── Project Row (Dense, scannable) ─────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectRow(log: WorkLog, client: NetworkEntity?, onClick: () -> Unit, onStatusChange: (String) -> Unit = {}, onDelete: () -> Unit = {}) {
    val statusColor = getTabColor(log.status)
    val netProfit = log.paidAmount - log.expense
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .combinedClickable(onClick = onClick, onLongClick = { showMenu = true }),
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp)
    ) {
        Box {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            // Status indicator
            Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
            Spacer(Modifier.width(12.dp))

            // Main content
            Column(Modifier.weight(1f)) {
                Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Neutral100, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(client?.name ?: "—", style = MaterialTheme.typography.labelSmall, color = Neutral500, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 100.dp))
                    Text(" · ", color = Neutral700)
                    Text(log.category, style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    if (log.income > 0 && !log.isFullyPaid) {
                        Text(" · ", color = Neutral700)
                        Text("${(log.paymentProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Warning400)
                    }
                }
            }

            // Amount + date
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (netProfit != 0.0) netProfit.formatToBDT() else log.income.formatToBDT(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (netProfit > 0) Success400 else if (netProfit < 0) Error400 else Neutral300
                )
                Text(formatRelativeDate(log.date), style = MaterialTheme.typography.labelSmall, color = Neutral600)
            }
        }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(text = { Text("View") }, onClick = { showMenu = false; onClick() }, leadingIcon = { Icon(Icons.Default.OpenInNew, null) })
                if (log.status == "Pending") {
                    DropdownMenuItem(text = { Text("Confirm", color = Color(0xFF4ECDC4)) }, onClick = { showMenu = false; onStatusChange("Confirmed") }, leadingIcon = { Icon(Icons.Default.ThumbUp, null, tint = Color(0xFF4ECDC4)) })
                    DropdownMenuItem(text = { Text("Cancel", color = Error400) }, onClick = { showMenu = false; onStatusChange("Cancelled") }, leadingIcon = { Icon(Icons.Default.Cancel, null, tint = Error400) })
                } else if (log.status == "Confirmed" || log.status == "In Progress") {
                    DropdownMenuItem(text = { Text("Mark Completed", color = Success400) }, onClick = { showMenu = false; onStatusChange("Completed") }, leadingIcon = { Icon(Icons.Default.CheckCircle, null, tint = Success400) })
                }
                DropdownMenuItem(text = { Text("Delete", color = Error400) }, onClick = { showMenu = false; onDelete() }, leadingIcon = { Icon(Icons.Default.DeleteForever, null, tint = Error400) })
            }
        }
    }
}

private fun formatRelativeDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val days = diff / 86400000
    return when {
        days == 0L -> "Today"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d ago"
        days < 30 -> "${days / 7}w ago"
        days < 365 -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
        else -> SimpleDateFormat("MMM yy", Locale.getDefault()).format(Date(timestamp))
    }
}

// ─── Skeleton & Empty ───────────────────────────────────────────────────────────

@Composable
private fun ProjectCardSkeleton() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).height(48.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.015f)))
}

@Composable
private fun EmptyState(status: String, query: String) {
    Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(if (query.isNotBlank()) Icons.Default.SearchOff else Icons.Default.FolderOpen, null, tint = Neutral700, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                query.isNotBlank() -> "No results for \"$query\""
                status == "All" -> "No projects yet"
                else -> "No $status projects"
            },
            color = Neutral500, style = MaterialTheme.typography.bodySmall
        )
    }
}
