package com.nazrul.nextrack.features.work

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(
    onNavigateToAddWork: (Long) -> Unit = {},
    viewModel: WorkViewModel = hiltViewModel()
) {
    val workLogs by viewModel.filteredWorkLogs.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedStatus by viewModel.selectedStatus.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNavigateToAddWork(System.currentTimeMillis()) },
                containerColor = Primary500,
                contentColor = Color.Black,
                shape = RoundedCornerShape(NexTheme.radius.md),
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 80.dp),
                icon = { Icon(Icons.Default.Add, "Add") },
                text = { Text("New Project", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(bottom = 160.dp)
        ) {
            // 1. Overview Stats
            item {
                WorkStatsSection(stats)
            }

            // 2. Horizontal Date Calendar
            item {
                HorizontalCalendarStrip(
                    selectedDate = selectedDate,
                    onDateSelected = { viewModel.setSelectedDate(it) }
                )
            }

            // 3. Status Filters
            item {
                StatusFilterChips(
                    selectedStatus = selectedStatus,
                    onStatusSelected = { viewModel.setStatusFilter(it) }
                )
            }

            // 4. Work Cards
            if (isLoading) {
                items(5) {
                    SkeletonLoader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(NexTheme.spacing.lg)
                    )
                }
            } else if (workLogs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.WorkOff, null, tint = Neutral600, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("No projects found", color = Neutral500)
                        }
                    }
                }
            } else {
                items(workLogs, key = { it.id }) { log ->
                    val client = clients.find { it.id == log.networkEntityId }
                    WorkProjectCard(
                        log = log,
                        client = client,
                        onStatusChange = { newStatus -> viewModel.updateStatus(log, newStatus) },
                        onProgressChange = { newProgress -> viewModel.updateProgress(log, newProgress) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WorkStatsSection(stats: WorkStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard("Active", stats.activeCount.toString(), Primary400, Modifier.weight(1f))
        StatCard("Today", stats.todayCount.toString(), Accent400, Modifier.weight(1f))
        StatCard("Pending", stats.pendingCount.toString(), Warning400, Modifier.weight(1f))
        StatCard("Revenue", "৳${stats.totalRevenue.toInt()}", Success400, Modifier.weight(1.2f))
    }
}

@Composable
fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Neutral850,
        shape = RoundedCornerShape(NexTheme.radius.md),
        border = BorderStroke(1.dp, Neutral800)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral400)
        }
    }
}

