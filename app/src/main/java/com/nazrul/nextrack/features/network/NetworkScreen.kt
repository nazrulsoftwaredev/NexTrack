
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppStatCard
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NetworkScreen(
    onNavigateToAddNetworkEntity: () -> Unit = {},
    onNavigateToMemberDetails: (Long) -> Unit = {},
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "ambient_alpha"
    )

    Scaffold(
        containerColor = NexTheme.colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddNetworkEntity,
                containerColor = NexTheme.colors.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 80.dp)
            ) {
                Icon(Icons.Rounded.PersonAdd, "Add Member")
            }
        }
    ) { padding ->
        val primaryColor = NexTheme.colors.primary
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize().alpha(ambientAlpha).graphicsLayer {
                    translationX = -300f; translationY = -200f
                }
            ) {
                Spacer(modifier = Modifier.size(600.dp).graphicsLayer { alpha = 0.4f }.drawWithContent {
                    drawContent()
                    drawRect(brush = Brush.radialGradient(listOf(primaryColor, Color.Transparent)))
                })
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())
            ) {
                when (val state = uiState) {
                    is NetworkUiState.Loading -> LoadingState()
                    is NetworkUiState.Success -> {
                        var cardsVisible by remember { mutableStateOf(true) }

                        val nestedScrollConnection = remember {
                            object : NestedScrollConnection {
                                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                    if (available.y < -10) cardsVisible = false
                                    else if (available.y > 10) cardsVisible = true
                                    return Offset.Zero
                                }
                            }
                        }

                        Column(Modifier.weight(1f).nestedScroll(nestedScrollConnection)) {
                            AnimatedVisibility(
                                visible = cardsVisible,
                                enter = expandVertically(tween(300)) + fadeIn(tween(300)),
                                exit = shrinkVertically(tween(300)) + fadeOut(tween(300))
                            ) {
                                NetworkKpiCards(state)
                            }

                            NetworkTabs(
                                pagerState = pagerState,
                                onTabSelected = { scope.launch { pagerState.animateScrollToPage(it) } }
                            )

                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Top
                            ) { page ->
                                when (page) {
                                    0 -> NetworkSummaryTab(
                                        state = state,
                                        onViewAllRecent = { scope.launch { pagerState.animateScrollToPage(2) } },
                                        onViewAllActive = { scope.launch { pagerState.animateScrollToPage(1) } },
                                        onOpenMember = onNavigateToMemberDetails
                                    )
                                    1 -> NetworkListTab(
                                        title = "Active Partnerships",
                                        members = state.activeMembers,
                                        onOpenMember = onNavigateToMemberDetails
                                    )
                                    2 -> NetworkListTab(
                                        title = "Recent Interactions",
                                        members = state.recentMembers,
                                        onOpenMember = onNavigateToMemberDetails
                                    )
                                    3 -> NetworkDirectoryTab(
                                        members = state.members,
                                        onOpenMember = onNavigateToMemberDetails
                                    )
                                }
                            }
                        }
                    }
                    is NetworkUiState.Error -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "Error: ${state.message}", color = NexTheme.colors.error)
                        }
                    }
                }
            }
        }
    }
}

// ─── Compact KPI Cards (matching Analytics pattern) ─────────────────────────────

