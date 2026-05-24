package com.nazrul.nextrack.features.work


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.AppFAB
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTheme.colors
import com.nazrul.nextrack.features.dashboard.formatToBDT
import com.nazrul.nextrack.features.work.components.CompactProjectRow

@Composable
fun WorkScreen(
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToProjectDetails: (Long) -> Unit = {},
    onNavigateToAllProjects: () -> Unit = {},
    viewModel: WorkViewModel = hiltViewModel()
) {
    val thisMonthProjects by viewModel.thisMonthProjects.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    // Sort: today's active projects first, then by date descending
    val todayStart = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayEnd = remember { todayStart + 86_400_000L }

    val sortedProjects = remember(thisMonthProjects, todayStart) {
        thisMonthProjects.sortedWith(
            compareByDescending<com.nazrul.nextrack.core.domain.model.WorkLog> { log ->
                // Today's active/in-progress projects get highest priority
                log.date in todayStart until todayEnd &&
                    log.status in listOf("In Progress", "Confirmed", "Pending")
            }.thenByDescending { it.date }
        )
    }

    val colors = colors
    val spacing = NexTheme.spacing

    NexTrackScaffold(
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = 80.dp)) {
                AppFAB(
                    onClick = { onNavigateToAddWork(System.currentTimeMillis()) },
                    icon = Icons.Default.Add,
                    label = "New"
                )
            }
        }) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = spacing.screenPadding, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.sm),
                    shape = RoundedCornerShape(NexTheme.radius.md),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = colors.surface
                    ),
                    elevation = CardDefaults.elevatedCardElevation(
                        defaultElevation = 2.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.lg)
                    ) {

                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Projects Overview",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )

                                Text(
                                    text = "Track your workflow performance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = colors.primary.copy(alpha = 0.12f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Analytics,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Stats Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {

                            StatItem(
                                modifier = Modifier.weight(1f),
                                title = "Active",
                                value = stats.activeCount.toString(),
                                color = colors.primary
                            )

                            StatItem(
                                modifier = Modifier.weight(1f),
                                title = "Pending",
                                value = stats.pendingCount.toString(),
                                color = colors.warning
                            )

                            StatItem(
                                modifier = Modifier.weight(1f),
                                title = "Done",
                                value = stats.completedCount.toString(),
                                color = colors.success
                            )

                            StatItem(
                                modifier = Modifier.weight(1f),
                                title = "Total",
                                value = stats.totalProjects.toString(),
                                color = colors.textSecondary
                            )
                        }

                        // Profit Section
                        if (stats.totalProfit != 0.0) {

                            HorizontalDivider(
                                color = colors.divider.copy(alpha = 0.6f),
                                thickness = 1.dp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Total Profit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )

                                    Text(
                                        text = stats.totalProfit.formatToBDT(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (stats.totalProfit >= 0)
                                            colors.success
                                        else
                                            colors.error
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.primary.copy(alpha = 0.08f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 10.dp
                                        ),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "This Month",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )

                                        Text(
                                            text = "${sortedProjects.size}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )

                                        Text(
                                            text = "Projects",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // This month header + All Projects link
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "This Month",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Row(
                        Modifier.clickable { onNavigateToAllProjects() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "All Projects",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary
                        )
                        Icon(
                            Icons.Default.ChevronRight,
                            null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // This month's projects
            if (sortedProjects.isEmpty()) {
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.huge),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No projects this month",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                items(sortedProjects, key = { it.id }) { log ->
                    val client = clients.find { it.id == log.networkEntityId }
                    CompactProjectRow(
                        log = log,
                        client = client,
                        onClick = { onNavigateToProjectDetails(log.id) },
                        onStatusChange = { viewModel.updateStatus(log, it) },
                        onDelete = { viewModel.deleteWorkLog(log) })
                }
            }
        }
    }
}

@Composable
private fun StatLabel(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    val colors = colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
    }
}


@Composable
private fun StatItem(
    modifier: Modifier = Modifier, title: String, value: String, color: Color
) {
    Surface(
        modifier = modifier, shape = RoundedCornerShape(22.dp), color = colors.surface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = color, shape = CircleShape
                    )
            )

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Text(
                text = title, style = MaterialTheme.typography.labelMedium, color = colors.textMuted
            )
        }
    }
}