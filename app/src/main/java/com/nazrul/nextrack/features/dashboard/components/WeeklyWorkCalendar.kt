package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WeeklyWorkCalendar(
    workLogs: List<WorkLog>,
    onWorkClick: (WorkLog) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    
    val weekDays = remember {
        val calendar = Calendar.getInstance()
        // Start from Monday or Sunday? Let's go with current day and 6 days ahead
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
            .padding(vertical = 16.dp)
    ) {
        SectionHeader(
            title = "Weekly Schedule",
            modifier = Modifier.padding(horizontal = 24.dp),
            action = "View Full"
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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

        Spacer(modifier = Modifier.height(24.dp))

        if (selectedDayWorkLogs.isEmpty()) {
            EmptyWorkState()
        } else {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
    val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(date.time)
    val dayNumber = date.get(Calendar.DAY_OF_MONTH).toString()

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) Primary500 else Neutral800,
        label = "containerColor"
    )
    val contentColor = if (isSelected) Neutral950 else Neutral100

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    .background(if (isSelected) Primary500 else Primary400, CircleShape)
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Neutral850,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Primary500.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkOutline,
                    contentDescription = null,
                    tint = Primary500,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workLog.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Neutral100
                )
                Text(
                    text = "${workLog.category} • ${workLog.startTime?.toTimeStr() ?: "All day"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Neutral500
                )
            }
            
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Neutral600
            )
        }
    }
}

@Composable
private fun EmptyWorkState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No work scheduled for this day",
            style = MaterialTheme.typography.bodyMedium,
            color = Neutral500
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
