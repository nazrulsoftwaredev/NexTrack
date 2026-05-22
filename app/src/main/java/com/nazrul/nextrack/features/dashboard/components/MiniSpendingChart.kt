package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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

    val dailySpending = remember(transactions) {
        computeWeeklySpending(transactions)
    }

    val totalWeek = remember(dailySpending) { dailySpending.sum() }
    val maxDay = remember(dailySpending) { dailySpending.maxOrNull() ?: 1.0 }

    var progress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000),
        label = "chart_reveal"
    )
    LaunchedEffect(dailySpending) { progress = 1f }

    // 👇 INTERACTION STATE
    var selectedIndex by remember { mutableFloatStateOf(-1f) }
    var isInteracting by remember { mutableStateOf(false) }

    val dayLabels = remember { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(spacing.cardPadding)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (selectedIndex >= 0) {
                            val amount = dailySpending.getOrNull(selectedIndex.toInt()) ?: 0.0
                            "৳${amount.formatToBDT().removePrefix("৳")}"
                        } else "This Week",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selectedIndex >= 0) colors.error else colors.textMuted,
                        fontWeight = if (selectedIndex >= 0) FontWeight.Bold else FontWeight.Normal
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
                        text = if (selectedIndex >= 0)
                            dayLabels[selectedIndex.toInt()]
                        else "Spending",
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

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .pointerInput(dailySpending) {
                        detectDragGestures(
                            onDragStart = { isInteracting = true },
                            onDragEnd = { isInteracting = false },
                            onDragCancel = { isInteracting = false },
                            onDrag = { change, _ ->
                                val width: Float = size.width.toFloat()
                                val stepX = width / (dailySpending.size - 1).coerceAtLeast(1)

                                val x = change.position.x.coerceIn(0f, width)
                                val index = (x / stepX + 0.5f).toInt().coerceIn(0, dailySpending.lastIndex)

                                selectedIndex = index.toFloat()
                            }
                        )
                    }
                    .pointerInput(dailySpending) {
                        detectTapGestures(
                            onPress = {
                                isInteracting = true
                                tryAwaitRelease()
                                isInteracting = false
                            },
                            onTap = { offset ->
                                val width: Float = size.width.toFloat()
                                val stepX = width / (dailySpending.size - 1).coerceAtLeast(1)
                                val index = (offset.x / stepX + 0.5f).toInt().coerceIn(0, dailySpending.lastIndex)
                                selectedIndex = index.toFloat()
                            }
                        )
                    }
            ) {
                if (dailySpending.isEmpty() || maxDay == 0.0) return@Canvas

                val width = size.width
                val height = size.height
                val padding = 6f

                val usableWidth = width - padding * 2
                val usableHeight = height - padding * 2
                val stepX = usableWidth / (dailySpending.size - 1).coerceAtLeast(1)

                val points = dailySpending.mapIndexed { index, value ->
                    val x = padding + index * stepX
                    val y = padding + usableHeight -
                            (value / maxDay * usableHeight * animatedProgress).toFloat()
                    Offset(x, y)
                }

                val chartColor = colors.error

                if (points.size >= 2) {

                    // AREA
                    val areaPath = Path().apply {
                        moveTo(points.first().x, height)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, height)
                        close()
                    }

                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            listOf(
                                colors.error.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )

                    // LINE (slightly dim when interacting)
                    val lineAlpha = if (isInteracting) 0.6f else 1f

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }

                    drawPath(
                        path = linePath,
                        color = chartColor.copy(alpha = lineAlpha),
                        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                    )

                    // ALL DOTS (subtle)
                    points.forEach {
                        drawCircle(
                            color = chartColor.copy(alpha = 0.15f),
                            radius = 3f,
                            center = it
                        )
                    }

                    // SELECTED HIGHLIGHT
                    val index = selectedIndex.toInt()
                    if (index in points.indices) {
                        val p = points[index]

                        drawCircle(
                            color = chartColor,
                            radius = 5f,
                            center = p
                        )

                        drawCircle(
                            color = chartColor.copy(alpha = 0.25f),
                            radius = 10f,
                            center = p
                        )

                        // vertical guide line
                        drawLine(
                            color = chartColor.copy(alpha = 0.2f),
                            start = Offset(p.x, 0f),
                            end = Offset(p.x, height),
                            strokeWidth = 1f
                        )
                    }
                }
            }

            Spacer(Modifier.height(spacing.sm))

            // clickable day labels (extra interactivity)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayLabels.forEachIndexed { i, day ->
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (i == selectedIndex.toInt())
                                colors.error
                            else colors.textMuted,
                            fontWeight = if (i == selectedIndex.toInt()) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .padding(4.dp)
                                .pointerInput(Unit) {
                                    detectTapGestures {
                                        selectedIndex = i.toFloat()
                                    }
                                }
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
