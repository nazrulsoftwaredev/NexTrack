package com.nazrul.nextrack.features.network

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.nazrul.nextrack.core.domain.model.NetworkCardUiModel
import com.nazrul.nextrack.core.ui.components.AppStatCard
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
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
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val membersPaged = viewModel.membersPaged.collectAsLazyPagingItems()

    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState) {
        if (uiState is NetworkUiState.Success && !showContent) {
            delay(50)
            showContent = true
        }
    }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddNetworkEntity,
                containerColor = colors.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 80.dp)
            ) {
                Icon(Icons.Rounded.PersonAdd, "Add Member")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .align(Alignment.TopEnd)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF7C3AED).copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            radius = 400f
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is NetworkUiState.Loading -> LoadingState()
                    is NetworkUiState.Success -> {
                        var cardsVisible by rememberSaveable { mutableStateOf(true) }
                        
                        val summaryListState = rememberLazyListState()
                        val activeListState = rememberLazyListState()
                        val recentListState = rememberLazyListState()
                        val directoryListState = rememberLazyListState()

                        val nestedScrollConnection = remember {
                            object : NestedScrollConnection {
                                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                    if (available.y < -20) {
                                        if (cardsVisible) cardsVisible = false
                                    } else if (available.y > 60) {
                                        if (!cardsVisible) cardsVisible = true
                                    }
                                    return Offset.Zero
                                }
                            }
                        }

                        Column(
                            Modifier
                                .weight(1f)
                                .nestedScroll(nestedScrollConnection)
                        ) {
                            val kpiStats by viewModel.kpiStats.collectAsStateWithLifecycle()
                            
                            StaggeredEntrance(visible = showContent && cardsVisible, index = 0) {
                                NetworkKpiCards(
                                    stats = kpiStats,
                                    visible = true
                                )
                            }

                            StaggeredEntrance(visible = showContent, index = 1) {
                                NetworkTabs(
                                    pagerState = pagerState,
                                    onTabSelected = { scope.launch { pagerState.animateScrollToPage(it) } }
                                )
                            }

                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Top,
                                beyondViewportPageCount = 1,
                                flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    snapAnimationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            ) { page ->
                                when (page) {
                                    0 -> {
                                        val recentCards by viewModel.recentMembers.collectAsStateWithLifecycle()
                                        val activeCards by viewModel.activeMembers.collectAsStateWithLifecycle()
                                        val topCards by viewModel.topMembers.collectAsStateWithLifecycle()
                                        
                                        NetworkSummaryTab(
                                            recentCards = recentCards,
                                            activeCards = activeCards,
                                            topCards = topCards,
                                            listState = summaryListState,
                                            onViewAllRecent = { scope.launch { pagerState.animateScrollToPage(2) } },
                                            onViewAllActive = { scope.launch { pagerState.animateScrollToPage(1) } },
                                            onOpenMember = onNavigateToMemberDetails
                                        )
                                    }
                                    1 -> {
                                        val activeCards by viewModel.activeMembers.collectAsStateWithLifecycle()
                                        NetworkListTab(
                                            title = "Active Partnerships",
                                            members = activeCards,
                                            listState = activeListState,
                                            onOpenMember = onNavigateToMemberDetails
                                        )
                                    }
                                    2 -> {
                                        val recentCards by viewModel.recentMembers.collectAsStateWithLifecycle()
                                        NetworkListTab(
                                            title = "Recent Interactions",
                                            members = recentCards,
                                            listState = recentListState,
                                            onOpenMember = onNavigateToMemberDetails
                                        )
                                    }
                                    3 -> NetworkDirectoryTab(
                                        membersPaged = membersPaged,
                                        searchQuery = searchQuery,
                                        categoryFilter = categoryFilter,
                                        listState = directoryListState,
                                        onQueryChange = viewModel::onSearchQueryChange,
                                        onCategoryChange = viewModel::setCategoryFilter,
                                        onClearFilters = viewModel::clearFilters,
                                        onOpenMember = onNavigateToMemberDetails
                                    )
                                }
                            }
                        }
                    }
                    is NetworkUiState.Error -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "Error: ${state.message}", color = colors.error)
                        }
                    }
                }
            }
        }
    }
}

// ─── Compact KPI Cards (matching Analytics pattern) ─────────────────────────────

@Composable
fun NetworkKpiCards(
    stats: NetworkViewModel.KpiStats,
    visible: Boolean
) {
    val spacing = NexTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding)
            .padding(top = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.gridGap)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Total Contacts",
                value = "${stats.totalContactCount}",
                icon = Icons.Outlined.People,
                valueColor = NexTheme.colors.primary,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Active Dues",
                value = "${stats.activeDueCount}",
                icon = Icons.Outlined.Pending,
                valueColor = Warning400,
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Receivable",
                value = "৳%,.0f".format(stats.totalReceivable),
                icon = Icons.Outlined.CallReceived,
                valueColor = Success400,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Payable",
                value = "৳%,.0f".format(stats.totalPayable),
                icon = Icons.Outlined.CallMade,
                valueColor = Error400,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ─── Tabs ────────────────────────────────────────────────────────────────────────

