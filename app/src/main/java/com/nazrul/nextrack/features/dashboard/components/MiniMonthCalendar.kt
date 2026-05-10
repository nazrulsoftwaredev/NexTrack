package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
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
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Success
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MiniMonthCalendar(
    workDateKeys: Set<String>,
    modifier: Modifier = Modifier
) {

    val calendar = remember {
        Calendar.getInstance()
    }

    val monthLabel = remember {
        SimpleDateFormat(
            "MMMM yyyy",
            Locale.getDefault()
        ).format(calendar.time)
    }

    val today = calendar.get(Calendar.DAY_OF_MONTH)

    val daysInMonth = calendar.getActualMaximum(
        Calendar.DAY_OF_MONTH
    )

    val activeDays = workDateKeys.size

    val streak = remember(workDateKeys) {
        calculateFakeStreak(workDateKeys)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        // HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {

                Text(
                    text = "Activity",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Success.copy(alpha = 0.12f)
            ) {

                Row(
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 8.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Success,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "$streak day streak",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Success
                    )
                }
            }
        }

        // MAIN CARD
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
            ),
            elevation = CardDefaults.elevatedCardElevation(
                defaultElevation = 2.dp
            )
        ) {

            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            Primary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
            ) {

                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {

                    // TOP INSIGHTS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        ActivityInsight(
                            title = "Active Days",
                            value = activeDays.toString()
                        )

                        ActivityInsight(
                            title = "Today",
                            value = today.toString()
                        )

                        ActivityInsight(
                            title = "Progress",
                            value = "${((activeDays / daysInMonth.toFloat()) * 100).toInt()}%"
                        )
                    }

                    // HEATMAP GRID
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(180.dp),
                        userScrollEnabled = false
                    ) {

                        items((1..daysInMonth).toList()) { day ->

                            val dateKey = remember(day) {

                                val cal = Calendar.getInstance().apply {
                                    set(Calendar.DAY_OF_MONTH, day)
                                }

                                "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}-${cal.get(Calendar.DAY_OF_MONTH)}"
                            }

                            val hasWork = workDateKeys.contains(dateKey)

                            val isToday = day == today

                            ActivityDay(
                                day = day,
                                active = hasWork,
                                isToday = isToday
                            )
                        }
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

    val bgColor by animateColorAsState(
        targetValue = when {
            isToday -> Primary
            active -> Success.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        label = "activity_day_bg"
    )

    val textColor = when {
        isToday -> Color.White
        active -> Success
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor),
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

@Composable
private fun ActivityInsight(
    title: String,
    value: String
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun calculateFakeStreak(
    workDateKeys: Set<String>
): Int {

    return minOf(
        workDateKeys.size,
        12
    )
}