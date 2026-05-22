package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.theme.NexTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TimelineType {
    Income,
    Expense,
    Transfer,
    Work,
    Due,
    Other
}

@Composable
fun RecentTimelineList(
    entries: List<TimelineEntry>,
    onEntryClick: (TimelineEntry) -> Unit,
    modifier: Modifier = Modifier
) {

    val spacing = NexTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {

        entries
            .take(8)
            .forEach { entry ->

                CompactTimelineRow(
                    entry = entry,
                    onClick = { onEntryClick(entry) }
                )
            }
    }
}

@Composable
private fun CompactTimelineRow(
    entry: TimelineEntry,
    onClick: () -> Unit
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val timelineType = remember(entry.type, entry.title) {
        when {
            entry.type == "TRANSACTION" &&
                    entry.title.contains("Income", ignoreCase = true) ->
                TimelineType.Income

            entry.type == "TRANSACTION" ->
                TimelineType.Expense

            entry.type == "TRANSFER" ->
                TimelineType.Transfer

            entry.type == "WORK" ->
                TimelineType.Work

            entry.type == "DUE" ->
                TimelineType.Due

            else ->
                TimelineType.Other
        }
    }

    val accentColor = when (timelineType) {
        TimelineType.Income -> colors.success
        TimelineType.Expense -> colors.error
        TimelineType.Transfer -> colors.primary
        TimelineType.Work -> colors.primary
        TimelineType.Due -> colors.warning
        TimelineType.Other -> colors.textMuted
    }

    val icon: ImageVector = when (timelineType) {
        TimelineType.Income ->
            Icons.AutoMirrored.Rounded.TrendingUp

        TimelineType.Expense ->
            Icons.Rounded.Payments

        TimelineType.Transfer ->
            Icons.Rounded.SwapHoriz

        TimelineType.Work ->
            Icons.Rounded.WorkOutline

        TimelineType.Due ->
            Icons.Rounded.AccessTime

        TimelineType.Other ->
            Icons.Rounded.Circle
    }

    val amount = remember(entry.content) {
        Regex("৳[\\d,.]+")
            .find(entry.content)
            ?.value
    }

    val title = remember(entry.title, entry.content, entry.type) {

        if (entry.type == "TRANSACTION") {

            val category = entry.title
                .substringAfter(": ")
                .trim()

            val note = entry.content
                .substringBefore(" [TxnID")
                .substringAfter(" - ", "")
                .trim()

            if (note.isNotBlank()) {
                "$category • $note"
            } else {
                category
            }

        } else {
            entry.title
        }
    }

    val formattedDate = remember(entry.timestamp) {
        formatDateTime(entry.timestamp)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        shape= RoundedCornerShape(NexTheme.radius.md)
    ) {

        Row(
            modifier = Modifier.padding(
                horizontal = spacing.md,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Minimal Icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {

                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1
                )
            }

            // Amount
            amount?.let {

                Spacer(modifier = Modifier.width(8.dp))

                val formattedAmount = remember(timelineType, amount) {
                    when (timelineType) {
                        TimelineType.Income -> "+$amount"
                        TimelineType.Expense -> "-$amount"
                        else -> amount
                    }
                }

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}

private fun formatDateTime(timestamp: Long): String {

    val formatter = SimpleDateFormat(
        "MMM d • h:mm a",
        Locale.getDefault()
    )

    return formatter.format(Date(timestamp))
}