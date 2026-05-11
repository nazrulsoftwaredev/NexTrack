package com.nazrul.nextrack.features.calendar

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@Composable
fun CalendarScreen(
    onAddWorkLog: () -> Unit = {},
    onOpenLog: (Long) -> Unit = {},
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(uiState.selectedDate) {
        // We could notify parent if needed, but for now we keep it internal
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Neutral950
        ) { paddingValues ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = NexTheme.spacing.lg)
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
                contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
            ) {
                item {
                    CompactCalendarHeader(
                        selectedDate = uiState.selectedDate,
                        onTodayClick = { 
                            viewModel.goToToday()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onToggleView = { 
                            viewModel.toggleMonthExpansion()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        isMonthExpanded = uiState.isMonthExpanded
                    )
                }

                item {
                    AnimatedContent(
                        targetState = uiState.isMonthExpanded,
                        transitionSpec = {
                            (expandVertically(animationSpec = spring()) togetherWith 
                             shrinkVertically(animationSpec = spring()))
                        },
                        label = "CalendarViewToggle"
                    ) { expanded ->
                        if (expanded) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                color = Neutral850.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, Neutral100.copy(alpha = 0.05f))
                            ) {
                                Column(modifier = Modifier.padding(NexTheme.spacing.md)) {
                                    MonthNavigationHeader(
                                        selectedDate = uiState.selectedDate,
                                        onPreviousMonth = { 
                                            viewModel.navigateMonth(-1)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onNextMonth = { 
                                            viewModel.navigateMonth(1)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(NexTheme.spacing.sm))
                                    MonthGridView(
                                        selectedDate = uiState.selectedDate,
                                        workLogsByDate = uiState.workLogsByDate,
                                        onDateSelected = { 
                                            viewModel.onDateSelected(it)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    )
                                }
                            }
                        } else {
                            WeekStripView(
                                selectedDate = uiState.selectedDate,
                                workLogsByDate = uiState.workLogsByDate,
                                onDateSelected = { 
                                    viewModel.onDateSelected(it)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        listState.animateScrollToItem(2)
                                    }
                                },
                                onSwipeLeft = { 
                                    viewModel.navigateWeek(1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onSwipeRight = { 
                                    viewModel.navigateWeek(-1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                        }
                    }
                }

                val selectedDateKey = "${uiState.selectedDate.get(Calendar.YEAR)}-${uiState.selectedDate.get(Calendar.MONTH)}-${uiState.selectedDate.get(Calendar.DAY_OF_MONTH)}"
                val logsForSelectedDate = uiState.workLogsByDate[selectedDateKey]?.sortedBy { it.startTime } ?: emptyList()

                item {
                    InsightSection(
                        date = uiState.selectedDate,
                        logs = logsForSelectedDate,
                        weeklyStats = uiState.weeklyStats
                    )
                }

                if (logsForSelectedDate.isEmpty()) {
                    item {
                        EmptyState(onAddWorkLog = onAddWorkLog)
                    }
                } else {
                    item {
                        Text(
                            "Timeline",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Neutral100,
                            modifier = Modifier.padding(vertical = NexTheme.spacing.xs)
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

@Composable
fun CompactCalendarHeader(
    selectedDate: Calendar,
    onTodayClick: () -> Unit,
    onToggleView: () -> Unit,
    isMonthExpanded: Boolean
) {
    val locale = LocalLocale.current.platformLocale
    val monthFormat = remember(locale) { SimpleDateFormat("MMM yyyy", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE, dd MMM", locale) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NexTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = monthFormat.format(selectedDate.time),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral100
            )
            Text(
                text = dateFormat.format(selectedDate.time),
                style = MaterialTheme.typography.labelMedium,
                color = Neutral400
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onTodayClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Neutral850,
                    contentColor = Primary400
                )
            ) {
                Icon(Icons.Default.Today, contentDescription = "Today", modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(NexTheme.spacing.sm))
            FilledTonalIconButton(
                onClick = onToggleView,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Neutral850,
                    contentColor = Primary400
                )
            ) {
                Icon(
                    if (isMonthExpanded) Icons.Default.ViewWeek else Icons.Default.CalendarMonth,
                    contentDescription = "Toggle View",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun WeekStripView(
    selectedDate: Calendar,
    workLogsByDate: Map<String, List<WorkLog>>,
    onDateSelected: (Calendar) -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    val calendar = remember(selectedDate) {
        (selectedDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }
    }
    
    val weekDays = remember(calendar) {
        (0..6).map {
            val day = calendar.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, it)
            day
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NexTheme.radius.lg))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dragAmount > 50) onSwipeRight()
                    else if (dragAmount < -50) onSwipeLeft()
                }
            },
        color = Neutral850.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Neutral100.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { day ->
                val isSelected = isSameDay(day, selectedDate)
                val isToday = isSameDay(day, Calendar.getInstance())
                val dateKey = "${day.get(Calendar.YEAR)}-${day.get(Calendar.MONTH)}-${day.get(Calendar.DAY_OF_MONTH)}"
                val hasLogs = workLogsByDate[dateKey]?.isNotEmpty() ?: false

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(NexTheme.radius.md))
                        .clickable { onDateSelected(day) }
                        .background(
                            if (isSelected) Primary500 
                            else if (isToday) Primary500.copy(alpha = 0.1f)
                            else Color.Transparent
                        )
                        .padding(vertical = NexTheme.spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = SimpleDateFormat("E", LocalLocale.current.platformLocale).format(day.time).take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Neutral950 else Neutral500,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = day.get(Calendar.DAY_OF_MONTH).toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Black,
                        color = if (isSelected) Neutral950 else Neutral100
                    )
                    if (hasLogs && !isSelected) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(Primary400)
                        )
                    } else if (isSelected) {
                        Spacer(modifier = Modifier.height(5.dp))
                    }
                }
            }
        }
    }
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
           cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

@Composable
fun InsightSection(
    date: Calendar,
    logs: List<WorkLog>,
    weeklyStats: WeeklyStats
) {
    val totalEarnings = logs.filter { it.status == "Completed" }.sumOf { it.income }
    val locale = LocalLocale.current.platformLocale
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE, MMM dd", locale) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = dateFormat.format(date.time),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = Neutral100
        )
        
        Spacer(modifier = Modifier.height(NexTheme.spacing.sm))
        
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)
        ) {
            item {
                InsightCard(
                    label = "Daily",
                    value = "৳${totalEarnings.toInt()}",
                    icon = Icons.Default.Payments,
                    color = Success400,
                    modifier = Modifier.width(130.dp)
                )
            }
            item {
                InsightCard(
                    label = "Focus",
                    value = "${weeklyStats.focusScore}%",
                    icon = Icons.Default.Bolt,
                    color = Warning400,
                    modifier = Modifier.width(130.dp)
                )
            }
            item {
                InsightCard(
                    label = "Tasks",
                    value = "${weeklyStats.completedTasks}/${weeklyStats.totalTasks}",
                    icon = Icons.Default.TaskAlt,
                    color = Primary400,
                    modifier = Modifier.width(130.dp)
                )
            }
        }
    }
}

