package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.items.WorkItem
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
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
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
        }
    }

    val selectedDayWorkLogs = remember(selectedDateMillis, workLogs) {
        workLogs.filter { 
            isSameDay(it.date, selectedDateMillis) && 
            it.status != "Cancelled" 
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding,vertical = spacing.md)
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
            contentPadding = PaddingValues(horizontal = spacing.none),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            items(weekDays) { day ->
                val isPast = remember(day) {
                    val today = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    day.before(today)
                }

                DayItem(
                    date = day,
                    isSelected = isSameDay(day.timeInMillis, selectedDateMillis),
                    hasWork = workLogs.any { isSameDay(it.date, day.timeInMillis) && it.status != "Cancelled" },
                    enabled = !isPast,
                    onClick = { selectedDateMillis = day.timeInMillis })
            }
        }

        if (selectedDayWorkLogs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(spacing.lg))
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                selectedDayWorkLogs.forEach { workLog ->
                    WorkItem(
                        title = workLog.title,
                        category = workLog.category,
                        status = workLog.status,
                        onClick = { onWorkClick(workLog) },
                        id = workLog.id,
                        location = workLog.location
                    )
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
    enabled: Boolean,
    onClick: () -> Unit
) {
    val dayName = remember(date) { SimpleDateFormat("EEE", Locale.getDefault()).format(date.time) }
    val dayNumber = remember(date) { date.get(Calendar.DAY_OF_MONTH).toString() }
    val colors = NexTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "day_scale"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.card.copy(alpha = 0.2f)
            isSelected -> colors.primary
            hasWork -> colors.income
            else -> colors.card.copy(alpha = 0.6f)
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "day_container"
    )
    val contentColor = when {
        !enabled -> colors.textMuted.copy(alpha = 0.4f)
        isSelected -> colors.background
        hasWork -> colors.background
        else -> colors.textPrimary.copy(alpha = 0.6f)
    }
    val borderColor = when {
        !enabled -> colors.borderSubtle.copy(alpha = 0.1f)
        isSelected -> colors.primary.copy(alpha = 0.5f)
        hasWork -> colors.income.copy(alpha = 0.2f)
        else -> colors.borderSubtle
    }

    Surface(
        onClick = if (enabled) onClick else ({}),
        enabled = enabled,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(width = 46.dp, height = 64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.6f
            }) {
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
    return left.get(Calendar.YEAR) == right.get(Calendar.YEAR) && left.get(Calendar.DAY_OF_YEAR) == right.get(
        Calendar.DAY_OF_YEAR
    )
}

private fun Long.toTimeStr(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(this))
}

@Preview(showBackground = true)
@Composable
private fun WeeklyWorkCalendarPreview() {
    val sampleWorkLogs = listOf(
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
            title = "Garden Landscape",
            category = "Exterior",
            date = System.currentTimeMillis(),
            status = "Pending",
            income = 15000.0,
            paidAmount = 5000.0
        ), WorkLog(
            id = 3,
            networkEntityId = 1,
            title = "Interior Renovation",
            category = "Interior",
            date = System.currentTimeMillis() + 86400000, // Tomorrow
            status = "Confirmed",
            income = 30000.0,
            paidAmount = 10000.0
        ), WorkLog(
            id = 4,
            networkEntityId = 1,
            title = "Cancelled Project",
            category = "Interior",
            date = System.currentTimeMillis(),
            status = "Cancelled",
            income = 10000.0,
            paidAmount = 0.0
        )
    )

    NexTrackTheme {
        Surface(color = NexTheme.colors.background) {
            WeeklyWorkCalendar(workLogs = sampleWorkLogs, onWorkClick = {}, onViewAll = {})
        }
    }
}
