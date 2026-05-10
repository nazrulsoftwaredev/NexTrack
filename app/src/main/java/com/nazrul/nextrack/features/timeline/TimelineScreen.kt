package com.nazrul.nextrack.features.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TimelineScreen(
    viewModel: TimelineViewModel = hiltViewModel()
) {
    val entries by viewModel.filteredEntries.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val groupedEntries = remember(entries) {
        entries.groupBy { it.timestamp.toDateGroup() }
    }

    Scaffold(
        topBar = { TimelineHeader() },
        containerColor = Background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            TimelineFilterRow(
                selectedFilter = selectedFilter,
                onFilterSelected = viewModel::setFilter
            )

            if (isLoading) {
                TimelineSkeleton()
            } else if (entries.isEmpty()) {
                EmptyTimelineState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    groupedEntries.forEach { (dateGroup, entriesInGroup) ->
                        item(key = dateGroup) {
                            DateGroupHeader(dateGroup)
                        }
                        itemsIndexed(entriesInGroup, key = { _, entry -> entry.id }) { index, entry ->
                            ActivityRow(
                                entry = entry,
                                isLastInGroup = index == entriesInGroup.size - 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp)
    ) {
        Text(
            "Activity",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = OnBackground
        )
        Text(
            "Your recent financial history",
            style = MaterialTheme.typography.bodyMedium,
            color = OnBackground.copy(alpha = 0.5f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineFilterRow(
    selectedFilter: TimelineFilter,
    onFilterSelected: (TimelineFilter) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    selectedContainerColor = Primary,
                    selectedLabelColor = OnPrimary,
                    containerColor = SurfaceVariant.copy(alpha = 0.5f),
                    labelColor = OnSurface.copy(alpha = 0.6f)
                ),
                border = null,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
fun ActivityRow(entry: TimelineEntry, isLastInGroup: Boolean) {
    val (icon, tint) = when (entry.type) {
        "TRANSACTION" -> {
            if (entry.title.contains("Income", ignoreCase = true))
                Icons.Rounded.ArrowUpward to Success
            else
                Icons.Rounded.ArrowDownward to Error
        }
        "WORK" -> Icons.Rounded.WorkOutline to Primary
        "DUE" -> Icons.Rounded.AccessTime to Warning
        "TRANSFER_IN", "TRANSFER_OUT" -> Icons.Rounded.SwapHoriz to Primary
        else -> Icons.Rounded.Circle to OnSurface.copy(alpha = 0.4f)
    }

    val amount = remember(entry.content) {
        val match = Regex("৳[\\d,.]+").find(entry.content)
        match?.value
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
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
                        .background(OnSurface.copy(alpha = 0.05f))
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 24.dp)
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
                        color = OnSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${entry.type.lowercase().replaceFirstChar { it.uppercase() }} • ${entry.timestamp.toTimeStr()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnSurface.copy(alpha = 0.4f)
                    )
                }

                if (amount != null) {
                    Text(
                        text = amount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = if (tint == Success) Success else OnSurface
                    )
                }
            }
            
            if (entry.content.isNotBlank() && entry.type != "TRANSACTION") {
                 Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp),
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
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        color = OnSurface.copy(alpha = 0.4f),
        letterSpacing = 1.sp
    )
}

@Composable
fun TimelineSkeleton() {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        repeat(8) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonLoader(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(20.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonLoader(modifier = Modifier.width(120.dp).height(16.dp))
                    Spacer(modifier = Modifier.height(8.dp))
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
            tint = OnSurface.copy(alpha = 0.1f)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "No activity yet",
            style = MaterialTheme.typography.titleMedium,
            color = OnSurface.copy(alpha = 0.6f)
        )
        Text(
            "Transactions, dues, transfers, and work logs will appear here.",
            style = MaterialTheme.typography.bodySmall,
            color = OnSurface.copy(alpha = 0.4f),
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
