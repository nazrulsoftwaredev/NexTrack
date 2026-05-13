package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RecentTimelineList(
    entries: List<TimelineEntry>,
    onEntryClick: (TimelineEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val grouped = remember(entries) {
        entries.groupBy { getDateLabel(it.timestamp) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = colors.card.copy(alpha = 0.50f),
        border = BorderStroke(0.5.dp, colors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(spacing.md)) {
            grouped.entries.forEachIndexed { groupIndex, (dateLabel, items) ->
                if (groupIndex > 0) {
                    Spacer(Modifier.height(spacing.md))
                }
                // Date header
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    modifier = Modifier.padding(bottom = spacing.sm, start = spacing.xs)
                )
                // Timeline items
                items.forEach { entry ->
                    CompactTimelineRow(
                        entry = entry,
                        onClick = { onEntryClick(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTimelineRow(
    entry: TimelineEntry,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val (icon, tint) = when (entry.type) {
        "TRANSACTION" -> {
            if (entry.title.contains("Income", ignoreCase = true))
                Icons.Rounded.ArrowUpward to Success400
            else
                Icons.Rounded.ArrowDownward to Error500
        }
        "WORK" -> Icons.Rounded.WorkOutline to colors.primary
        "DUE" -> Icons.Rounded.AccessTime to Warning400
        "TRANSFER" -> Icons.Rounded.SwapHoriz to colors.primary
        else -> Icons.Rounded.Circle to colors.textMuted
    }

    val amount = remember(entry.content) {
        val match = Regex("৳[\\d,.]+").find(entry.content)
        match?.value
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.sm),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            // Title + Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (entry.type == "TRANSACTION") entry.title.substringAfter(": ").trim() else entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (entry.type == "TRANSACTION") {
                    val note = entry.content.substringBefore(" [TxnID").let {
                        it.substringAfter(" - ").takeIf { part -> part != it } ?: ""
                    }
                    if (note.isNotBlank()) "$note • ${formatTime(entry.timestamp)}"
                    else formatTime(entry.timestamp)
                } else {
                    "${entry.type.lowercase().replaceFirstChar { it.uppercase() }} • ${formatTime(entry.timestamp)}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Amount or Type
            if (amount != null) {
                val isPositive = tint == Success400
                Text(
                    text = (if (isPositive) "+" else "-") + amount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPositive) Success400 else Error500
                )
            }
        }
    }
}

private fun getDateLabel(timestamp: Long): String {
    val cal = Calendar.getInstance()
    val today = cal.get(Calendar.DAY_OF_YEAR)
    val year = cal.get(Calendar.YEAR)

    cal.timeInMillis = timestamp
    val txDay = cal.get(Calendar.DAY_OF_YEAR)
    val txYear = cal.get(Calendar.YEAR)

    return when {
        txYear == year && txDay == today -> "Today"
        txYear == year && txDay == today - 1 -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

private fun formatTime(timestamp: Long): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
}
