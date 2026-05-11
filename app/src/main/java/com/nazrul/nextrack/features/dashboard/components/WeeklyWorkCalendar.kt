package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WeeklyWorkCalendar(
    workLogs: List<WorkLog>,
    onWorkClick: (WorkLog) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    val spacing = NexTheme.spacing
    
    val weekDays = remember {
        (0..6).map { i ->
            val day = Calendar.getInstance()
            day.add(Calendar.DAY_OF_YEAR, i)
            day
        }
    }

    val selectedDayWorkLogs = remember(selectedDate, workLogs) {
        workLogs.filter { isSameDay(it.date, selectedDate) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.lg)
    ) {
        SectionHeader(
            title = "Weekly Schedule",
            modifier = Modifier.padding(horizontal = spacing.xs),
            action = "View Full",
            onAction = onViewAll
        )
        
        Spacer(modifier = Modifier.height(spacing.lg))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = spacing.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)
        ) {
            items(weekDays) { day ->
                DayItem(
                    date = day,
                    isSelected = isSameDay(day, selectedDate),
                    hasWork = workLogs.any { isSameDay(it.date, day) },
                    onClick = { selectedDate = day }
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.xxl))

        if (selectedDayWorkLogs.isEmpty()) {
            EmptyWorkState()
        } else {
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.cardPadding)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
            ) {
                selectedDayWorkLogs.forEach { workLog ->
                    WorkLogSmallItem(workLog = workLog, onClick = { onWorkClick(workLog) })
                }
            }
        }
    }
}

@Composable
private fun DayItem(
    date: Calendar,
    isSelected: Boolean,
    hasWork: Boolean,
    onClick: () -> Unit
) {
    val dayName = remember(date) { SimpleDateFormat("EEE", Locale.getDefault()).format(date.time) }
    val dayNumber = remember(date) { date.get(Calendar.DAY_OF_MONTH).toString() }
    val colors = NexTheme.colors

    val containerColor = if (isSelected) colors.primary else colors.card
    val contentColor = if (isSelected) colors.background else colors.textPrimary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 64.dp)
                .clip(RoundedCornerShape(NexTheme.radius.md))
                .background(containerColor)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.6f)
                )
                Text(
                    text = dayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
        }
        
        if (hasWork) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(if (isSelected) colors.primary else colors.primary.copy(alpha = 0.6f), CircleShape)
            )
        } else {
            Spacer(modifier = Modifier.size(4.dp))
        }
    }
}

@Composable
private fun WorkLogSmallItem(
    workLog: WorkLog,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(spacing.lg)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.primary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BusinessCenter,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(spacing.lg))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workLog.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                val timeStr = workLog.startTime?.let { it.toTimeStr() } ?: "All day"
                Text(
                    text = "${workLog.category} • $timeStr",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
            
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.divider
            )
        }
    }
}

@Composable
private fun EmptyWorkState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NexTheme.spacing.xxl),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No work scheduled for this day",
            style = MaterialTheme.typography.bodyMedium,
            color = NexTheme.colors.textMuted
        )
    }
}

private fun isSameDay(millis: Long, cal: Calendar): Boolean {
    val workCal = Calendar.getInstance().apply { timeInMillis = millis }
    return isSameDay(workCal, cal)
}

private fun isSameDay(c1: Calendar, c2: Calendar): Boolean {
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

private fun Long.toTimeStr(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(this))
}
