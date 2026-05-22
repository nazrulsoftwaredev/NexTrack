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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.theme.NexTheme.spacing

@Composable
fun CalendarScreen(
    onAddWorkLog: (Long) -> Unit = {},
    onOpenLog: (Long) -> Unit = {},
    searchQuery: String = "",
    shellState: com.nazrul.nextrack.ui.shell.AppShellState? = null,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    // Breathing Ambient Background Light
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.04f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "ambient_alpha"
    )

    val primaryColor = colors.primary

    com.nazrul.nextrack.core.ui.components.NexTrackScaffold(
        topBar = {
            com.nazrul.nextrack.core.ui.components.AppTopBar(
                title = "Calendar",
                subtitle = SimpleDateFormat("MMMM yyyy", LocalLocale.current.platformLocale).format(uiState.selectedDate.time),
                userInitials = shellState?.userInitials ?: "U",
                userPhotoUrl = shellState?.userPhotoUrl,
                onProfileClick = shellState?.onProfileClick ?: {},
                actions = {
                    IconButton(onClick = {
                        viewModel.goToToday()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }) {
                        Icon(Icons.Default.Today, "Today", tint = colors.primary)
                    }
                }
            )
        },
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = 80.dp)) {
                com.nazrul.nextrack.core.ui.components.AppFAB(
                    onClick = { onAddWorkLog(uiState.selectedDate.timeInMillis) },
                    icon = Icons.Default.Add,
                    label = "New"
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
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
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = spacing.screenPadding,
                    end = spacing.screenPadding,
                    bottom = 100.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                item {
                    SummarySection(
                        modifier = Modifier.padding(top = spacing.sm),
                        monthlyStats = uiState.monthlyStats
                    )
                }

                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    if (dragAmount > 65) {
                                        viewModel.navigateMonth(-1)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (dragAmount < -65) {
                                        viewModel.navigateMonth(1)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            },
                        shape = RoundedCornerShape(radius.xl),
                        color = colors.surface.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(spacing.lg)) {
                            MonthNavigationHeader(
                                selectedDate = uiState.selectedDate,
                                onPreviousMonth = {
                                    viewModel.navigateMonth(-1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onNextMonth = {
                                    viewModel.navigateMonth(1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                })
                            Spacer(modifier = Modifier.height(spacing.md))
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
                    (uiState.workLogsByDate[selectedDateKey]?.sortedBy { it.startTime } ?: emptyList())
                        .filter { log ->
                            searchQuery.isBlank() || log.title.contains(searchQuery, true) ||
                                    log.category.contains(searchQuery, true) ||
                                    log.description.contains(searchQuery, true)
                        }

                if (logsForSelectedDate.isEmpty()) {
                    item {
                        EmptyState(
                            onAddWorkLog = { onAddWorkLog(uiState.selectedDate.timeInMillis) }
                        )
                    }
                } else {
                    item {
                        val isSelectedToday = isSameDay(uiState.selectedDate, Calendar.getInstance())
                        Text(
                            text = if (isSelectedToday) "Today" else SimpleDateFormat(
                                "EEEE, dd MMM",
                                LocalLocale.current.platformLocale
                            ).format(uiState.selectedDate.time),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = spacing.sm)
                        )
                    }
                    items(logsForSelectedDate, key = { it.id }) { log ->
                        ModernAgendaCard(
                            workLog = log,
                            onClick = { onOpenLog(log.id) }
                        )
                    }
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
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(radius.xl),
        color = colors.background.copy(alpha = 0.42f),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = 0.15f), Color.Transparent
                        ), radius = 800f
                    )
                )
                .padding(spacing.xxl)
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
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Normal
                    )

                    Spacer(modifier = Modifier.height(spacing.xs))

                    Text(
                        text = "৳${monthlyStats.totalEarnings.toInt()}",
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Project Success",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "${monthlyStats.completedTasks}/${monthlyStats.totalTasks}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    CircularProgressIndicator(
                        progress = { if (monthlyStats.totalTasks > 0) monthlyStats.completedTasks.toFloat() / monthlyStats.totalTasks else 0f },
                        modifier = Modifier.size(36.dp),
                        color = colors.success,
                        trackColor = colors.surfaceVariant,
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
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val locale = LocalLocale.current.platformLocale
    val timeFormat = remember(locale) { SimpleDateFormat("hh:mm a", locale) }
    val startTime = workLog.startTime?.let { timeFormat.format(Date(it)) } ?: "Flexible"

    val primaryColor = colors.primary
    val categoryColor = getCategoryColor(workLog.category, primaryColor)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius.xl))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(radius.xl),
        color = colors.surface.copy(alpha = 0.2f),
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(spacing.screenPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg)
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
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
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
                        color = colors.textPrimary
                    )

                    if (workLog.income > 0) {
                        Text(
                            text = "৳${workLog.income.toInt()}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = workLog.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )

                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(colors.textMuted)
                    )

                    Text(
                        text = startTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )

                    if (workLog.status == "Completed") {
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.success.copy(alpha = 0.8f))
                        )
                    } else if (workLog.status == "In Progress") {
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.8f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(onAddWorkLog: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.huge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {
        Text(
            "Nothing planned today",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary,
            fontWeight = FontWeight.SemiBold
        )
        TextButton(
            onClick = onAddWorkLog,
            contentPadding = PaddingValues(horizontal = spacing.xxl, vertical = spacing.sm)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(spacing.sm))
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
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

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
                color = colors.textPrimary
            )
            Text(
                text = monthFormat.format(selectedDate.time),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous", tint = colors.textSecondary)
            }
            IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = colors.textSecondary)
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
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val baseCalendar = remember(selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.YEAR)) {
        (selectedDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val daysInMonth = baseCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = (baseCalendar.get(Calendar.DAY_OF_WEEK) - 1)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = spacing.sm)) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = colors.textMuted
                )
            }
        }

        var currentDay = 1
        for (week in 0..5) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (dayOfWeek in 0..6) {
                    if ((week == 0 && dayOfWeek < firstDayOfWeek) || currentDay > daysInMonth) {
                        Box(modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.85f))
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
                        val primaryColor = colors.primary

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.85f)
                                .then(
                                    if (isSelected) {
                                        Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = RoundedCornerShape(radius.md),
                                            ambientColor = primaryColor.copy(alpha = 0.4f),
                                            spotColor = primaryColor.copy(alpha = 0.4f)
                                        )
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(radius.md))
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
                                    color = if (isSelected) colors.textPrimary else colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected || hasLogs) FontWeight.Bold else FontWeight.Medium
                                )

                                if (hasLogs) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        logs.take(3).forEach { log ->
                                            val dotColor = when (log.status) {
                                                "Completed" -> colors.success
                                                "In Progress" -> primaryColor
                                                else -> colors.warning
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) colors.textPrimary.copy(0.8f)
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
