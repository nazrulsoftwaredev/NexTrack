package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MiniMonthCalendar(workDateKeys: Set<String>, modifier: Modifier = Modifier) {
    val calendar = remember { Calendar.getInstance() }
    val monthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time) }
    val today = calendar.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val activeDays = workDateKeys.size
    val streak = remember(workDateKeys) { calculateFakeStreak(workDateKeys) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Activity", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Neutral100)
                Text(monthLabel, style = MaterialTheme.typography.bodySmall, color = Neutral500)
            }
            Surface(shape = RoundedCornerShape(NexTheme.radius.full), color = Success400.copy(alpha = 0.1f)) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = Success400, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("$streak day streak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Success400)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), shape = RoundedCornerShape(NexTheme.radius.xl), colors = CardDefaults.cardColors(containerColor = Neutral850)) {
            Box(modifier = Modifier.background(Brush.verticalGradient(listOf(Primary500.copy(alpha = 0.04f), Color.Transparent)))) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ActivityInsight("Active Days", activeDays.toString())
                        ActivityInsight("Today", today.toString())
                        ActivityInsight("Progress", "${((activeDays / daysInMonth.toFloat()) * 100).toInt()}%")
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.height(170.dp),
                        userScrollEnabled = false
                    ) {
                        items((1..daysInMonth).toList()) { day ->
                            val dateKey = remember(day) { val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, day) }; "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH)}-${c.get(Calendar.DAY_OF_MONTH)}" }
                            ActivityDay(day, workDateKeys.contains(dateKey), day == today)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityDay(day: Int, active: Boolean, isToday: Boolean) {
    val bgColor by animateColorAsState(
        targetValue = when { isToday -> Primary500; active -> Success400.copy(alpha = 0.2f); else -> Neutral750 },
        label = "day_bg"
    )
    val textColor = when { isToday -> Color.White; active -> Success400; else -> Neutral500 }
    Box(modifier = Modifier.aspectRatio(1f).clip(RoundedCornerShape(NexTheme.radius.xs)).background(bgColor), contentAlignment = Alignment.Center) {
        Text(day.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Normal, color = textColor)
    }
}

@Composable
private fun ActivityInsight(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
        Text(title, style = MaterialTheme.typography.labelSmall, color = Neutral500)
    }
}

private fun calculateFakeStreak(workDateKeys: Set<String>): Int = minOf(workDateKeys.size, 12)
