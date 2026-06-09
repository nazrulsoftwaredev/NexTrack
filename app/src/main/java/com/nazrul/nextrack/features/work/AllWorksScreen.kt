package com.nazrul.nextrack.features.work

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.work.components.CompactProjectRow
import com.nazrul.nextrack.features.work.components.WorkFilterSheet
import com.nazrul.nextrack.features.work.data.WorkSortType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllWorksScreen(
    onBack: () -> Unit,
    onNavigateToProjectDetails: (Long) -> Unit,
    initialStatus: String? = null,
    initialFromDate: Long? = null,
    initialToDate: Long? = null,
    viewModel: WorkViewModel = hiltViewModel()
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(searchQuery) { viewModel.setSearch(searchQuery) }

    LaunchedEffect(initialStatus, initialFromDate, initialToDate) {
        if (initialStatus != null) {
            viewModel.setStatusFilter(initialStatus)
        }
        if (initialFromDate != null || initialToDate != null) {
            viewModel.setDateRange(initialFromDate, initialToDate)
        }
    }

    val pagedItems = viewModel.pagedWorkLogs.collectAsLazyPagingItems()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "All Projects",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Search and Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search projects...",
                    modifier = Modifier.weight(1f)
                )

                AppFilterButton(
                    onClick = { showFilterSheet = true },
                    isActive = filter.status != null || filter.fromDate != null || filter.sortBy != WorkSortType.DATE_DESC
                )
            }

            // Filter pills
            val pills = buildList {
                if (filter.status != null) add(FilterPill(filter.status!!) { viewModel.setStatusFilter("All") })
                if (filter.fromDate != null) add(FilterPill("Date Range") { viewModel.setDateRange(null, null) })
                if (filter.sortBy != WorkSortType.DATE_DESC) add(FilterPill(filter.sortBy.name.lowercase().replace("_", " ")) { viewModel.setSort(WorkSortType.DATE_DESC) })
            }
            if (pills.isNotEmpty()) {
                AppFilterPills(
                    pills = pills,
                    onClearAll = { viewModel.clearFilters() },
                    modifier = Modifier.padding(horizontal = spacing.screenPadding, vertical = spacing.xs)
                )
            }

            // Project list
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                when (pagedItems.loadState.refresh) {
                    is LoadState.Loading -> {
                        if (pagedItems.itemCount == 0) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(spacing.huge), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(24.dp), color = colors.primary, strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                    else -> {}
                }

                if (pagedItems.itemCount == 0 && pagedItems.loadState.refresh is LoadState.NotLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(spacing.huge), contentAlignment = Alignment.Center) {
                            Text("No projects found", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                }

                items(
                    count = pagedItems.itemCount,
                    key = pagedItems.itemKey { it.id }
                ) { index ->
                    val log = pagedItems[index] ?: return@items
                    val client = clients.find { it.id == log.networkEntityId }
                    Box {
                        CompactProjectRow(
                            log = log,
                            client = client,
                            onClick = { onNavigateToProjectDetails(log.id) },
                        onStatusChange = { viewModel.updateStatus(log, it) },
                        onDelete = { viewModel.deleteWorkLog(log) }
                    )
                    }
                }

                when (pagedItems.loadState.append) {
                    is LoadState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(spacing.lg), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = colors.primary, strokeWidth = 2.dp)
                        }
                    }
                    else -> {}
                }
            }
        }

        if (showFilterSheet) { WorkFilterSheet(
                currentFilter = filter,
                onApply = { newFilter ->
                    viewModel.applyFilter(newFilter)
                    showFilterSheet = false
                },
                onDismiss = { showFilterSheet = false }
            )
        }
    }
}
