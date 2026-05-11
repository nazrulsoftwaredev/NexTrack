package com.nazrul.nextrack.features.network

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.NexTheme
import kotlin.math.abs


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkScreen(
    onNavigateToAddNetworkEntity: () -> Unit = {},
    onNavigateToMemberDetails: (Long) -> Unit = {},
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    // Breathing Ambient Background Light (Matching Dashboard)
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "ambient_alpha"
    )

    Scaffold(
        containerColor = NexTheme.colors.background, floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddNetworkEntity,
                containerColor = NexTheme.colors.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 80.dp) // Adjust for dock
            ) {
                Icon(Icons.Rounded.PersonAdd, "Add Member")
            }
        }) { padding ->
        val primaryColor = NexTheme.colors.primary
    Box(modifier = Modifier.fillMaxSize()) {
        // Ambient glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(ambientAlpha)
                .graphicsLayer {
                    translationX = -300f
                    translationY = -200f
                }) {
            Spacer(modifier = Modifier
                .size(600.dp)
                .graphicsLayer { alpha = 0.4f }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            listOf(primaryColor, Color.Transparent)
                        )
                    )
                })
        }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding())
            ) {
                when (val state = uiState) {
                    is NetworkUiState.Loading -> LoadingState()
                    is NetworkUiState.Success -> {
                        val filteredMembers = state.members.filter {
                            (selectedCategory == "All" || it.entity.relationshipType == selectedCategory) && (it.entity.name.contains(
                                searchQuery, ignoreCase = true
                            ) || it.entity.phone.contains(searchQuery))
                        }

                        NetworkContent(
                            totalBalance = state.totalBalance,
                            memberCount = state.members.size,
                            members = filteredMembers,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            selectedCategory = selectedCategory,
                            onCategorySelect = { selectedCategory = it },
                            onOpenMember = onNavigateToMemberDetails
                        )
                    }

                    is NetworkUiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                        ) {
                            Text(text = "Error: ${state.message}", color = NexTheme.colors.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NetworkContent(
    totalBalance: Double,
    memberCount: Int,
    members: List<NetworkMemberUiModel>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    onOpenMember: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.chipGap)
    ) {
        item {
            NetworkHeroCard(
                totalBalance = totalBalance,
                memberCount = memberCount,
                pendingCount = members.count { it.balance != 0.0 })
        }

        item {
            NetworkSearchAndFilter(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                selectedCategory = selectedCategory,
                onCategorySelect = onCategorySelect
            )
        }


        if (members.isEmpty()) {
            item { EmptyNetworkState() }
        } else {
            val pendingMembers = members.filter { it.balance != 0.0 }
            val otherMembers = members.filter { it.balance == 0.0 }

            if (pendingMembers.isNotEmpty()) {
                item {
                    Text(
                        text = "Outstanding Payments",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl, vertical = NexTheme.spacing.sm)
                    )
                }
                items(
                    items = pendingMembers, key = { "pending_${it.entity.id}" }) { member ->
                    NetworkContactCard(
                        member = member, onClick = { onOpenMember(member.entity.id) })
                }
            }

            if (otherMembers.isNotEmpty()) {
                item {
                    Text(
                        text = "All Contacts",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl, vertical = NexTheme.spacing.sm)
                    )
                }
                items(
                    items = otherMembers, key = { "all_${it.entity.id}" }) { member ->
                    NetworkContactCard(
                        member = member, onClick = { onOpenMember(member.entity.id) })
                }
            }
        }
    }
}

@Composable
fun NetworkHeroCard(totalBalance: Double, memberCount: Int, pendingCount: Int) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NexTheme.spacing.xxl)
            .padding(top = NexTheme.spacing.screenPadding, bottom = NexTheme.spacing.md),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.background.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Box(
            modifier = Modifier.background(
                Brush.radialGradient(
                    colors = listOf(
                        NexTheme.colors.primary.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    radius = 800f
                )
            ).padding(NexTheme.spacing.xxl)
        ) {
            Column {
                Text(
                    text = "Outstanding Balance",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(NexTheme.spacing.itemGap))
                Text(
                    text = "৳%,.0f".format(abs(totalBalance)),
                    style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1).sp),
                    color = if (totalBalance >= 0) NexTheme.colors.success else NexTheme.colors.error,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(NexTheme.spacing.xxl))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricInfo(label = "Members", value = memberCount.toString(), color = NexTheme.colors.textPrimary)
                    MetricInfo(label = "Active", value = (memberCount - pendingCount).toString(), color = NexTheme.colors.success)
                    MetricInfo(label = "Pending", value = pendingCount.toString(), color = NexTheme.colors.warning)
                }
            }
        }
    }
}