@Composable
fun HorizontalCalendarStrip(selectedDate: Long, onDateSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance()
    val dates = remember {
        (0..14).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, offset - 3)
            cal.timeInMillis
        }
    }

    Column(Modifier.padding(vertical = 12.dp)) {
        Text("Schedule", style = MaterialTheme.typography.titleSmall, color = Neutral100, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(dates) { dateMillis ->
                val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
                val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
                val isSelected = isSameDay(dateMillis, selectedDate)

                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .clip(RoundedCornerShape(NexTheme.radius.md))
                        .background(if (isSelected) Primary500 else Neutral850)
                        .clickable { onDateSelected(dateMillis) }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(dayName, color = if (isSelected) Color.Black else Neutral400, style = MaterialTheme.typography.labelSmall)
                    Text(dayNum, color = if (isSelected) Color.Black else Neutral100, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (isSelected) {
                        Box(Modifier.size(4.dp).background(Color.Black, CircleShape).padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StatusFilterChips(selectedStatus: String, onStatusSelected: (String) -> Unit) {
    val statuses = listOf("All", "Scheduled", "In Progress", "Completed", "Urgent")
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(statuses) { status ->
            FilterChip(
                selected = selectedStatus == status,
                onClick = { onStatusSelected(status) },
                label = { Text(status) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Neutral850,
                    labelColor = Neutral400,
                    selectedContainerColor = Primary500.copy(alpha = 0.15f),
                    selectedLabelColor = Primary400
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedStatus == status,
                    borderColor = Neutral800,
                    selectedBorderColor = Primary500.copy(alpha = 0.5f)
                )
            )
        }
    }
}

@Composable
fun WorkProjectCard(
    log: WorkLog,
    client: NetworkEntity?,
    onStatusChange: (String) -> Unit,
    onProgressChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (log.status) {
        "Scheduled" -> Primary400
        "In Progress" -> Color(0xFFFFA500) // Orange
        "Completed" -> Success400
        "Urgent" -> Error400
        else -> Neutral400
    }

    val priorityColor = when (log.priority) {
        "High", "Emergency" -> Error400
        "Medium" -> Warning400
        else -> Success400
    }

    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Neutral850,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        border = BorderStroke(1.dp, if (log.priority == "Emergency") Error400.copy(alpha = 0.3f) else Neutral800)
    ) {
        Column(Modifier.padding(16.dp)) {
            // Header: Title and Status
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (log.priority == "Emergency") {
                            Icon(Icons.Default.Warning, null, tint = Error400, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = log.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Neutral100,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(text = log.category, style = MaterialTheme.typography.labelSmall, color = Neutral400)
                }
                
                Surface(
                    color = statusColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(NexTheme.radius.xs)
                ) {
                    Text(
                        text = log.status,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Middle: Client and Info
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Client Avatar
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Primary500.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = client?.name?.take(1)?.uppercase() ?: "?",
                        color = Primary400,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(Modifier.width(12.dp))
                
                Column(Modifier.weight(1f)) {
                    Text(client?.name ?: "Unknown Client", style = MaterialTheme.typography.bodyMedium, color = Neutral200, fontWeight = FontWeight.Medium)
                    if (log.location.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, null, tint = Neutral500, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(log.location, style = MaterialTheme.typography.labelSmall, color = Neutral500)
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(dateFormat.format(Date(log.date)), style = MaterialTheme.typography.labelSmall, color = Neutral400)
                    log.startTime?.let { startTime ->
                        Text(timeFormat.format(Date(startTime)), style = MaterialTheme.typography.bodySmall, color = Neutral100, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Progress Management
            if (log.status != "Completed") {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Progress", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                        Text("${log.progress}%", style = MaterialTheme.typography.labelSmall, color = Primary400, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    
                    // Smart Progress Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(25, 50, 75, 100).forEach { p ->
                            val isReached = log.progress >= p
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isReached) Primary500 else Neutral750)
                                    .clickable { onProgressChange(p) }
                            )
                        }
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Start", style = androidx.compose.ui.text.TextStyle(fontSize = 8.sp, color = Neutral600))
                        Text("Finish", style = androidx.compose.ui.text.TextStyle(fontSize = 8.sp, color = Neutral600))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Bottom: Financial and Quick Actions
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        Text("Budget", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                        Text("৳${log.income.toInt()}", style = MaterialTheme.typography.bodyMedium, color = Success400, fontWeight = FontWeight.Bold)
                    }
                    if (log.transportCost > 0) {
                        Column {
                            Text("Transport", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                            Text("৳${log.transportCost.toInt()}", style = MaterialTheme.typography.bodyMedium, color = Warning400, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionIcon(Icons.Outlined.Phone, Neutral400) { /* Call */ }
                    ActionIcon(Icons.Outlined.Chat, Neutral400) { /* WhatsApp */ }
                    ActionIcon(Icons.Outlined.Map, Neutral400) { /* Maps */ }
                    
                    if (log.status != "Completed") {
                        Button(
                            onClick = { onStatusChange("Completed") },
                            colors = ButtonDefaults.buttonColors(containerColor = Success400),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(NexTheme.radius.sm)
                        ) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp), tint = Color.Black)
                            Spacer(Modifier.width(4.dp))
                            Text("Complete", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionIcon(icon: ImageVector, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(NexTheme.radius.sm))
            .background(Neutral750)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
    }
}

fun isSameDay(t1: Long, t2: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = t1 }
    val cal2 = Calendar.getInstance().apply { timeInMillis = t2 }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}
