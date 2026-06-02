package com.nazrul.nextrack.features.work

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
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
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.AppHeroCard
import com.nazrul.nextrack.core.ui.components.AppMiniStatCard
import com.nazrul.nextrack.core.ui.components.AppSectionHeader
import com.nazrul.nextrack.features.work.components.CompactProjectRow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkScreen(
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToProjectDetails: (Long) -> Unit = {},
    onNavigateToAllProjects: (String?) -> Unit = {},
    userInitials: String = "U",
    userPhotoUrl: String? = null,
    onProfileClick: () -> Unit = {},
    viewModel: WorkViewModel = hiltViewModel()
) {

    val thisMonthProjects by viewModel.thisMonthProjects.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val recentMonths = viewModel.recentMonths
    val monthProjectCounts by viewModel.monthProjectCounts.collectAsStateWithLifecycle()

    val currentDate = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Projects",
                userInitials = userInitials,
                userPhotoUrl = userPhotoUrl,
                onProfileClick = onProfileClick,
                forceShowProfile = true
            )
        },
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
        }
    ) { padding ->
        WorkScreenContent(
            padding = padding,
            currentDate = currentDate,
            thisMonthProjects = thisMonthProjects,
            clients = clients,
            stats = stats,
            selectedMonth = selectedMonth,
            recentMonths = recentMonths,
            monthProjectCounts = monthProjectCounts,
            onMonthSelected = viewModel::selectMonth,
            onNavigateToAddWork = onNavigateToAddWork,
            onNavigateToProjectDetails = onNavigateToProjectDetails,
            onNavigateToAllProjects = onNavigateToAllProjects,
            onUpdateStatus = viewModel::updateStatus,
            onDeleteWorkLog = viewModel::deleteWorkLog
        )
    }
}

@Composable
fun WorkScreenContent(
    padding: PaddingValues,
    currentDate: String,
    thisMonthProjects: List<WorkLog>,
    clients: List<NetworkEntity>,
    stats: WorkStats,
    selectedMonth: MonthOption,
    recentMonths: List<MonthOption>,
    monthProjectCounts: Map<String, Int>,
    onMonthSelected: (MonthOption) -> Unit,
    onNavigateToAddWork: (Long) -> Unit,
    onNavigateToProjectDetails: (Long) -> Unit,
    onNavigateToAllProjects: (String?) -> Unit,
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
        thisMonthProjects.asSequence()
            .filterNot { it.isDeleted }
            .filter { it.status in listOf("In Progress", "Pending", "Confirmed") }
            .sortedWith(
                compareByDescending<WorkLog> { it.status == "In Progress" }
                    .thenByDescending { log -> log.date in todayStart until todayEnd }
                    .thenByDescending { it.date }
            )
            .toList()
    }
 
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(
            horizontal = spacing.screenPadding, vertical = spacing.sm
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
 
        /**
         * MONTH SELECTOR
         */
        item {
            MonthSelector(
                selectedMonth = selectedMonth,
                recentMonths = recentMonths,
                monthProjectCounts = monthProjectCounts,
                onMonthSelected = onMonthSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.xs)
            )
        }

        /**
         * HERO SECTION
         */
        item {
            AppHeroCard(
                title = "${selectedMonth.monthName} Dashboard",
                subtitle = "Manage projects professionally",
                icon = Icons.Rounded.Analytics,
                mainLabel = "Total Profit",
                mainValue = stats.totalProfit.formatToBDT(),
                badgeValue = projects.size.toString(),
                badgeLabel = "Projects"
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
                AppMiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Active",
                    value = stats.activeCount.toString(),
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    color = colors.primary,
                    onClick = { onNavigateToAllProjects("In Progress") }
                )

                AppMiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Pending",
                    value = stats.pendingCount.toString(),
                    icon = Icons.Rounded.PendingActions,
                    color = colors.warning,
                    onClick = { onNavigateToAllProjects("Pending") }
                )

                AppMiniStatCard(
                    modifier = Modifier.weight(1f),
                    title = "Done",
                    value = stats.completedCount.toString(),
                    icon = Icons.Rounded.TaskAlt,
                    color = colors.success,
                    onClick = { onNavigateToAllProjects("Completed") }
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
            AppSectionHeader(
                title = "Active Projects",
                action = "See All",
                onAction = { onNavigateToAllProjects(null) }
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
                    imageVector = Icons.AutoMirrored.Rounded.Assignment,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Text(
                text = "No projects available",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Create your first project to start tracking work progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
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
            selectedMonth = MonthOption("Jun 2026", "June", 2026, 0L, 0L),
            recentMonths = listOf(
                MonthOption("Jun 2026", "June", 2026, 0L, 0L),
                MonthOption("May 2026", "May", 2026, 0L, 0L),
                MonthOption("Apr 2026", "April", 2026, 0L, 0L),
                MonthOption("Mar 2026", "March", 2026, 0L, 0L),
                MonthOption("Feb 2026", "February", 2026, 0L, 0L),
                MonthOption("Jan 2026", "January", 2026, 0L, 0L)
            ),
            monthProjectCounts = mapOf("Jun 2026" to 2, "May 2026" to 1),
            onMonthSelected = {},
            onNavigateToAddWork = {},
            onNavigateToProjectDetails = {},
            onNavigateToAllProjects = {},
            onUpdateStatus = { _, _ -> },
            onDeleteWorkLog = {},
            padding = PaddingValues(),
            currentDate = "Monday, May 26"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyProjectsCardPreview() {
    NexTrackTheme {
        EmptyProjectsCard()
    }
}

@Composable
fun MonthSelector(
    selectedMonth: MonthOption,
    recentMonths: List<MonthOption>,
    monthProjectCounts: Map<String, Int>,
    onMonthSelected: (MonthOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        items(recentMonths) { month ->
            val isSelected = month.label == selectedMonth.label
            val projectCount = monthProjectCounts[month.label] ?: 0
            
            val backgroundColor by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.surface,
                label = "bgColor"
            )
            
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) colors.textOnPrimary else colors.textPrimary,
                label = "contentColor"
            )

            val borderColor = if (isSelected) Color.Transparent else colors.borderSubtle
            
            Surface(
                modifier = Modifier
                    .clickable { onMonthSelected(month) },
                shape = RoundedCornerShape(16.dp),
                color = backgroundColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = if (isSelected) 4.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        Text(
                            text = month.monthName.take(3),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                        Text(
                            text = month.year.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) contentColor.copy(alpha = 0.8f) else colors.textMuted
                        )
                    }
                    
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) colors.textOnPrimary.copy(alpha = 0.25f) else colors.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = projectCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) colors.textOnPrimary else colors.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
