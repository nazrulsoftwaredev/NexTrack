package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WeeklyWorkCalendar(
    workLogs: List<WorkLog>,
    onWorkClick: (WorkLog) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDateMillis by remember { mutableStateOf(Calendar.getInstance().timeInMillis) }
    val spacing = NexTheme.spacing

    val weekDays = remember {
        (0..6).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset - 3) }
        }
    }

    val selectedDayWorkLogs = remember(selectedDateMillis, workLogs) {
        workLogs.filter { isSameDay(it.date, selectedDateMillis) }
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
            contentPadding = PaddingValues(horizontal = spacing.screenPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            items(weekDays) { day ->
                DayItem(
                    date = day,
                    isSelected = isSameDay(day.timeInMillis, selectedDateMillis),
                    hasWork = workLogs.any { isSameDay(it.date, day.timeInMillis) },
                    onClick = { selectedDateMillis = day.timeInMillis }
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.xl))

        if (selectedDayWorkLogs.isEmpty()) {
            EmptyWorkState()
        } else {
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.screenPadding)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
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
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 0.98f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "day_scale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else if (hasWork) colors.surface else colors.surface,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "day_container"
    )
    val contentColor = if (isSelected) colors.background else colors.textPrimary
    val borderColor = if (isSelected) colors.primary.copy(alpha = 0.35f) else if (hasWork) colors.primary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(NexTheme.radius.md),
            color = containerColor.copy(alpha = if (isSelected) 1f else 0.72f),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .size(width = 52.dp, height = 68.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = if (isSelected) 0.72f else 0.58f)
                )
                Text(
                    text = dayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (hasWork) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor
                )
            }
        }

        Box(
            modifier = Modifier
                .size(4.dp)
                .background(
                    if (hasWork) {
                        if (isSelected) colors.background else colors.primary
                    } else {
                        Color.Transparent
                    },
                    CircleShape
                )
        )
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
        color = colors.surface.copy(alpha = 0.66f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(spacing.md)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(colors.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BusinessCenter,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workLog.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                val timeStr = workLog.startTime?.toTimeStr() ?: "All day"
                Text(
                    text = "${workLog.category} • $timeStr",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun EmptyWorkState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NexTheme.spacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No work scheduled for this day",
            style = MaterialTheme.typography.bodyMedium,
            color = NexTheme.colors.textMuted
        )
    }
}

private fun isSameDay(millis: Long, otherMillis: Long): Boolean {
    val left = Calendar.getInstance().apply { timeInMillis = millis }
    val right = Calendar.getInstance().apply { timeInMillis = otherMillis }
    return left.get(Calendar.YEAR) == right.get(Calendar.YEAR) &&
        left.get(Calendar.DAY_OF_YEAR) == right.get(Calendar.DAY_OF_YEAR)
}

private fun Long.toTimeStr(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(this))
}
