package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WorkOutline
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.TimelineEntry
import com.nazrul.nextrack.core.ui.components.items.TimelineItem as SharedTimelineItem
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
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
            .take(MAX_VISIBLE_ITEMS)
            .forEach { entry ->
                TimelineItem(
                    entry = entry,
                    onClick = { onEntryClick(entry) }
                )
            }
    }
}

@Composable
private fun TimelineItem(
    entry: TimelineEntry,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val timelineType = remember(entry.type, entry.title) {
        entry.toTimelineType()
    }

    val accentColor = remember(timelineType) {
        timelineType.toAccentColor(colors)
    }

    val icon = remember(timelineType) {
        timelineType.toIcon()
    }

    val amount = remember(entry.content) {
        extractAmount(entry.content)
    }

    val title = remember(entry.title, entry.content, entry.type) {
        formatTitle(entry)
    }

    val formattedAmount = remember(amount, timelineType) {
        amount?.let { timelineType.formatAmount(it) }
    }

    val formattedDate = remember(entry.timestamp) {
        formatDate(entry.timestamp)
    }

    SharedTimelineItem(
        title = title,
        subtitle = formattedDate,
        icon = icon,
        accentColor = accentColor,
        amount = formattedAmount,
        onClick = onClick
    )
}

private fun TimelineEntry.toTimelineType(): TimelineType {
    return when {
        type == TYPE_TRANSACTION &&
                title.contains(KEYWORD_INCOME, ignoreCase = true) -> {
            TimelineType.Income
        }

        type == TYPE_TRANSACTION -> {
            TimelineType.Expense
        }

        type == TYPE_TRANSFER -> {
            TimelineType.Transfer
        }

        type == TYPE_WORK -> {
            TimelineType.Work
        }

        type == TYPE_DUE -> {
            TimelineType.Due
        }

        else -> {
            TimelineType.Other
        }
    }
}

private fun TimelineType.toAccentColor(
    colors: com.nazrul.nextrack.core.ui.theme.NexColors
): Color {
    return when (this) {
        TimelineType.Income -> colors.success
        TimelineType.Expense -> colors.error
        TimelineType.Transfer,
        TimelineType.Work -> colors.primary

        TimelineType.Due -> colors.warning
        TimelineType.Other -> colors.textMuted
    }
}

private fun TimelineType.toIcon(): ImageVector {
    return when (this) {
        TimelineType.Income -> Icons.AutoMirrored.Rounded.TrendingUp
        TimelineType.Expense -> Icons.Rounded.Payments
        TimelineType.Transfer -> Icons.Rounded.SwapHoriz
        TimelineType.Work -> Icons.Rounded.WorkOutline
        TimelineType.Due -> Icons.Rounded.AccessTime
        TimelineType.Other -> Icons.Rounded.Circle
    }
}

private fun TimelineType.formatAmount(amount: String): String {
    return when (this) {
        TimelineType.Income -> "+$amount"
        TimelineType.Expense -> "-$amount"
        else -> amount
    }
}

private fun extractAmount(content: String): String? {
    return AMOUNT_REGEX.find(content)?.value
}

private fun formatTitle(entry: TimelineEntry): String {
    if (entry.type != TYPE_TRANSACTION) {
        return entry.title
    }

    val category = entry.title
        .substringAfter(": ")
        .trim()

    val note = entry.content
        .substringBefore(" [TxnID")
        .substringAfter(" - ", "")
        .trim()

    return if (note.isNotBlank()) {
        "$category • $note"
    } else {
        category
    }
}

private fun formatDate(timestamp: Long): String {
    return DATE_FORMATTER.format(Date(timestamp))
}

private val AMOUNT_REGEX = Regex("৳[\\d,.]+")

private val DATE_FORMATTER by lazy {
    SimpleDateFormat(
        "MMM d • h:mm a",
        Locale.getDefault()
    )
}

private const val MAX_VISIBLE_ITEMS = 8

private const val TYPE_TRANSACTION = "TRANSACTION"
private const val TYPE_TRANSFER = "TRANSFER"
private const val TYPE_WORK = "WORK"
private const val TYPE_DUE = "DUE"

private const val KEYWORD_INCOME = "Income"

@Preview(showBackground = true)
@Composable
private fun RecentTimelineListPreview() {

    val sampleEntries = listOf(
        TimelineEntry(
            id = 1,
            title = "Transaction: Income",
            content = "Salary for November - ৳50,000 [TxnID: 101]",
            type = TYPE_TRANSACTION,
            timestamp = System.currentTimeMillis()
        ),
        TimelineEntry(
            id = 2,
            title = "Transaction: Grocery",
            content = "Grocery shopping - ৳2,500 [TxnID: 102]",
            type = TYPE_TRANSACTION,
            timestamp = System.currentTimeMillis() - 3_600_000
        ),
        TimelineEntry(
            id = 3,
            title = "Due: Internet Bill",
            content = "Pending payment for internet - ৳1,000",
            type = TYPE_DUE,
            timestamp = System.currentTimeMillis() - 86_400_000
        )
    )

    NexTrackTheme {
        Box(
            modifier = Modifier.padding(16.dp)
        ) {
            RecentTimelineList(
                entries = sampleEntries,
                onEntryClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TimelineItemPreview() {

    val sampleEntry = TimelineEntry(
        id = 1,
        title = "Transaction: Income",
        content = "Salary for November - ৳50,000 [TxnID: 101]",
        type = TYPE_TRANSACTION,
        timestamp = System.currentTimeMillis()
    )

    NexTrackTheme {
        Box(
            modifier = Modifier.padding(16.dp)
        ) {
            TimelineItem(
                entry = sampleEntry,
                onClick = {}
            )
        }
    }
}