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
            .padding(vertical = spacing.md)
    ) {
        SectionHeader(
            title = "Weekly Schedule",
            modifier = Modifier.padding(horizontal = spacing.xs),
            action = "View All",
            onAction = onViewAll
        )

        Spacer(modifier = Modifier.height(spacing.md))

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

        if (selectedDayWorkLogs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(spacing.lg))
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.screenPadding)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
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
        targetValue = when {
            isSelected -> colors.primary
            hasWork -> colors.primary.copy(alpha = 0.12f)
            else -> colors.card.copy(alpha = 0.6f)
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "day_container"
    )
    val contentColor = when {
        isSelected -> colors.background
        hasWork -> colors.primary
        else -> colors.textPrimary.copy(alpha = 0.6f)
    }
    val borderColor = when {
        isSelected -> colors.primary.copy(alpha = 0.5f)
        hasWork -> colors.primary.copy(alpha = 0.2f)
        else -> colors.borderSubtle
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(width = 46.dp, height = 64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayName,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.7f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dayNumber,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (hasWork || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor
            )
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
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = spacing.md, vertical = spacing.sm)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(colors.primary, CircleShape)
            )

            Spacer(modifier = Modifier.width(spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workLog.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = workLog.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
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