@Composable
private fun MetricInfo(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun NetworkSearchAndFilter(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(NexTheme.radius.md))
                .border(
                    1.dp,
                    NexTheme.colors.border.copy(alpha = 0.5f),
                    RoundedCornerShape(NexTheme.radius.md)
                ),
            placeholder = {
                Text(
                    "Search workspace...",
                    color = NexTheme.colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search, null, tint = NexTheme.colors.textSecondary, modifier = Modifier.size(18.dp)
                )
            },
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
            val categories = listOf("All", "Client", "Event", "CCTV", "Vendor", "Team")
            items(categories) { category ->
                val selected = selectedCategory == category
                Surface(
                    onClick = { onCategorySelect(category) },
                    shape = RoundedCornerShape(NexTheme.radius.sm),
                    color = if (selected) NexTheme.colors.primary.copy(alpha = 0.1f) else NexTheme.colors.card.copy(alpha = 0.4f),
                    border = if (selected) BorderStroke(
                        1.dp, NexTheme.colors.primary.copy(alpha = 0.3f)
                    ) else BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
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
fun NetworkContactCard(
    member: NetworkMemberUiModel, onClick: () -> Unit
) {
    val balanceColor = if (member.balance > 0) NexTheme.colors.success else NexTheme.colors.error

    Surface(
        modifier = Modifier
            .padding(horizontal = NexTheme.spacing.xxl)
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
            // Avatar with Presence Status
            Box {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NexTheme.colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = member.entity.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NexTheme.colors.primary
                    )
                }

                // Presence dot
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
                            .background(if (member.balance != 0.0) NexTheme.colors.warning else NexTheme.colors.success)
                    )
                }
            }

            // Name + Role/Company
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.entity.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = NexTheme.colors.textPrimary,
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)
                ) {
                    Text(
                        text = member.entity.jobTitle ?: member.entity.relationshipType,
                        style = MaterialTheme.typography.labelMedium,
                        color = NexTheme.colors.textMuted
                    )
                    member.entity.companyName?.let { companyName ->
                        Box(
                            modifier = Modifier
                                .size(2.dp)
                                .clip(CircleShape)
                                .background(NexTheme.colors.border)
                        )
                        Text(
                            text = companyName,
                            style = MaterialTheme.typography.labelMedium,
                            color = NexTheme.colors.textMuted,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NexTheme.spacing.xs))

                // Compact Tags
                Row(horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)) {
                    TagPill(text = member.entity.relationshipType, color = NexTheme.colors.primary)
                    member.entity.tags.firstOrNull()?.let { TagPill(text = it, color = NexTheme.colors.textMuted) }
                }
            }

            // Balance + Last Interaction
            Column(horizontalAlignment = Alignment.End) {
                if (member.balance != 0.0) {
                    Text(
                        text = "৳%,.0f".format(abs(member.balance)),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = balanceColor
                    )
                }

                Text(
                    text = if (member.balance != 0.0) "Due" else "Active",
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(NexTheme.colors.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PersonAdd,
                null,
                modifier = Modifier.size(40.dp),
                tint = NexTheme.colors.primary.copy(alpha = 0.4f)
            )
        }
        Text(
            "Your network is empty",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = NexTheme.colors.textSecondary
        )
        Text(
            "Start adding contacts to track your financial relationships.",
            style = MaterialTheme.typography.bodySmall,
            color = NexTheme.colors.textMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = NexTheme.spacing.huge)
        )
    }
}

@Composable
fun LoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(NexTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.itemGap)
    ) {
        repeat(6) {
            SkeletonLoader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(NexTheme.radius.xl))
            )
        }
    }
}

