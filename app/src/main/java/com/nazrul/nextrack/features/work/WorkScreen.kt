package com.nazrul.nextrack.features.work

import androidx.compose.animation.*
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(
    onNavigateToAddWork: (Long) -> Unit = {},
    onNavigateToProjectDetails: (Long) -> Unit = {},
    viewModel: WorkViewModel = hiltViewModel()
) {
    val todayWork by viewModel.todayWorkLogs.collectAsState()
    val upcomingWork by viewModel.upcomingWorkLogs.collectAsState()
    val activeWork by viewModel.activeWorkLogs.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (!isLoading && !showContent) {
            delay(50)
            showContent = true
        }
    }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNavigateToAddWork(System.currentTimeMillis()) },
                containerColor = colors.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 80.dp),
                icon = { Icon(Icons.Default.Add, "Add") },
                text = { Text("New Project", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            // Layered radial glow background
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.none)
            ) {
                item { Spacer(Modifier.height(spacing.lg)) }

                // 1. Command Center Hero
                item {
                    StaggeredEntrance(visible = showContent, index = 0) {
                        WorkHeroCard(stats)
                    }
                }

                item { Spacer(Modifier.height(spacing.sectionGap)) }

                // 2. Today's Focus
                if (todayWork.isNotEmpty()) {
                    item {
                        StaggeredEntrance(visible = showContent, index = 1) {
                            SectionHeader(title = "Today's Focus", modifier = Modifier.padding(horizontal = spacing.xs))
                        }
                    }
                    items(todayWork, key = { "today_${it.id}" }) { log ->
                        val client = clients.find { it.id == log.networkEntityId }
                        StaggeredEntrance(visible = showContent, index = 2) {
                            CommandWorkCard(
                                log = log,
                                client = client,
                                onClick = { onNavigateToProjectDetails(log.id) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(spacing.sectionGap)) }
                }

                // 3. Active Projects (Horizontal)
                if (activeWork.isNotEmpty()) {
                    item {
                        StaggeredEntrance(visible = showContent, index = 3) {
                            SectionHeader(title = "In Progress", modifier = Modifier.padding(horizontal = spacing.xs))
                        }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenPadding),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(activeWork, key = { "active_${it.id}" }) { log ->
                                ActiveProjectMiniCard(
                                    log = log,
                                    onClick = { onNavigateToProjectDetails(log.id) }
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(spacing.sectionGap)) }
                }

                // 4. Upcoming
                item {
                    StaggeredEntrance(visible = showContent, index = 4) {
                        SectionHeader(title = "Upcoming Queue", modifier = Modifier.padding(horizontal = spacing.xs))
                    }
                }
                
                if (isLoading) {
                    items(3) {
                        SkeletonLoader(Modifier.fillMaxWidth().height(100.dp).padding(spacing.lg))
                    }
                } else if (upcomingWork.isEmpty()) {
                    item {
                        EmptyQueueState()
                    }
                } else {
                    items(upcomingWork, key = { "upcoming_${it.id}" }) { log ->
                        val client = clients.find { it.id == log.networkEntityId }
                        CommandWorkCard(
                            log = log,
                            client = client,
                            onClick = { onNavigateToProjectDetails(log.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkHeroCard(stats: WorkStats) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = colors.background.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Box(
            modifier = Modifier.background(
                Brush.radialGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    radius = 800f
                )
            ).padding(spacing.xxl)
        ) {
            Column {
                Text(
                    text = "Project Profit",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = "৳${stats.totalProfit.toInt()}",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Success400,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.height(spacing.xxl))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricInfo(label = "Revenue", value = "৳${stats.totalRevenue.toInt()}", color = Neutral100)
                    MetricInfo(label = "Active", value = stats.activeCount.toString(), color = Primary400)
                    MetricInfo(label = "Pending", value = stats.pendingCount.toString(), color = Warning400)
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
private fun CommandWorkCard(
    log: WorkLog,
    client: NetworkEntity?,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding, vertical = 6.dp),
        color = colors.surface.copy(alpha = 0.3f),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Priority Indicator
            Box(
                modifier = Modifier
                    .size(4.dp, 32.dp)
                    .clip(CircleShape)
                    .background(if (log.priority == "Emergency") Error400 else colors.primary.copy(alpha = 0.3f))
            )
            
            Spacer(Modifier.width(16.dp))
            
            Column(Modifier.weight(1f)) {
                Text(log.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary, maxLines = 1)
                Text("${client?.name ?: "Unknown"} • ${log.category}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
            
            Column(horizontalAlignment = Alignment.End) {
                val profit = log.income - log.expense
                Text("৳${profit.toInt()}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = if (profit >= 0) Success400 else Error400)
                Text(SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(log.date)), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
            
            Spacer(Modifier.width(12.dp))
            Icon(Icons.Default.ChevronRight, null, tint = colors.textMuted.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ActiveProjectMiniCard(log: WorkLog, onClick: () -> Unit) {
    val colors = NexTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.width(160.dp),
        color = colors.primary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.15f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { log.progress / 100f },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = colors.primary,
                trackColor = colors.primary.copy(alpha = 0.1f)
            )
            Spacer(Modifier.height(8.dp))
            Text("${log.progress}% Complete", style = MaterialTheme.typography.labelSmall, color = colors.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyQueueState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.CheckCircle, null, tint = NexTheme.colors.textMuted.copy(alpha = 0.3f), modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text("Queue is clear", color = NexTheme.colors.textMuted, style = MaterialTheme.typography.bodySmall)
    }
}
