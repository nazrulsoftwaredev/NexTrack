package com.nazrul.nextrack.features.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.items.WorkItem
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun CalendarScreen(
    onAddWorkLog: (Long) -> Unit = {},
    onOpenLog: (Long) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CalendarScreenContent(
        uiState = uiState,
        onAddWorkLog = onAddWorkLog,
        onOpenLog = onOpenLog,
        onToggleMonthExpansion = viewModel::toggleMonthExpansion,
        onNavigateMonth = viewModel::navigateMonth,
        onTodayClick = viewModel::goToToday,
        onDateSelected = viewModel::onDateSelected
    )
}

@Composable
fun CalendarScreenContent(
    uiState: CalendarUiState,
    onAddWorkLog: (Long) -> Unit = {},
    onOpenLog: (Long) -> Unit = {},
    onToggleMonthExpansion: () -> Unit = {},
    onNavigateMonth: (Int) -> Unit = {},
    onTodayClick: () -> Unit = {},
    onDateSelected: (Calendar) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    // Breathing Ambient Background Light (Matching Dashboard)
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "ambient_alpha"
    )

    val primaryColor = NexTheme.colors.primary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NexTheme.colors.background)
    ) {
        // Ambient glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(ambientAlpha)
                .graphicsLayer {
                    translationX = -300f
                    translationY = -200f
                }) {
            Spacer(modifier = Modifier
                .size(600.dp)
                .graphicsLayer { alpha = 0.4f }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            listOf(primaryColor, Color.Transparent)
                        )
                    )
                })
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
        ) {


            item {
                SummarySection(
                    modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding).padding(top = NexTheme.spacing.sm),
                    monthlyStats = uiState.monthlyStats
                )
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NexTheme.spacing.screenPadding)
                        // Horizontal swipe handler for month navigation (disables vertical swipe-to-hide gesture)
                        .pointerInput(Unit) {
                            var accumulatedDragX = 0f
                            var hasTriggered = false

                            detectHorizontalDragGestures(
                                onDragStart = {
                                    accumulatedDragX = 0f
                                    hasTriggered = false
                                },
                                onDragEnd = {
                                    hasTriggered = false
                                },
                                onDragCancel = {
                                    hasTriggered = false
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (hasTriggered) return@detectHorizontalDragGestures

                                    accumulatedDragX += dragAmount

                                    if (accumulatedDragX > 150f) {
                                        onNavigateMonth(-1)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        hasTriggered = true
                                    } else if (accumulatedDragX < -150f) {
                                        onNavigateMonth(1)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        hasTriggered = true
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(NexTheme.radius.xl),
                    color = NexTheme.colors.surface.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(NexTheme.spacing.screenPadding)) {
                        MonthNavigationHeader(
                            selectedDate = uiState.selectedDate,
                            onPreviousMonth = {
                                onNavigateMonth(-1)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onNextMonth = {
                                onNavigateMonth(1)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onTodayClick = {
                                onTodayClick()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            })
                        AnimatedVisibility(
                            visible = uiState.isMonthExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(NexTheme.spacing.itemGap))
                                MonthGridView(
                                    selectedDate = uiState.selectedDate,
                                    workLogsByDate = uiState.workLogsByDate,
                                    onDateSelected = {
                                        onDateSelected(it)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    })
                            }
                        }
                    }
                }
            }

            val selectedDateKey =
                "${uiState.selectedDate.get(Calendar.YEAR)}-${uiState.selectedDate.get(Calendar.MONTH)}-${
                    uiState.selectedDate.get(Calendar.DAY_OF_MONTH)
                }"
            val logsForSelectedDate =
                uiState.workLogsByDate[selectedDateKey]?.sortedBy { it.startTime } ?: emptyList()

            if (logsForSelectedDate.isEmpty()) {
                item {
                    EmptyState(
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding),
                        onAddWorkLog = { onAddWorkLog(uiState.selectedDate.timeInMillis) }
                    )
                }
            } else {
                item {
                    val isSelectedToday = isSameDay(uiState.selectedDate, Calendar.getInstance())
                    Text(
                        if (isSelectedToday) "Today" else SimpleDateFormat(
                            "EEEE, dd MMM",
                            LocalLocale.current.platformLocale
                        ).format(uiState.selectedDate.time),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = NexTheme.colors.textPrimary,
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding)
                    )
                }
                items(logsForSelectedDate, key = { it.id }) { log ->
                    WorkItem(
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.screenPadding),
                        title = log.title,
                        category = log.category,
                        status = log.status,
                        onClick = {
                            onOpenLog(log.id)
                        },
                        id = log.id,
                        location = log.location
                    )
                }
            }
        }
    }
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) && cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(
        Calendar.DAY_OF_YEAR
    )
}

