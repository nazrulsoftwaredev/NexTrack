package com.nazrul.nextrack.features.work

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.TaskAlt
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppFAB
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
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

    WorkScreenContent(
        thisMonthProjects = thisMonthProjects,
        clients = clients,
        stats = stats,
        onNavigateToAddWork = onNavigateToAddWork,
        onNavigateToProjectDetails = onNavigateToProjectDetails,
        onNavigateToAllProjects = onNavigateToAllProjects,
        onUpdateStatus = viewModel::updateStatus,
        onDeleteWorkLog = viewModel::deleteWorkLog
    )
}

@Composable
fun WorkScreenContent(
    thisMonthProjects: List<WorkLog>,
    clients: List<NetworkEntity>,
    stats: WorkStats,
    onNavigateToAddWork: (Long) -> Unit,
    onNavigateToProjectDetails: (Long) -> Unit,
    onNavigateToAllProjects: () -> Unit,
    onUpdateStatus: (WorkLog, String) -> Unit,
    onDeleteWorkLog: (WorkLog) -> Unit
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val todayStart = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayEnd = remember(todayStart) {
        todayStart + 86_400_000L
    }

    val projects = remember(thisMonthProjects, todayStart, todayEnd) {

        thisMonthProjects.asSequence().filterNot { it.isDeleted }
            .sortedWith(compareByDescending<WorkLog> { log ->
                log.date in todayStart until todayEnd && log.status in listOf(
                    "In Progress", "Pending", "Confirmed"
                )
            }.thenByDescending { it.date }).toList()
    }

    NexTrackScaffold(
        floatingActionButton = {

            AppFAB(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 80.dp),
                onClick = {
                    onNavigateToAddWork(
                        System.currentTimeMillis()
                    )
                },
                icon = Icons.Default.Add,
                label = "New Project",
            )
        }) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(
                horizontal = spacing.screenPadding, vertical = spacing.sm
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {

            /**
             * HERO SECTION
             */
            item {

                HeroOverviewCard(
                    stats = stats, totalProjects = projects.size
                )
            }

            item {
                Spacer(modifier = Modifier.height(spacing.xs))
            }

            /**
             * QUICK STATS
             */
            item {

                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {

                    MiniStatCard(
                        modifier = Modifier.weight(1f),
                        title = "Active",
                        value = stats.activeCount.toString(),
                        icon = Icons.Rounded.Assignment,
                        color = colors.primary
                    )

                    MiniStatCard(
                        modifier = Modifier.weight(1f),
                        title = "Pending",
                        value = stats.pendingCount.toString(),
                        icon = Icons.Rounded.PendingActions,
                        color = colors.warning
                    )

                    MiniStatCard(
                        modifier = Modifier.weight(1f),
                        title = "Done",
                        value = stats.completedCount.toString(),
                        icon = Icons.Rounded.TaskAlt,
                        color = colors.success
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(spacing.md))
            }

            /**
             * SECTION HEADER
             */
            item {

                SectionHeader(
                    title = "Recent Projects", action = "See All", onClick = onNavigateToAllProjects
                )
            }

            /**
             * EMPTY STATE
             */
            if (projects.isEmpty()) {

                item {

                    EmptyProjectsCard()
                }
            }

            /**
             * PROJECT LIST
             */
            else {

                items(
                    items = projects, key = { it.id }) { log ->

                    val client = clients.find {
                        it.id == log.networkEntityId
                    }

                    CompactProjectRow(log = log, client = client, onClick = {
                        onNavigateToProjectDetails(log.id)
                    }, onStatusChange = {
                        onUpdateStatus(log, it)
                    }, onDelete = {
                        onDeleteWorkLog(log)
                    })
                }
            }

            item {
                Spacer(modifier = Modifier.height(120.dp))
            }
        }
    }
}

@Composable
private fun HeroOverviewCard(
    stats: WorkStats,
    totalProjects: Int
) {
    val cardShape = RoundedCornerShape(NexTheme.radius.xl)
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            // 1. We apply the gradient directly to the Surface shape wrapper
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.primary, colors.primary.copy(alpha = 0.85f))
                ),
                shape = cardShape
            ),
        shape = cardShape,
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            // --- TOP ROW ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                ) {
                    Text(
                        text = "Work Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = "Manage projects professionally",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.15f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(spacing.md)
                    )
                }
            }

            // --- DIVIDER ---
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.15f)
            )

            // --- BOTTOM ROW ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Total Profit",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f)
                    )

                    Spacer(modifier = Modifier.height(spacing.xxs))

                    Text(
                        text = stats.totalProfit.formatToBDT(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(spacing.md))

                // Projects Badge
                Surface(
                    shape = RoundedCornerShape(NexTheme.radius.lg),
                    color = Color.White.copy(alpha = 0.15f)
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = spacing.lg,
                            vertical = spacing.md
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = totalProjects.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            text = "Projects",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.xl),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 0.dp
        ),
        colors = CardDefaults.elevatedCardColors(
            containerColor = colors.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth() // 1. Make sure the column takes up the full width of the card
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally // 2. Centers the Surface and nested Column horizontally
        ) {

            Surface(
                shape = CircleShape,
                color = color.copy(alpha = 0.12f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.padding(spacing.sm)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally // 3. Centers the text layers relative to each other
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center // 4. Ensures the text itself is centered if it wraps
                )

                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center // 5. Ensures the text itself is centered if it wraps
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String, action: String, onClick: () -> Unit
) {

    val colors = NexTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = action, style = MaterialTheme.typography.labelLarge, color = colors.primary
            )

            Icon(
                imageVector = Icons.Default.ArrowOutward,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun EmptyProjectsCard() {

    val colors = NexTheme.colors

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = colors.surface
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Surface(
                shape = CircleShape, color = colors.primary.copy(alpha = 0.12f)
            ) {

                Icon(
                    imageVector = Icons.Rounded.Assignment,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Text(
                text = "No projects available",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )

            Text(
                text = "Create your first project to start tracking work progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkScreenPreview() {

    NexTrackTheme {

        WorkScreenContent(
            thisMonthProjects = listOf(
            WorkLog(
                id = 1,
                networkEntityId = 1,
                title = "Modern House Design",
                category = "Architecture",
                date = System.currentTimeMillis(),
                status = "In Progress",
                income = 50000.0,
                paidAmount = 20000.0
            ), WorkLog(
                id = 2,
                networkEntityId = 2,
                title = "Landscape Project",
                category = "Exterior",
                date = System.currentTimeMillis(),
                status = "Pending",
                income = 30000.0,
                paidAmount = 12000.0
            )
        ),
            clients = listOf(
                NetworkEntity(
                    id = 1, name = "John Doe", phone = "123456789", relationshipType = "Client"
                ), NetworkEntity(
                    id = 2, name = "Jane Smith", phone = "987654321", relationshipType = "Client"
                )
            ),
            stats = WorkStats(
                activeCount = 4, pendingCount = 2, completedCount = 8, totalProfit = 250000.0
            ),
            onNavigateToAddWork = {},
            onNavigateToProjectDetails = {},
            onNavigateToAllProjects = {},
            onUpdateStatus = { _, _ -> },
            onDeleteWorkLog = {})
    }
}