@Composable
fun InsightCard(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Neutral850.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Neutral100.copy(alpha = 0.05f))
    ) {
        Column(
            modifier = Modifier.padding(NexTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Neutral400,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = Neutral100
            )
        }
    }
}

@Composable
fun ModernAgendaCard(
    workLog: WorkLog,
    onClick: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val timeFormat = remember(locale) { SimpleDateFormat("hh:mm a", locale) }
    val startTime = workLog.startTime?.let { timeFormat.format(Date(it)) } ?: "Flexible"
    
    val categoryColor = getCategoryColor(workLog.category)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = NexTheme.spacing.sm)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Neutral850.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Neutral100.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(NexTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            // Category Indicator
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(categoryColor)
            )
            
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = workLog.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Neutral100
                        )
                        Text(
                            text = workLog.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = categoryColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    
                    if (workLog.income > 0) {
                        Text(
                            text = "৳${workLog.income.toInt()}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Black,
                            color = Success400
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(NexTheme.spacing.sm))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = Neutral500,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = startTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = Neutral400
                        )
                    }
                    
                    if (workLog.status == "Completed") {
                        Surface(
                            shape = CircleShape,
                            color = Success500.copy(alpha = 0.1f),
                            contentColor = Success400
                        ) {
                            Text(
                                "Completed",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(onAddWorkLog: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NexTheme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Neutral850),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.EventBusy,
                contentDescription = null,
                tint = Neutral600,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            "No activity recorded",
            style = MaterialTheme.typography.bodyMedium,
            color = Neutral400,
            fontWeight = FontWeight.Medium
        )
        Button(
            onClick = onAddWorkLog,
            colors = ButtonDefaults.buttonColors(containerColor = Neutral800),
            shape = RoundedCornerShape(NexTheme.radius.md),
            contentPadding = PaddingValues(horizontal = NexTheme.spacing.lg, vertical = 8.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(NexTheme.spacing.sm))
            Text("Add Work Log", style = MaterialTheme.typography.labelLarge)
        }
    }
}

fun getCategoryColor(category: String): Color {
    return when (category.lowercase()) {
        "design" -> Color(0xFF9C27B0)
        "coding", "development" -> Color(0xFF2196F3)
        "meeting" -> Color(0xFFFF9800)
        "finance" -> Color(0xFF4CAF50)
        "personal" -> Color(0xFFE91E63)
        "repair" -> Color(0xFF795548)
        else -> Primary500
    }
}

@Composable
fun MonthNavigationHeader(
    selectedDate: Calendar,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val monthFormat = remember(locale) { SimpleDateFormat("MMMM yyyy", locale) }
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = monthFormat.format(selectedDate.time),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Neutral100
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous", tint = Neutral100)
            }
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = Neutral100)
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
    val firstDayOfWeek = (baseCalendar.get(Calendar.DAY_OF_WEEK) - 1) // 0-indexed starting Sunday

    Column {
        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = Neutral100.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(modifier = Modifier.height(NexTheme.spacing.xs))

        // Days
        var currentDay = 1
        for (week in 0..5) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (dayOfWeek in 0..6) {
                    if ((week == 0 && dayOfWeek < firstDayOfWeek) || currentDay > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1.2f))
                    } else {
                        val dayDate = (baseCalendar.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, currentDay)
                        }
                        val isSelected = isSameDay(dayDate, selectedDate)
                        val dateKey = "${dayDate.get(Calendar.YEAR)}-${dayDate.get(Calendar.MONTH)}-${dayDate.get(Calendar.DAY_OF_MONTH)}"
                        val logs = workLogsByDate[dateKey] ?: emptyList()
                        val hasLogs = logs.isNotEmpty()
                        
                        // Heatmap intensity based on log count
                        val logDensity = (logs.size * 0.2f).coerceAtMost(0.6f)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.2f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(NexTheme.radius.xs))
                                .background(
                                    color = when {
                                        isSelected -> Primary500
                                        hasLogs -> Primary500.copy(alpha = 0.1f + logDensity)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onDateSelected(dayDate) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentDay.toString(),
                                color = if (isSelected) Neutral950 else Neutral100,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                        currentDay++
                    }
                }
            }
            if (currentDay > daysInMonth) break
        }
    }
}