@Composable
fun NetworkTabs(pagerState: PagerState, onTabSelected: (Int) -> Unit) {
    val tabs = listOf("Summary", "Active", "Recent", "Directory")

    Surface(
        modifier = Modifier
            .padding(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.sm)
            .padding(top = NexTheme.spacing.sm)
            .fillMaxWidth()
            .height(48.dp),
        color = NexTheme.colors.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(NexTheme.radius.md),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.02f))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val tabWidth = maxWidth / 4

            Box(
                modifier = Modifier
                    .offset(x = tabWidth * (pagerState.currentPage + pagerState.currentPageOffsetFraction))
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(NexTheme.radius.sm))
                    .background(NexTheme.colors.primary)
            )

            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, title ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(NexTheme.radius.sm))
                            .clickable { onTabSelected(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Medium,
                            color = if (pagerState.currentPage == index) Color.White else NexTheme.colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

// ─── Tab Content ─────────────────────────────────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NetworkSummaryTab(
    recentCards: List<NetworkCardUiModel>,
    activeCards: List<NetworkCardUiModel>,
    topCards: List<NetworkCardUiModel>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onViewAllRecent: () -> Unit,
    onViewAllActive: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sectionGap)
    ) {
        item {
            SectionHeader(
                title = "Recent Interactions",
                onViewAll = onViewAllRecent,
                modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = NexTheme.spacing.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md),
                modifier = Modifier.padding(top = NexTheme.spacing.md)
            ) {
                items(recentCards.take(5), key = { it.id }) { member ->
                    OptimizedCompactMemberCard(member) { onOpenMember(member.id) }
                }
            }
        }

        stickyHeader {
            Text(
                "Top Partners",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NexTheme.colors.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NexTheme.colors.background.copy(alpha = 0.95f))
                    .padding(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.sm)
            )
        }

        items(topCards.take(5), key = { "top_${it.id}" }) { member ->
            Box(Modifier.padding(horizontal = NexTheme.spacing.screenPadding)) {
                OptimizedNetworkCard(member) { onOpenMember(member.id) }
            }
        }

        stickyHeader {
            SectionHeader(
                title = "Active Dues",
                onViewAll = onViewAllActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NexTheme.colors.background.copy(alpha = 0.95f))
                    .padding(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.sm)
            )
        }

        items(activeCards.take(3), key = { "active_${it.id}" }) { member ->
            Box(Modifier.padding(horizontal = NexTheme.spacing.screenPadding)) {
                OptimizedNetworkCard(member) { onOpenMember(member.id) }
            }
        }
    }
}

@Composable
fun NetworkListTab(
    title: String,
    members: List<NetworkCardUiModel>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenMember: (Long) -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
    ) {
        item {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NexTheme.colors.textPrimary,
                modifier = Modifier.padding(bottom = NexTheme.spacing.sm)
            )
        }
        items(members, key = { it.id }) { member ->
            OptimizedNetworkCard(member) { onOpenMember(member.id) }
        }
        item { Spacer(Modifier.height(100.dp)) }
    }
}

@Composable
fun NetworkDirectoryTab(
    membersPaged: LazyPagingItems<NetworkCardUiModel>,
    searchQuery: String,
    categoryFilter: String?,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter button + pills row
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.nazrul.nextrack.core.ui.components.AppFilterPills(
                pills = buildList {
                    if (categoryFilter != null) add(com.nazrul.nextrack.core.ui.components.FilterPill("Type: $categoryFilter") { onCategoryChange(null) })
                    if (searchQuery.isNotBlank()) add(com.nazrul.nextrack.core.ui.components.FilterPill("\"$searchQuery\"") { onQueryChange("") })
                },
                onClearAll = onClearFilters,
                modifier = Modifier.weight(1f)
            )
            com.nazrul.nextrack.core.ui.components.AppFilterButton(
                onClick = { showFilterSheet = true },
                isActive = categoryFilter != null || searchQuery.isNotBlank()
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
        ) {
            items(
                count = membersPaged.itemCount,
                key = membersPaged.itemKey { it.id },
                contentType = membersPaged.itemContentType { "member" }
            ) { index ->
                membersPaged[index]?.let { member ->
                    OptimizedNetworkCard(member) { onOpenMember(member.id) }
                }
            }

            when (membersPaged.loadState.append) {
                is LoadState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                }
                is LoadState.Error -> {
                    item {
                        Text(
                            "Error loading more",
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            textAlign = TextAlign.Center,
                            color = NexTheme.colors.error
                        )
                    }
                }
                else -> {}
            }
            
            if (membersPaged.itemCount == 0 && membersPaged.loadState.refresh is LoadState.NotLoading) {
                item { EmptyNetworkState() }
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }

    if (showFilterSheet) {
        NetworkFilterSheet(
            currentCategory = categoryFilter,
            currentSearch = searchQuery,
            onApply = { category, search -> onCategoryChange(category); onQueryChange(search) },
            onDismiss = { showFilterSheet = false }
        )
    }
}