@Composable
fun StatusCircularProgress(
    completed: Int,
    pendingPayment: Int,
    inProgress: Int,
    confirmed: Int,
    pending: Int,
    cancelled: Int,
    other: Int,
    total: Int,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 3.dp
) {
    val trackColor = NexTheme.colors.surfaceVariant
    val successColor = NexTheme.colors.success
    val pendingPaymentColor = Color(0xFF06B6D4) // Cyan
    val progressColor = NexTheme.colors.primary // Blue
    val confirmedColor = Color(0xFF8B5CF6) // Purple
    val pendingColor = Color(0xFFF59E0B) // Amber
    val cancelledColor = NexTheme.colors.error // Red
    val otherColor = Color(0xFF9CA3AF) // Gray

    Canvas(modifier = modifier) {
        val sizeMin = size.minDimension
        val strokeWidthPx = strokeWidth.toPx()
        val radius = (sizeMin - strokeWidthPx) / 2
        val centerOffset = Offset(size.width / 2, size.height / 2)

        // Draw track
        drawCircle(
            color = trackColor,
            radius = radius,
            center = centerOffset,
            style = Stroke(width = strokeWidthPx)
        )

        if (total > 0) {
            val completedSweep = (completed.toFloat() / total) * 360f
            val pendingPaymentSweep = (pendingPayment.toFloat() / total) * 360f
            val inProgressSweep = (inProgress.toFloat() / total) * 360f
            val confirmedSweep = (confirmed.toFloat() / total) * 360f
            val pendingSweep = (pending.toFloat() / total) * 360f
            val cancelledSweep = (cancelled.toFloat() / total) * 360f
            val otherSweep = (other.toFloat() / total) * 360f

            val topLeft = Offset((size.width - sizeMin + strokeWidthPx) / 2, (size.height - sizeMin + strokeWidthPx) / 2)
            val arcSize = Size(sizeMin - strokeWidthPx, sizeMin - strokeWidthPx)

            var startAngle = -90f

            if (completedSweep > 0f) {
                drawArc(
                    color = successColor,
                    startAngle = startAngle,
                    sweepAngle = completedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
                startAngle += completedSweep
            }

            if (pendingPaymentSweep > 0f) {
                drawArc(
                    color = pendingPaymentColor,
                    startAngle = startAngle,
                    sweepAngle = pendingPaymentSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
                startAngle += pendingPaymentSweep
            }

            if (inProgressSweep > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = startAngle,
                    sweepAngle = inProgressSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
                startAngle += inProgressSweep
            }

            if (confirmedSweep > 0f) {
                drawArc(
                    color = confirmedColor,
                    startAngle = startAngle,
                    sweepAngle = confirmedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
                startAngle += confirmedSweep
            }

            if (pendingSweep > 0f) {
                drawArc(
                    color = pendingColor,
                    startAngle = startAngle,
                    sweepAngle = pendingSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
                startAngle += pendingSweep
            }

            if (cancelledSweep > 0f) {
                drawArc(
                    color = cancelledColor,
                    startAngle = startAngle,
                    sweepAngle = cancelledSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
                startAngle += cancelledSweep
            }

            if (otherSweep > 0f) {
                drawArc(
                    color = otherColor,
                    startAngle = startAngle,
                    sweepAngle = otherSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    text: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun SummarySection(
    monthlyStats: SummaryStats,
    modifier: Modifier = Modifier
) {
    val successColor = NexTheme.colors.success
    val pendingPaymentColor = Color(0xFF06B6D4) // Cyan
    val progressColor = NexTheme.colors.primary // Blue
    val confirmedColor = Color(0xFF8B5CF6) // Purple
    val pendingColor = Color(0xFFF59E0B) // Amber
    val cancelledColor = NexTheme.colors.error // Red
    val otherColor = Color(0xFF9CA3AF) // Gray

    Surface(
        modifier = modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.background.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NexTheme.colors.primary.copy(alpha = 0.15f), Color.Transparent
                        ), radius = 800f
                    )
                )
                .padding(NexTheme.spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly Revenue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NexTheme.colors.textSecondary,
                        fontWeight = FontWeight.Normal
                    )

                    Spacer(modifier = Modifier.height(NexTheme.spacing.xs))

                    Text(
                        text = "৳${monthlyStats.totalEarnings.toInt()}",
                        style = MaterialTheme.typography.displaySmall,
                        color = NexTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Row 1: Completed / Pending Payment
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (monthlyStats.completedTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.completedTasks} Done",
                                    color = successColor
                                )
                            }
                            if (monthlyStats.pendingPaymentTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.pendingPaymentTasks} Unpaid",
                                    color = pendingPaymentColor
                                )
                            }
                        }
                        // Row 2: In Progress / Confirmed
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (monthlyStats.inProgressTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.inProgressTasks} Ongoing",
                                    color = progressColor
                                )
                            }
                            if (monthlyStats.confirmedTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.confirmedTasks} Confirmed",
                                    color = confirmedColor
                                )
                            }
                        }
                        // Row 3: Pending / Cancelled / Other
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (monthlyStats.pendingTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.pendingTasks} Pending",
                                    color = pendingColor
                                )
                            }
                            if (monthlyStats.cancelledTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.cancelledTasks} Cancelled",
                                    color = cancelledColor
                                )
                            }
                            if (monthlyStats.otherTasks > 0) {
                                LegendItem(
                                    text = "${monthlyStats.otherTasks} Other",
                                    color = otherColor
                                )
                            }
                        }
                        
                        // If all are 0 (no tasks)
                        if (monthlyStats.totalTasks == 0) {
                            Text(
                                text = "No tasks this month",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexTheme.colors.textMuted
                            )
                        }
                    }

                    StatusCircularProgress(
                        completed = monthlyStats.completedTasks,
                        pendingPayment = monthlyStats.pendingPaymentTasks,
                        inProgress = monthlyStats.inProgressTasks,
                        confirmed = monthlyStats.confirmedTasks,
                        pending = monthlyStats.pendingTasks,
                        cancelled = monthlyStats.cancelledTasks,
                        other = monthlyStats.otherTasks,
                        total = monthlyStats.totalTasks,
                        modifier = Modifier.size(44.dp),
                        strokeWidth = 3.5.dp
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(onAddWorkLog: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = NexTheme.spacing.huge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
    ) {
        Text(
            "Nothing planned today",
            style = MaterialTheme.typography.titleMedium,
            color = NexTheme.colors.textSecondary,
            fontWeight = FontWeight.SemiBold
        )
        TextButton(
            onClick = onAddWorkLog,
            contentPadding = PaddingValues(horizontal = NexTheme.spacing.xxl, vertical = NexTheme.spacing.sm)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(NexTheme.spacing.sm))
            Text(
                "Add Work Log",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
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
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE, dd MMM", locale) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = dateFormat.format(selectedDate.time),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = NexTheme.colors.textPrimary
            )
            Text(
                text = monthFormat.format(selectedDate.time),
                style = MaterialTheme.typography.labelSmall,
                color = NexTheme.colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onTodayClick, modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Today,
                    contentDescription = "Today",
                    tint = NexTheme.colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(NexTheme.spacing.xs))
            IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous", tint = NexTheme.colors.textSecondary)
            }
            IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = NexTheme.colors.textSecondary)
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
    val baseCalendar = remember(
        selectedDate.get(Calendar.MONTH),
        selectedDate.get(Calendar.YEAR)
    ) {
        (selectedDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val daysInMonth = baseCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = baseCalendar.get(Calendar.DAY_OF_WEEK) - 1

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        // WEEK LABELS
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {

            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = NexTheme.colors.textPrimary.copy(alpha = 0.3f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        var currentDay = 1

        for (week in 0..5) {

            Row(
                modifier = Modifier.fillMaxWidth()
            ) {

                for (dayOfWeek in 0..6) {

                    val isEmptyCell =
                        (week == 0 && dayOfWeek < firstDayOfWeek) ||
                                currentDay > daysInMonth

                    if (isEmptyCell) {

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(2.dp)
                        )

                    } else {

                        val dayDate = (baseCalendar.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, currentDay)
                        }

                        val isSelected = isSameDay(dayDate, selectedDate)

                        val dateKey =
                            "${dayDate.get(Calendar.YEAR)}-" +
                                    "${dayDate.get(Calendar.MONTH)}-" +
                                    dayDate.get(Calendar.DAY_OF_MONTH)

                        val logs = workLogsByDate[dateKey] ?: emptyList()

                        val hasLogs = logs.isNotEmpty()

                        val isFriday =
                            dayDate.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

                        val logDensity =
                            (logs.size * 0.2f).coerceAtMost(0.6f)

                        val primaryColor = NexTheme.colors.primary

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(2.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = RoundedCornerShape(
                                                NexTheme.radius.md
                                            ),
                                            ambientColor = primaryColor.copy(alpha = 0.4f),
                                            spotColor = primaryColor.copy(alpha = 0.4f)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(
                                    RoundedCornerShape(
                                        NexTheme.radius.md
                                    )
                                )
                                .background(
                                    when {
                                        isSelected -> primaryColor

                                        hasLogs -> {
                                            primaryColor.copy(
                                                alpha = 0.05f + logDensity
                                            )
                                        }

                                        isFriday -> {
                                            NexTheme.colors.error.copy(alpha = 0.05f)
                                        }

                                        else -> Color.Transparent
                                    }
                                )
                                .clickable {
                                    onDateSelected(dayDate)
                                },
                            contentAlignment = Alignment.Center
                        ) {

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {

                                Text(
                                    text = currentDay.toString(),
                                    color = if (isSelected) {
                                        Color.White
                                    } else {
                                        NexTheme.colors.textPrimary
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected || hasLogs) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    }
                                )

                                if (hasLogs) {

                                    Spacer(
                                        modifier = Modifier.height(4.dp)
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {

                                        logs.take(3).forEach { log ->

                                            val dotColor = when (log.status) {
                                                "Completed" -> NexTheme.colors.success
                                                "In Progress" -> primaryColor
                                                else -> Color(0xFFFFA500)
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            Color.White.copy(0.8f)
                                                        } else {
                                                            dotColor.copy(0.8f)
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        currentDay++
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CalendarScreenPreview() {
    val sampleDate = Calendar.getInstance()
    val dateKey = "${sampleDate.get(Calendar.YEAR)}-${sampleDate.get(Calendar.MONTH)}-${sampleDate.get(Calendar.DAY_OF_MONTH)}"

    val sampleWorkLogs = mapOf(
        dateKey to listOf(
            WorkLog(
                id = 1L,
                networkEntityId = 1L,
                title = "Project Alpha",
                category = "Design",
                description = "Initial sketches",
                date = sampleDate.timeInMillis,
                status = "In Progress"
            ),
            WorkLog(
                id = 2L,
                networkEntityId = 1L,
                title = "Project Beta",
                category = "Development",
                description = "Core features",
                date = sampleDate.timeInMillis,
                status = "Completed"
            )
        )
    )

    NexTrackTheme {
        CalendarScreenContent(
            uiState = CalendarUiState(
                workLogsByDate = sampleWorkLogs,
                selectedDate = sampleDate,
                monthlyStats = SummaryStats(
                    totalEarnings = 15000.0,
                    completedTasks = 8,
                    pendingPaymentTasks = 4,
                    inProgressTasks = 5,
                    confirmedTasks = 2,
                    pendingTasks = 1,
                    cancelledTasks = 0,
                    otherTasks = 0,
                    totalTasks = 20
                )
            )
        )
    }
}
