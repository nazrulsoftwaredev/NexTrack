package com.nazrul.nextrack.features.calendar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.WorkDetailModal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun CalendarScreen(
    onAddWorkLog: (Long) -> Unit = {},
    onOpenLog: (Long) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    var selectedWorkLog by remember { mutableStateOf<WorkLog?>(null) }

    // Breathing Ambient Background Light (Matching Dashboard)
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "ambient_alpha"
    )

    if (selectedWorkLog != null) {
        val client = uiState.networkEntities.find { it.id == selectedWorkLog?.networkEntityId }
        WorkDetailModal(
            workLog = selectedWorkLog!!, client = client, onDismiss = { selectedWorkLog = null })
    }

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
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 50 && !uiState.isMonthExpanded) {
                            viewModel.toggleMonthExpansion()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (dragAmount < -50 && uiState.isMonthExpanded) {
                            viewModel.toggleMonthExpansion()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                },
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.xxl)
        ) {


            item {
                SummarySection(
                    modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl).padding(top = NexTheme.spacing.screenPadding),
                    monthlyStats = uiState.monthlyStats
                )
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NexTheme.spacing.xxl)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (dragAmount > 50) {
                                    viewModel.navigateMonth(-1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (dragAmount < -50) {
                                    viewModel.navigateMonth(1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        },
                    shape = RoundedCornerShape(NexTheme.radius.xl),
                    color = NexTheme.colors.surface.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                ) {
                    Column(modifier = Modifier.padding(NexTheme.spacing.screenPadding)) {
                        MonthNavigationHeader(
                            selectedDate = uiState.selectedDate,
                            onPreviousMonth = {
                                viewModel.navigateMonth(-1)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onNextMonth = {
                                viewModel.navigateMonth(1)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onTodayClick = {
                                viewModel.goToToday()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            })
                        Spacer(modifier = Modifier.height(NexTheme.spacing.itemGap))
                        MonthGridView(
                            selectedDate = uiState.selectedDate,
                            workLogsByDate = uiState.workLogsByDate,
                            onDateSelected = {
                                viewModel.onDateSelected(it)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            })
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
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl),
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
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl)
                    )
                }
                items(logsForSelectedDate, key = { it.id }) { log ->
                    ModernAgendaCard(
                        modifier = Modifier.padding(horizontal = NexTheme.spacing.xxl),
                        workLog = log, onClick = {
                            selectedWorkLog = log
                            onOpenLog(log.id)
                        })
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
fun SummarySection(
    monthlyStats: SummaryStats,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.background.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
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
                .padding(NexTheme.spacing.xxl)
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
                    horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Project Success",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexTheme.colors.textMuted,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "${monthlyStats.completedTasks}/${monthlyStats.totalTasks}",
                            style = MaterialTheme.typography.titleMedium,
                            color = NexTheme.colors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    CircularProgressIndicator(
                        progress = { if (monthlyStats.totalTasks > 0) monthlyStats.completedTasks.toFloat() / monthlyStats.totalTasks else 0f },
                        modifier = Modifier.size(36.dp),
                        color = NexTheme.colors.success,
                        trackColor = NexTheme.colors.surfaceVariant,
                        strokeWidth = 3.dp
                    )
                }
            }
        }
    }
}

@Composable
fun ModernAgendaCard(
    workLog: WorkLog, onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalLocale.current.platformLocale
    val timeFormat = remember(locale) { SimpleDateFormat("hh:mm a", locale) }
    val startTime = workLog.startTime?.let { timeFormat.format(Date(it)) } ?: "Flexible"

    val primaryColor = NexTheme.colors.primary
    val categoryColor = getCategoryColor(workLog.category, primaryColor)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NexTheme.radius.xl))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.surface.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(NexTheme.spacing.screenPadding),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.6f))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = workLog.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = NexTheme.colors.textPrimary
                    )

                    if (workLog.income > 0) {
                        Text(
                            text = "৳${workLog.income.toInt()}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = NexTheme.colors.textPrimary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = workLog.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = NexTheme.colors.textMuted
                    )

                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(NexTheme.colors.textMuted)
                    )

                    Text(
                        text = startTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = NexTheme.colors.textMuted
                    )

                    if (workLog.status == "Completed") {
                        Spacer(modifier = Modifier.width(NexTheme.spacing.xs))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NexTheme.colors.success.copy(alpha = 0.8f))
                        )
                    } else if (workLog.status == "In Progress") {
                        Spacer(modifier = Modifier.width(NexTheme.spacing.xs))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NexTheme.colors.primary.copy(alpha = 0.8f))
                        )
                    }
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

fun getCategoryColor(category: String, primaryColor: Color): Color {
    return when (category.lowercase()) {
        "design" -> Color(0xFF9C27B0)
        "coding", "development" -> Color(0xFF2196F3)
        "meeting" -> Color(0xFFFF9800)
        "finance" -> Color(0xFF4CAF50)
        "personal" -> Color(0xFFE91E63)
        "repair" -> Color(0xFF795548)
        else -> primaryColor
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
    val baseCalendar = remember(selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.YEAR)) {
        (selectedDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val daysInMonth = baseCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = (baseCalendar.get(Calendar.DAY_OF_WEEK) - 1)

    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = NexTheme.colors.textPrimary.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(modifier = Modifier.height(NexTheme.spacing.sm))

        var currentDay = 1
        for (week in 0..5) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (dayOfWeek in 0..6) {
                    if ((week == 0 && dayOfWeek < firstDayOfWeek) || currentDay > daysInMonth) {
                        Box(modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.2f))
                    } else {
                        val dayDate = (baseCalendar.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, currentDay)
                        }
                        val isSelected = isSameDay(dayDate, selectedDate)
                        val dateKey =
                            "${dayDate.get(Calendar.YEAR)}-${dayDate.get(Calendar.MONTH)}-${
                                dayDate.get(Calendar.DAY_OF_MONTH)
                            }"
                        val logs = workLogsByDate[dateKey] ?: emptyList()
                        val hasLogs = logs.isNotEmpty()

                        val logDensity = (logs.size * 0.2f).coerceAtMost(0.6f)
                        val primaryColor = NexTheme.colors.primary

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = RoundedCornerShape(NexTheme.radius.md),
                                            ambientColor = primaryColor.copy(alpha = 0.4f),
                                            spotColor = primaryColor.copy(alpha = 0.4f)
                                        )
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(NexTheme.radius.md))
                                .background(
                                    color = when {
                                        isSelected -> primaryColor
                                        hasLogs -> primaryColor.copy(alpha = 0.05f + logDensity)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onDateSelected(dayDate) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = currentDay.toString(),
                                    color = if (isSelected) Color.White else NexTheme.colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )

                                if (hasLogs) {
                                    Spacer(modifier = Modifier.height(NexTheme.spacing.xs))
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
                                                        if (isSelected) Color.White.copy(0.8f)
                                                        else dotColor.copy(0.8f)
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
            if (currentDay > daysInMonth) break
        }
    }
}
