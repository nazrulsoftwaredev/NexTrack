package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun UpcomingRadar(
    workLogs: List<WorkLog>,
    onWorkClick: (WorkLog) -> Unit,
    modifier: Modifier = Modifier
) {
    if (workLogs.isEmpty()) return

    val grouped = remember(workLogs) {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val weekEnd = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) }

        workLogs.groupBy { log ->
            val cal = Calendar.getInstance().apply { timeInMillis = log.date }
            when {
                cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) && cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) -> "Today"
                cal.get(Calendar.DAY_OF_YEAR) == tomorrow.get(Calendar.DAY_OF_YEAR) && cal.get(Calendar.YEAR) == tomorrow.get(Calendar.YEAR) -> "Tomorrow"
                cal.before(weekEnd) -> "This Week"
                else -> "Later"
            }
        }
    }

    Column(modifier.padding(vertical = 4.dp)) {
        Text(
            "Upcoming",
            style = MaterialTheme.typography.labelMedium,
            color = Neutral400,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            grouped.forEach { (label, logs) ->
                items(logs.take(5), key = { it.id }) { log ->
                    UpcomingCard(log, label, onClick = { onWorkClick(log) })
                }
            }
        }
    }
}

@Composable
private fun UpcomingCard(log: WorkLog, dayLabel: String, onClick: () -> Unit) {
    val statusColor = when (log.status) {
        "In Progress" -> Primary400
        "Confirmed" -> Success400
        "Pending" -> Warning400
        else -> Neutral500
    }
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Neutral850.copy(alpha = 0.6f),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.15f)),
        modifier = Modifier.width(150.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                Text(dayLabel, style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
            Spacer(Modifier.height(6.dp))
            Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Neutral100, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (log.startTime != null) {
                Text(timeFormat.format(Date(log.startTime!!)), style = MaterialTheme.typography.labelSmall, color = Neutral400)
            }
            if (log.progress > 0) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { log.progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = statusColor,
                    trackColor = Neutral700
                )
            }
        }
    }
}
