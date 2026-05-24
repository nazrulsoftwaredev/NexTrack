package com.nazrul.nextrack.features.analytics.components.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.TrendPoint
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.analytics.state.TimeRange
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RevenueChart(
    trendData: List<TrendPoint>,
    timeRange: TimeRange,
    showExpense: Boolean,
    selectedIndex: Int,
    onToggleExpense: () -> Unit,
    onPointSelected: (Int) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        // Toggle row
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { if (showExpense) onToggleExpense() },
                shape = RoundedCornerShape(radius.full),
                color = if (!showExpense) colors.success.copy(alpha = 0.15f) else colors.surface.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (!showExpense) colors.success.copy(alpha = 0.4f) else Color.Transparent)
            ) {
                Text("Income", Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                    color = if (!showExpense) colors.success else colors.textSecondary)
            }
            Surface(
                onClick = { if (!showExpense) onToggleExpense() },
                shape = RoundedCornerShape(radius.full),
                color = if (showExpense) colors.error.copy(alpha = 0.15f) else colors.surface.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (showExpense) colors.error.copy(alpha = 0.4f) else Color.Transparent)
            ) {
                Text("Expense", Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                    color = if (showExpense) colors.error else colors.textSecondary)
            }
        }

        // Tooltip
        AnimatedVisibility(visible = selectedIndex in trendData.indices) {
            if (selectedIndex in trendData.indices) {
                val point = trendData[selectedIndex]
                val tooltipDate = remember(point.date, timeRange) {
                    val fmt = when (timeRange) {
                        TimeRange.WEEK -> SimpleDateFormat("EEEE, d MMM", Locale.getDefault())
                        TimeRange.MONTH -> SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                        TimeRange.QUARTER -> SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                        TimeRange.YEAR -> SimpleDateFormat("MMM yyyy", Locale.getDefault())
                    }
                    fmt.format(Date(point.date))
                }
                Surface(
                    shape = RoundedCornerShape(radius.md),
                    color = colors.surface.copy(alpha = 0.6f),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tooltipDate, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Text(
                            (if (showExpense) point.expense else point.income).formatToBDT(),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                            color = if (showExpense) colors.error else colors.success
                        )
                    }
                }
            }
        }

        // Chart canvas
        val lineColor = if (showExpense) colors.error else colors.success
        val data = trendData.map { if (showExpense) it.expense.toFloat() else it.income.toFloat() }
        val maxVal = data.maxOrNull()?.coerceAtLeast(1f) ?: 1f

        var animationPlayed by remember { mutableStateOf(false) }
        val animProgress by animateFloatAsState(
            targetValue = if (animationPlayed) 1f else 0f,
            animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "chart"
        )
        LaunchedEffect(trendData, showExpense) { animationPlayed = true }

        // Cached path
        val chartPath by remember(data, animProgress, maxVal) {
            derivedStateOf {
                // Path will be computed in Canvas with actual size; cache data snapshot
                data to animProgress
            }
        }

        Box(modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(trendData, showExpense) {
                detectTapGestures { offset ->
                    if (data.size > 1) {
                        val sp = size.width.toFloat() / (data.size - 1)
                        val idx = ((offset.x / sp) + 0.5f).toInt().coerceIn(0, data.size - 1)
                        onPointSelected(idx)
                    }
                }
            }
            .pointerInput(trendData, showExpense) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (data.size > 1) {
                        val sp = size.width.toFloat() / (data.size - 1)
                        val idx = ((change.position.x / sp) + 0.5f).toInt().coerceIn(0, data.size - 1)
                        onPointSelected(idx)
                    }
                }
            }
        ) {
            Canvas(Modifier.fillMaxSize().padding(horizontal = spacing.md, vertical = spacing.sm)) {
                if (data.size > 1) {
                    val w = size.width
                    val h = size.height
                    val sp = w / (data.size - 1)

                    val path = Path().apply {
                        data.forEachIndexed { i, v ->
                            val x = i * sp
                            val y = h - (v / maxVal * h * animProgress)
                            if (i == 0) moveTo(x, y)
                            else {
                                val prevX = (i - 1) * sp
                                val prevY = h - (data[i - 1] / maxVal * h * animProgress)
                                cubicTo((prevX + x) / 2, prevY, (prevX + x) / 2, y, x, y)
                            }
                        }
                    }

                    drawPath(path, lineColor.copy(alpha = 0.15f), style = Stroke(spacing.sm.toPx(), cap = StrokeCap.Round))
                    drawPath(path, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))

                    val fill = Path().apply { addPath(path); lineTo(w, h); lineTo(0f, h); close() }
                    drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.15f), Color.Transparent)))

                    if (selectedIndex in data.indices) {
                        val sx = selectedIndex * sp
                        val sy = h - (data[selectedIndex] / maxVal * h * animProgress)
                        drawCircle(lineColor, 8.dp.toPx(), Offset(sx, sy))
                        drawCircle(Color.White, 4.dp.toPx(), Offset(sx, sy))
                    }
                }
            }
        }

        // X-axis labels — smart formatting based on time range
        if (trendData.isNotEmpty()) {
            val labels = remember(trendData, timeRange) { formatChartLabels(trendData, timeRange) }
            Row(Modifier.fillMaxWidth().padding(horizontal = spacing.md), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
        }
    }
}

private fun formatChartLabels(data: List<TrendPoint>, range: TimeRange): List<String> {
    val formatter = when (range) {
        TimeRange.WEEK -> SimpleDateFormat("EEE", Locale.getDefault())      // Mon, Tue, Wed...
        TimeRange.MONTH -> SimpleDateFormat("d", Locale.getDefault())       // 1, 2, 3...
        TimeRange.QUARTER -> SimpleDateFormat("MMM", Locale.getDefault())   // Jan, Feb, Mar...
        TimeRange.YEAR -> SimpleDateFormat("MMM", Locale.getDefault())      // Jan, Feb, Mar...
    }

    // For 7D show all labels, for others show adaptive density
    val maxLabels = when (range) {
        TimeRange.WEEK -> 7
        TimeRange.MONTH -> 6
        TimeRange.QUARTER -> 6
        TimeRange.YEAR -> 6
    }

    if (data.size <= maxLabels) {
        return data.map { formatter.format(Date(it.date)) }
    }

    // Pick evenly spaced indices including first and last
    val step = (data.size - 1).toFloat() / (maxLabels - 1)
    return (0 until maxLabels).map { i ->
        val idx = (i * step).toInt().coerceAtMost(data.size - 1)
        formatter.format(Date(data[idx].date))
    }
}
