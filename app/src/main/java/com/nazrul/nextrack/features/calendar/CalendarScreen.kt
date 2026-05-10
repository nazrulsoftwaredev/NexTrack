package com.nazrul.nextrack.features.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.theme.Surface
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.OnSurface
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.platform.LocalLocale

@Composable
fun CalendarScreen(
    onDateSelected: (Long) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.selectedDate) {
        onDateSelected(uiState.selectedDate.timeInMillis)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            MonthNavigationHeader(
                selectedDate = uiState.selectedDate,
                onPreviousMonth = { viewModel.navigateMonth(-1) },
                onNextMonth = { viewModel.navigateMonth(1) },
                onTodayClick = { viewModel.goToToday() }
            )
        }
        
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    MonthGridView(
                        selectedDate = uiState.selectedDate,
                        workLogsByDate = uiState.workLogsByDate,
                        onDateSelected = { viewModel.onDateSelected(it) }
                    )
                }
            }
        }

        val selectedDateKey = "${uiState.selectedDate.get(Calendar.YEAR)}-${uiState.selectedDate.get(Calendar.MONTH)}-${uiState.selectedDate.get(Calendar.DAY_OF_MONTH)}"
        val logsForSelectedDate = uiState.workLogsByDate[selectedDateKey] ?: emptyList()

        item {
            DailySummary(
                date = uiState.selectedDate,
                logs = logsForSelectedDate
            )
        }

        if (logsForSelectedDate.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No work logs for this day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(logsForSelectedDate) { log ->
                AgendaRow(
                    workLog = log,
                    isLast = logsForSelectedDate.last() == log
                )
            }
        }
    }
}

@Composable
fun MonthNavigationHeader(
    selectedDate: Calendar,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTodayClick: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val monthFormat = remember(locale) { SimpleDateFormat("MMMM yyyy", locale) }
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = monthFormat.format(selectedDate.time),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Productivity Flow",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onTodayClick) {
                Icon(Icons.Default.Today, contentDescription = "Today", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun DailySummary(
    date: Calendar,
    logs: List<WorkLog>
) {
    val totalEarnings = logs.filter { it.status == "Completed" }.sumOf { it.income }
    val completedCount = logs.count { it.status == "Completed" }
    val pendingCount = logs.size - completedCount
    val locale = LocalLocale.current.platformLocale

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = SimpleDateFormat("EEEE, MMM dd", locale).format(date.time),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryItem(
                label = "Earned",
                value = "৳${totalEarnings.toInt()}",
                modifier = Modifier.weight(1.2f),
                color = MaterialTheme.colorScheme.primary
            )
            SummaryItem(
                label = "Completed",
                value = completedCount.toString(),
                modifier = Modifier.weight(1f)
            )
            SummaryItem(
                label = "Pending",
                value = pendingCount.toString(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SummaryItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun AgendaRow(
    workLog: WorkLog,
    isLast: Boolean
) {
    val locale = LocalLocale.current.platformLocale
    val timeFormat = remember(locale) { SimpleDateFormat("hh:mm a", locale) }
    val startTime = workLog.startTime?.let { timeFormat.format(Date(it)) } ?: "--:--"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Timeline part
        Column(
            modifier = Modifier.width(64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = startTime,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(
                        if (isLast) Color.Transparent 
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    )
            )
        }

        // Content part
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workLog.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = workLog.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                }
                
                if (workLog.status == "Completed") {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                if (workLog.income > 0) {
                    Text(
                        text = "৳${workLog.income.toInt()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MonthGridView(
    selectedDate: Calendar,
    workLogsByDate: Map<String, List<WorkLog>>,
    onDateSelected: (Calendar) -> Unit
) {
    val calendar = remember(selectedDate) {
        (selectedDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0-indexed starting Sunday

    Column {
        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Days
        var currentDay = 1
        for (week in 0..5) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (dayOfWeek in 0..6) {
                    if ((week == 0 && dayOfWeek < firstDayOfWeek) || currentDay > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1.2f))
                    } else {
                        val dayDate = (selectedDate.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, currentDay)
                        }
                        val isSelected = selectedDate.get(Calendar.DAY_OF_MONTH) == currentDay
                        val dateKey = "${dayDate.get(Calendar.YEAR)}-${dayDate.get(Calendar.MONTH)}-${dayDate.get(Calendar.DAY_OF_MONTH)}"
                        val logs = workLogsByDate[dateKey] ?: emptyList()
                        val hasLogs = logs.isNotEmpty()
                        
                        // Heatmap intensity based on log count
                        val logDensity = (logs.size * 0.2f).coerceAtMost(0.6f)
                        val primaryColor = MaterialTheme.colorScheme.primary

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.2f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    color = when {
                                        isSelected -> primaryColor
                                        hasLogs -> primaryColor.copy(alpha = 0.1f + logDensity)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onDateSelected(dayDate) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentDay.toString(),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                        currentDay++
                    }
                }
            }
            if (currentDay > daysInMonth) break
        }
    }
}