// ─── Shared Components ───────────────────────────────────────────────────────────

@Composable
fun SectionHeader(title: String, onViewAll: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NexTheme.colors.textPrimary)
        TextButton(onClick = onViewAll) { Text("View All", color = NexTheme.colors.primary) }
    }
}

@Composable
fun OptimizedCompactMemberCard(member: NetworkCardUiModel, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = NexTheme.colors.surface.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f)),
        modifier = Modifier.width(100.dp)
    ) {
        Column(
            modifier = Modifier.padding(NexTheme.spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NexTheme.colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    member.avatarChar,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = NexTheme.colors.primary
                )
            }
            Text(
                member.name,
                style = MaterialTheme.typography.labelMedium,
                color = NexTheme.colors.textPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun NetworkSearchAndFilter(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    categories: List<String>
) {
    Column(
        modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(NexTheme.radius.md))
                .border(1.dp, NexTheme.colors.border.copy(alpha = 0.5f), RoundedCornerShape(NexTheme.radius.md)),
            placeholder = { Text("Search contacts...", color = NexTheme.colors.textSecondary, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = NexTheme.colors.textSecondary, modifier = Modifier.size(18.dp)) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = NexTheme.colors.card.copy(alpha = 0.6f),
                unfocusedContainerColor = NexTheme.colors.card.copy(alpha = 0.4f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = NexTheme.colors.primary,
                focusedTextColor = NexTheme.colors.textPrimary,
                unfocusedTextColor = NexTheme.colors.textPrimary
            ),
            singleLine = true
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs),
            contentPadding = PaddingValues(bottom = 2.dp)
        ) {
            items(categories) { category ->
                val selected = selectedCategory == category
                Surface(
                    onClick = { onCategorySelect(category) },
                    shape = RoundedCornerShape(NexTheme.radius.sm),
                    color = if (selected) NexTheme.colors.primary.copy(alpha = 0.1f) else NexTheme.colors.card.copy(alpha = 0.4f),
                    border = if (selected) BorderStroke(1.dp, NexTheme.colors.primary.copy(alpha = 0.3f)) else BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
                ) {
                    Text(
                        text = category,
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.md, vertical = NexTheme.spacing.xs),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) NexTheme.colors.primary else NexTheme.colors.textSecondary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun OptimizedNetworkCard(member: NetworkCardUiModel, onClick: () -> Unit) {
    val balanceColor = if (member.balance > 0) NexTheme.colors.success else NexTheme.colors.error
    val statusColor = if (member.isDue) NexTheme.colors.warning else NexTheme.colors.success

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.surface.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            modifier = Modifier.padding(NexTheme.spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NexTheme.colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        member.avatarChar,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NexTheme.colors.primary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(NexTheme.colors.background)
                        .align(Alignment.BottomEnd)
                        .padding(1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = NexTheme.colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    member.subtext,
                    style = MaterialTheme.typography.labelMedium,
                    color = NexTheme.colors.textMuted
                )
                Spacer(modifier = Modifier.height(NexTheme.spacing.xs))
                TagPill(text = member.relationshipType, color = NexTheme.colors.primary)
            }

            Column(horizontalAlignment = Alignment.End) {
                if (member.isDue) {
                    Text(
                        member.formattedBalance,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = balanceColor
                    )
                }
                Text(
                    if (member.isDue) "Due" else "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (member.isDue) NexTheme.colors.error.copy(alpha = 0.7f) else NexTheme.colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun TagPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.xs),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.15f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = color.copy(alpha = 0.8f),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun EmptyNetworkState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
    ) {
        Box(
            modifier = Modifier.size(100.dp).clip(CircleShape).background(NexTheme.colors.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(40.dp), tint = NexTheme.colors.primary.copy(alpha = 0.4f))
        }
        Text("Your network is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = NexTheme.colors.textSecondary)
        Text("Start adding contacts to track your financial relationships.", style = MaterialTheme.typography.bodySmall, color = NexTheme.colors.textMuted, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = NexTheme.spacing.huge))
    }
}

@Composable
fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(NexTheme.spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
    ) {
        repeat(6) {
            SkeletonLoader(modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(NexTheme.radius.xl)))
        }
    }
}
