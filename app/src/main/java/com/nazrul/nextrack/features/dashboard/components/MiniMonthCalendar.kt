package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MiniMonthCalendar(
    workDateKeys: Set<String>,
    modifier: Modifier = Modifier
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    val calendar = remember { Calendar.getInstance() }

    val currentMonth = remember {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            .format(calendar.time)
    }

    val today = remember {
        calendar.get(Calendar.DAY_OF_MONTH)
    }

    val daysInMonth = remember {
        calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val progress = remember(workDateKeys) {
        ((workDateKeys.size / daysInMonth.toFloat()) * 100)
            .toInt()
            .coerceIn(0, 100)
    }

    val streak = remember(workDateKeys) {
        calculateStreak(workDateKeys)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {

        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.06f),
                            colors.surface,
                            colors.surface
                        )
                    )
                )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {

                // =========================
                // Header
                // =========================

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {

                        Text(
                            text = "Work Activity",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary
                        )

                        Text(
                            text = currentMonth,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }

                    StreakChip(streak = streak)
                }

                // =========================
                // Stats
                // =========================

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {

                    ModernInsightCard(
                        modifier = Modifier.weight(1f),
                        title = "Active",
                        value = workDateKeys.size.toString(),
                        icon = {
                            Icon(
                                Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    ModernInsightCard(
                        modifier = Modifier.weight(1f),
                        title = "Today",
                        value = today.toString()
                    )

                    ModernInsightCard(
                        modifier = Modifier.weight(1f),
                        title = "Progress",
                        value = "$progress%"
                    )
                }

                // =========================
                // Week Labels
                // =========================

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                        Text(
                            text = it,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }

                // =========================
                // Calendar Grid
                // =========================

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.height(240.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = false
                ) {

                    items((1..daysInMonth).toList()) { day ->

                        val dateKey = remember(day) {
                            buildDateKey(day)
                        }

                        ActivityDay(
                            day = day,
                            active = workDateKeys.contains(dateKey),
                            isToday = day == today
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityDay(
    day: Int,
    active: Boolean,
    isToday: Boolean
) {

    val colors = NexTheme.colors

    val backgroundColor by animateColorAsState(
        targetValue = when {
            isToday -> colors.primary
            active -> colors.success.copy(alpha = 0.18f)
            else -> colors.surfaceVariant
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "calendar_day"
    )

    val textColor = when {
        isToday -> Color.White
        active -> colors.success
        else -> colors.textMuted
    }

    val borderColor = when {
        isToday -> Color.Transparent
        active -> colors.success.copy(alpha = 0.25f)
        else -> Color.Transparent
    }

    Surface(
        modifier = Modifier.aspectRatio(1f),
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = borderColor
        )
    ) {

        Box(
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = day.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active || isToday) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
                color = textColor
            )
        }
    }
}

@Composable
private fun ModernInsightCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null
) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceVariant.copy(alpha = 0.7f)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            icon?.invoke()

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun StreakChip(streak: Int) {

    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Surface(
        shape = CircleShape,
        color = colors.success.copy(alpha = 0.12f)
    ) {

        Row(
            modifier = Modifier.padding(
                horizontal = spacing.md,
                vertical = spacing.sm
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = colors.success,
                modifier = Modifier.size(16.dp)
            )

            Text(
                text = "$streak Day Streak",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.success
            )
        }
    }
}

private fun buildDateKey(day: Int): String {

    val calendar = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, day)
    }

    return buildString {
        append(calendar.get(Calendar.YEAR))
        append("-")
        append(calendar.get(Calendar.MONTH))
        append("-")
        append(calendar.get(Calendar.DAY_OF_MONTH))
    }
}

private fun calculateStreak(
    workDateKeys: Set<String>
): Int {

    return minOf(workDateKeys.size, 30)
}