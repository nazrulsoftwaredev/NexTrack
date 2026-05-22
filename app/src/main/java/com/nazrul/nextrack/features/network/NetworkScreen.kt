package com.nazrul.nextrack.features.network

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.nazrul.nextrack.core.domain.model.NetworkCardUiModel
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NetworkScreen(
    onNavigateToAddNetworkEntity: () -> Unit = {},
    onNavigateToMemberDetails: (Long) -> Unit = {},
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val membersPaged = viewModel.membersPaged.collectAsLazyPagingItems()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        kotlinx.coroutines.delay(300)
        viewModel.onSearchQueryChange(searchQuery)
    }

    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState) {
        if (uiState is NetworkUiState.Success && !showContent) { delay(50); showContent = true }
    }

    NexTrackScaffold(
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = 80.dp)) {
                AppFAB(onClick = onNavigateToAddNetworkEntity, icon = Icons.Rounded.PersonAdd, label = "Add Contact")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            when (val state = uiState) {
                is NetworkUiState.Loading -> LoadingState()
                is NetworkUiState.Error -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Error: ${state.message}", color = colors.error)
                    }
                }
                is NetworkUiState.Success -> {
                    Column(Modifier.fillMaxSize()) {
                        StaggeredEntrance(visible = showContent, index = 0) {
                            AppSearchBar(
                                query = searchQuery,
                                onQueryChange = {
                                    searchQuery = it
                                    if (it.isNotBlank() && pagerState.currentPage != 3) {
                                        scope.launch { pagerState.animateScrollToPage(3) }
                                    }
                                },
                                placeholder = "Search network...",
                                modifier = Modifier.padding(horizontal = spacing.screenPadding, vertical = spacing.sm)
                            )
                        }

                        StaggeredEntrance(visible = showContent, index = 1) {
                            NetworkTabs(pagerState = pagerState, onTabSelected = { scope.launch { pagerState.animateScrollToPage(it) } })
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Top,
                            beyondViewportPageCount = 1
                        ) { page ->
                            when (page) {
                                0 -> {
                                    val recentCards by viewModel.recentMembers.collectAsStateWithLifecycle()
                                    val activeCards by viewModel.activeMembers.collectAsStateWithLifecycle()
                                    val topCards by viewModel.topMembers.collectAsStateWithLifecycle()
                                    NetworkSummaryTab(recentCards, activeCards, topCards,
                                        onViewAllRecent = { scope.launch { pagerState.animateScrollToPage(2) } },
                                        onViewAllActive = { scope.launch { pagerState.animateScrollToPage(1) } },
                                        onOpenMember = onNavigateToMemberDetails)
                                }
                                1 -> {
                                    val activeCards by viewModel.activeMembers.collectAsStateWithLifecycle()
                                    NetworkListTab("Active Partnerships", activeCards, onNavigateToMemberDetails)
                                }
                                2 -> {
                                    val recentCards by viewModel.recentMembers.collectAsStateWithLifecycle()
                                    NetworkListTab("Recent Interactions", recentCards, onNavigateToMemberDetails)
                                }
                                3 -> {
                                    val dueStatus by viewModel.dueStatusFilter.collectAsStateWithLifecycle()
                                    val categories by viewModel.availableCategories.collectAsStateWithLifecycle()
                                    NetworkDirectoryTab(membersPaged, searchQuery, categoryFilter, dueStatus, categories,
                                        onQueryChange = { searchQuery = it },
                                        onCategoryChange = viewModel::setCategoryFilter,
                                        onApplyFilter = { cat, due -> viewModel.applyFilter(cat, searchQuery, due) },
                                        onClearFilters = { viewModel.clearFilters(); searchQuery = "" },
                                        onOpenMember = onNavigateToMemberDetails)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Tabs ────────────────────────────────────────────────────────────────────────

@Composable
private fun NetworkTabs(pagerState: PagerState, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("Summary", "Active", "Recent", "Directory")
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = Modifier.padding(horizontal = spacing.screenPadding, vertical = spacing.sm).fillMaxWidth().height(44.dp),
        color = colors.surfaceSecondary,
        shape = RoundedCornerShape(radius.md)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(spacing.xs)) {
            val tabWidth = maxWidth / 4
            Box(
                modifier = Modifier
                    .offset(x = tabWidth * (pagerState.currentPage + pagerState.currentPageOffsetFraction))
                    .width(tabWidth).fillMaxHeight()
                    .clip(RoundedCornerShape(radius.sm))
                    .background(colors.primary)
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, title ->
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(radius.sm)).clickable { onTabSelected(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(title, style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Medium,
                            color = if (pagerState.currentPage == index) colors.textOnPrimary else colors.textSecondary)
                    }
                }
            }
        }
    }
}

// ─── Summary Tab ─────────────────────────────────────────────────────────────────

@Composable
private fun NetworkSummaryTab(
    recentCards: List<NetworkCardUiModel>,
    activeCards: List<NetworkCardUiModel>,
    topCards: List<NetworkCardUiModel>,
    onViewAllRecent: () -> Unit,
    onViewAllActive: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        if (recentCards.isNotEmpty()) {
            item {
                SectionWithViewAll("Recent", onViewAllRecent)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    modifier = Modifier.padding(top = spacing.xs)
                ) {
                    items(recentCards.take(5), key = { it.id }) { member ->
                        CompactMemberChip(member) { onOpenMember(member.id) }
                    }
                }
            }
        }

        if (topCards.isNotEmpty()) {
            item {
                Text("Top Partners", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = colors.textPrimary)
            }
            items(topCards.take(5), key = { "top_${it.id}" }) { member ->
                Box { NetworkMemberRow(member) { onOpenMember(member.id) } }
            }
        }

        if (activeCards.isNotEmpty()) {
            item { SectionWithViewAll("Active Dues", onViewAllActive) }
            items(activeCards.take(3), key = { "active_${it.id}" }) { member ->
                Box { NetworkMemberRow(member) { onOpenMember(member.id) } }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ─── List Tab ────────────────────────────────────────────────────────────────────

@Composable
private fun NetworkListTab(title: String, members: List<NetworkCardUiModel>, onOpenMember: (Long) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        item {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                color = colors.textPrimary, modifier = Modifier.padding(bottom = spacing.sm))
        }
        items(members, key = { it.id }) { member ->
            Box { NetworkMemberRow(member) { onOpenMember(member.id) } }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ─── Directory Tab ───────────────────────────────────────────────────────────────

@Composable
fun NetworkDirectoryTab(
    membersPaged: LazyPagingItems<NetworkCardUiModel>,
    searchQuery: String,
    categoryFilter: String?,
    dueStatusFilter: String?,
    availableCategories: List<String>,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onApplyFilter: (String?, String?) -> Unit,
    onClearFilters: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var showFilterSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding, vertical = spacing.xs),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (categoryFilter != null || searchQuery.isNotBlank() || dueStatusFilter != null) {
                AppFilterPills(
                    pills = buildList {
                        if (categoryFilter != null) add(FilterPill("Type: $categoryFilter") { onCategoryChange(null) })
                        if (dueStatusFilter != null) add(FilterPill(dueStatusFilter) { onApplyFilter(categoryFilter, null) })
                        if (searchQuery.isNotBlank()) add(FilterPill("\"$searchQuery\"") { onQueryChange("") })
                    },
                    onClearAll = onClearFilters,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            AppFilterButton(onClick = { showFilterSheet = true }, isActive = categoryFilter != null || searchQuery.isNotBlank() || dueStatusFilter != null)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            items(count = membersPaged.itemCount, key = membersPaged.itemKey { it.id }, contentType = membersPaged.itemContentType { "member" }) { index ->
                membersPaged[index]?.let { member -> Box { NetworkMemberRow(member) { onOpenMember(member.id) } } }
            }

            when (membersPaged.loadState.append) {
                is LoadState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(spacing.lg), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = colors.primary, strokeWidth = 2.dp)
                    }
                }
                else -> {}
            }

            if (membersPaged.itemCount == 0 && membersPaged.loadState.refresh is LoadState.NotLoading) {
                item { EmptyNetworkState() }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showFilterSheet) {
        NetworkFilterSheet(
            currentCategory = categoryFilter,
            currentDueStatus = dueStatusFilter,
            categories = availableCategories,
            onApply = { cat, due -> onApplyFilter(cat, due) },
            onDismiss = { showFilterSheet = false }
        )
    }
}

// ─── Shared Components ───────────────────────────────────────────────────────────

@Composable
private fun SectionWithViewAll(title: String, onViewAll: () -> Unit) {
    val colors = NexTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        TextButton(onClick = onViewAll) { Text("View All", style = MaterialTheme.typography.labelMedium, color = colors.primary) }
    }
}

@Composable
private fun CompactMemberChip(member: NetworkCardUiModel, onClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(onClick = onClick, shape = RoundedCornerShape(NexTheme.radius.md), color = colors.surface, modifier = Modifier.width(90.dp)) {
        Column(Modifier.padding(spacing.sm), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceVariant), contentAlignment = Alignment.Center) {
                Text(member.avatarChar, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.primary)
            }
            Text(member.name, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun NetworkMemberRow(member: NetworkCardUiModel, onClick: () -> Unit) {
    val colors = NexTheme.colors
    val balanceColor = if (member.balance > 0) colors.success else if (member.balance < 0) colors.error else colors.textMuted

    NetworkMemberItem(
        name = member.name, avatarChar = member.avatarChar, subtext = member.subtext,
        relationshipType = member.relationshipType, statusColor = colors.primary,
        balance = if (member.balance != 0.0) member.formattedBalance else null,
        balanceColor = balanceColor,
        isDue = member.isDue,
        transactionCount = member.transactionCount,
        lastActivity = member.lastActivity,
        onClick = onClick
    )
}

@Composable
private fun EmptyNetworkState() {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    Column(Modifier.fillMaxWidth().padding(top = spacing.huge), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Box(Modifier.size(80.dp).clip(CircleShape).background(colors.surface), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PersonAdd, null, Modifier.size(32.dp), tint = colors.primary.copy(alpha = 0.4f))
        }
        Text("Your network is empty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        Text("Add contacts to track financial relationships", style = MaterialTheme.typography.bodySmall, color = colors.textMuted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LoadingState() {
    val spacing = NexTheme.spacing
    Column(Modifier.fillMaxSize().padding(spacing.screenPadding), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        repeat(6) { SkeletonLoader(modifier = Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(NexTheme.radius.md))) }
    }
}
