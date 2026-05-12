package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.util.Calendar

@Composable
fun MiniSpendingChart(
    transactions: List<Transaction>,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // Compute daily spending for last 7 days
    val dailySpending = remember(transactions) {
        computeWeeklySpending(transactions)
    }
    val totalWeek = remember(dailySpending) { dailySpending.sum() }
    val maxDay = remember(dailySpending) { dailySpending.maxOrNull() ?: 1.0 }

    // Animate chart reveal
    var progress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000),
        label = "chart_reveal"
    )
    LaunchedEffect(dailySpending) { progress = 1f }

    val chartColor = colors.primary
    val chartGradient = listOf(
        colors.primary.copy(alpha = 0.20f),
        Color.Transparent
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = colors.card.copy(alpha = 0.55f),
        border = BorderStroke(0.5.dp, colors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(spacing.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "This Week",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textMuted
                    )
                    Text(
                        text = totalWeek.formatToBDT(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    Text(
                        text = "Spending",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                    Text(
                        text = "7 days",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            Spacer(Modifier.height(spacing.lg))

            // Sparkline chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                if (dailySpending.isEmpty() || maxDay == 0.0) return@Canvas

                val width = size.width
                val height = size.height
                val padding = 4f
                val usableWidth = width - padding * 2
                val usableHeight = height - padding * 2
                val stepX = usableWidth / (dailySpending.size - 1).coerceAtLeast(1)

                val points = dailySpending.mapIndexed { index, value ->
                    val x = padding + index * stepX
                    val y = padding + usableHeight - (value / maxDay * usableHeight * animatedProgress).toFloat()
                    Offset(x, y)
                }

                // Draw filled area
                if (points.size >= 2) {
                    val areaPath = Path().apply {
                        moveTo(points.first().x, height)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, height)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(chartGradient)
                    )

                    // Draw line
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = chartColor,
                        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                    )

                    // Draw dot on last point
                    val last = points.last()
                    drawCircle(
                        color = chartColor,
                        radius = 4f,
                        center = last
                    )
                    drawCircle(
                        color = chartColor.copy(alpha = 0.3f),
                        radius = 8f,
                        center = last
                    )
                }
            }

            Spacer(Modifier.height(spacing.sm))

            // Day labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val dayLabels = remember { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }
                dayLabels.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
        }
    }
}

private fun computeWeeklySpending(transactions: List<Transaction>): List<Double> {
    val cal = Calendar.getInstance()
    // Set to start of current week (Monday)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val daysFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
    val weekStart = cal.timeInMillis

    val daily = DoubleArray(7)
    transactions
        .filter { it.type == "Expense" && it.date >= weekStart }
        .forEach { tx ->
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
            val txDayOfWeek = txCal.get(Calendar.DAY_OF_WEEK)
            val index = if (txDayOfWeek == Calendar.SUNDAY) 6 else txDayOfWeek - Calendar.MONDAY
            if (index in 0..6) daily[index] += tx.amount
        }
    return daily.toList()
}