@Composable
fun NetworkKpiCards(state: NetworkUiState.Success) {
    val spacing = NexTheme.spacing
    val receivable = state.activeMembers.filter { it.balance > 0 }.sumOf { it.balance }
    val payable = state.activeMembers.filter { it.balance < 0 }.sumOf { abs(it.balance) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenPadding).padding(top = spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.gridGap)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Total Contacts",
                value = "${state.members.size}",
                icon = Icons.Outlined.People,
                valueColor = NexTheme.colors.primary,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Active Dues",
                value = "${state.activeMembers.size}",
                icon = Icons.Outlined.Pending,
                valueColor = Warning400,
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            AppStatCard(
                label = "Receivable",
                value = "৳%,.0f".format(receivable),
                icon = Icons.Outlined.CallReceived,
                valueColor = Success400,
                modifier = Modifier.weight(1f)
            )
            AppStatCard(
                label = "Payable",
                value = "৳%,.0f".format(payable),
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
            .padding(top = NexTheme.spacing.md)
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

@Composable
fun NetworkSummaryTab(
    state: NetworkUiState.Success,
    onViewAllRecent: () -> Unit,
    onViewAllActive: () -> Unit,
    onOpenMember: (Long) -> Unit
) {
    LazyColumn(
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
                items(state.recentMembers.take(5)) { member ->
                    CompactMemberCard(member) { onOpenMember(member.entity.id) }
                }
            }
        }

        item {
            Text(
                "Top Partners",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NexTheme.colors.textPrimary,
                modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding)
            )
            Column(
                modifier = Modifier.padding(top = NexTheme.spacing.md).padding(horizontal = NexTheme.spacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
            ) {
                state.topMembers.take(5).forEach { member ->
                    NetworkContactCard(member) { onOpenMember(member.entity.id) }
                }
            }
        }

        item {
            SectionHeader(
                title = "Active Dues",
                onViewAll = onViewAllActive,
                modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding)
            )
            Column(
                modifier = Modifier.padding(top = NexTheme.spacing.md).padding(horizontal = NexTheme.spacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
            ) {
                state.activeMembers.take(3).forEach { member ->
                    NetworkContactCard(member) { onOpenMember(member.entity.id) }
                }
            }
        }
    }
}

@Composable
fun NetworkListTab(
    title: String,
    members: List<NetworkMemberUiModel>,
    onOpenMember: (Long) -> Unit
) {
    LazyColumn(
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
        items(members) { member ->
            NetworkContactCard(member) { onOpenMember(member.entity.id) }
        }
        item { Spacer(Modifier.height(100.dp)) }
    }
}

@Composable
fun NetworkDirectoryTab(
    members: List<NetworkMemberUiModel>,
    onOpenMember: (Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = remember(members) {
        listOf("All") + members.map { it.entity.relationshipType }.distinct().sorted()
    }

    val filteredMembers = remember(searchQuery, selectedCategory, members) {
        members.filter {
            (selectedCategory == "All" || it.entity.relationshipType == selectedCategory) &&
            (it.entity.name.contains(searchQuery, ignoreCase = true) || it.entity.phone.contains(searchQuery))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NetworkSearchAndFilter(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            selectedCategory = selectedCategory,
            onCategorySelect = { selectedCategory = it },
            categories = categories
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = NexTheme.spacing.screenPadding, vertical = NexTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
        ) {
            if (filteredMembers.isEmpty()) {
                item { EmptyNetworkState() }
            } else {
                items(filteredMembers) { member ->
                    NetworkContactCard(member) { onOpenMember(member.entity.id) }
                }
            }
            item { Spacer(Modifier.height(100.dp)) }
        }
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
fun CompactMemberCard(member: NetworkMemberUiModel, onClick: () -> Unit) {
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
                modifier = Modifier.size(48.dp).clip(CircleShape).background(NexTheme.colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(member.entity.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NexTheme.colors.primary)
            }
            Text(member.entity.name, style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.textPrimary, maxLines = 1, textAlign = TextAlign.Center)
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
fun NetworkContactCard(member: NetworkMemberUiModel, onClick: () -> Unit) {
    val balanceColor = if (member.balance > 0) NexTheme.colors.success else NexTheme.colors.error

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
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
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(NexTheme.colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(member.entity.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NexTheme.colors.primary)
                }
                Box(
                    modifier = Modifier.size(10.dp).clip(CircleShape).background(NexTheme.colors.background).align(Alignment.BottomEnd).padding(1.5.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(if (member.balance != 0.0) NexTheme.colors.warning else NexTheme.colors.success))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(member.entity.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = NexTheme.colors.textPrimary, maxLines = 1)
                Text(member.entity.jobTitle ?: member.entity.relationshipType, style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.textMuted)
                Spacer(modifier = Modifier.height(NexTheme.spacing.xs))
                TagPill(text = member.entity.relationshipType, color = NexTheme.colors.primary)
            }

            Column(horizontalAlignment = Alignment.End) {
                if (member.balance != 0.0) {
                    Text("৳%,.0f".format(abs(member.balance)), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = balanceColor)
                }
                Text(
                    if (member.balance != 0.0) "Due" else "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (member.balance != 0.0) NexTheme.colors.error.copy(alpha = 0.7f) else NexTheme.colors.textMuted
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
