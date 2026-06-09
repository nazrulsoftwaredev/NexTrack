package com.nazrul.nextrack.features.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.AppFAB
import com.nazrul.nextrack.core.ui.components.AppSearchBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.AppFilterSheet
import com.nazrul.nextrack.core.ui.components.FilterChipGroup
import com.nazrul.nextrack.core.ui.components.FilterSection
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkScreen(
    onNavigateToAddNetworkEntity: () -> Unit = {},
    onNavigateToMemberDetails: (Long) -> Unit = {},
    viewModel: NetworkViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val entities by viewModel.filteredEntities.collectAsStateWithLifecycle()
    val availableCategories by viewModel.availableCategories.collectAsStateWithLifecycle()
    val activeCategory by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val activeReliability by viewModel.reliabilityFilter.collectAsStateWithLifecycle()
    val sortBy by viewModel.sortBy.collectAsStateWithLifecycle()
    val searchQueryState by viewModel.searchQuery.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        delay(300)
        viewModel.onSearchQueryChange(searchQuery)
    }

    // Keep state search input in sync if cleared externally
    LaunchedEffect(searchQueryState) {
        if (searchQueryState.isEmpty() && searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }

    var showFilters by rememberSaveable { mutableStateOf(false) }

    NexTrackScaffold(
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = 80.dp)) {
                AppFAB(
                    onClick = onNavigateToAddNetworkEntity,
                    icon = Icons.Default.PersonAdd,
                    label = "Add Contact"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // Search and Filters Trigger Row in one single row!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search network...",
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconButton(
                    onClick = { showFilters = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (activeCategory != null || activeReliability != null || sortBy != "A to Z") colors.primary else colors.surfaceSecondary,
                        contentColor = if (activeCategory != null || activeReliability != null || sortBy != "A to Z") colors.background else colors.primary
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Filters",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Advanced Filters Bottom Modal Sheet
            if (showFilters) {
                var tempCategory by remember { mutableStateOf(activeCategory) }
                var tempReliability by remember { mutableStateOf(activeReliability) }
                var tempSortBy by remember { mutableStateOf(sortBy) }

                AppFilterSheet(
                    onDismiss = { showFilters = false },
                    onClear = {
                        viewModel.clearFilters()
                        showFilters = false
                    },
                    onApply = {
                        viewModel.setCategoryFilter(tempCategory)
                        viewModel.setReliabilityFilter(tempReliability)
                        viewModel.setSortBy(tempSortBy)
                        showFilters = false
                    },
                    title = "Filter Network"
                ) {
                    FilterSection("Relationship Type") {
                        FilterChipGroup(
                            items = availableCategories,
                            selected = tempCategory,
                            onSelect = { tempCategory = it },
                            labelOf = { it }
                        )
                    }

                    FilterSection("Reliability Level") {
                        FilterChipGroup(
                            items = listOf("High", "Medium", "Low"),
                            selected = tempReliability,
                            onSelect = { tempReliability = it },
                            labelOf = { "$it Trust" }
                        )
                    }

                    FilterSection("Sort By") {
                        FilterChipGroup(
                            items = listOf("A to Z", "Z to A", "Newest"),
                            selected = tempSortBy,
                            onSelect = { tempSortBy = it ?: "A to Z" },
                            labelOf = { it }
                        )
                    }
                }
            }

            // Main List (A to Z by default)
            if (entities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No contacts found",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textMuted
                        )
                        Text(
                            text = "Try refining search or clear active filters",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        horizontal = spacing.screenPadding,
                        vertical = spacing.md
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    items(entities, key = { it.id }) { contact ->
                        CleanNetworkItem(
                            entity = contact,
                            onClick = { onNavigateToMemberDetails(contact.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanNetworkItem(
    entity: NetworkEntity,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val avatarChar = entity.name.take(1).uppercase()
    val subtext = entity.jobTitle ?: entity.companyName ?: entity.relationshipType

    // Compute Reliability (Trust)
    val trustScore = entity.trustScore
    val interactionCount = entity.interactionCount
    val isRecentlyCreated = remember(entity.createdAt) {
        System.currentTimeMillis() - entity.createdAt < 7 * 24 * 60 * 60 * 1000L
    }
    val reliability = when {
        interactionCount >= 8 || trustScore >= 0.8f -> "High"
        interactionCount >= 4 || trustScore >= 0.5f -> "Medium"
        isRecentlyCreated -> "New"
        else -> "None"
    }
    val badgeBg = when (reliability) {
        "High" -> colors.success.copy(alpha = 0.12f)
        "Medium" -> colors.warning.copy(alpha = 0.12f)
        "New" -> colors.textMuted.copy(alpha = 0.1f)
        else -> Color.Transparent
    }
    val badgeText = when (reliability) {
        "High" -> colors.success
        "Medium" -> colors.warning
        "New" -> colors.textMuted
        else -> Color.Transparent
    }
    val badgeLabel = when (reliability) {
        "High" -> "High Trust"
        "Medium" -> "Medium Trust"
        "New" -> "New Contact"
        else -> ""
    }

    Surface(
        shape = RoundedCornerShape(radius.lg),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = spacing.md, vertical = spacing.md)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Sizing of left icon box matches WorkItem (40.dp, RoundedCornerShape(10.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.primary.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avatarChar,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
            }

            // Info Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entity.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                Text(
                    text = entity.phone,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            // Reliability Badge
            if (reliability != "None") {
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        color = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CleanNetworkItemPreview() {
    NexTrackTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            CleanNetworkItem(
                entity = NetworkEntity(
                    id = 1,
                    name = "Nazrul Islam",
                    relationshipType = "Client",
                    jobTitle = "Lead Android Developer",
                    companyName = "NexTrack Corp",
                    phone = "+8801700000000",
                    interactionCount = 10,
                    trustScore = 0.95f
                ),
                onClick = {}
            )
        }
    }
}
