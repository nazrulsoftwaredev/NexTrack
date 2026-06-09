package com.nazrul.nextrack.core.ui.components.items

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TransactionType {
    Income,
    Expense,
    Transfer
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTransactionItem(
    category: String,
    amount: String,
    timestamp: Long,
    type: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    balanceAfter: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val transactionType = remember(type) {
        when (type.lowercase()) {
            "income" -> TransactionType.Income
            "transfer" -> TransactionType.Transfer
            else -> TransactionType.Expense
        }
    }

    val accentColor = when (transactionType) {
        TransactionType.Income -> colors.success
        TransactionType.Transfer -> colors.primary
        TransactionType.Expense -> colors.error
    }

    val icon = when (transactionType) {
        TransactionType.Income -> Icons.AutoMirrored.Rounded.TrendingUp
        TransactionType.Transfer -> Icons.Rounded.SwapHoriz
        TransactionType.Expense -> Icons.Rounded.Payments
    }

    val formattedAmount = remember(transactionType, amount) {
        when (transactionType) {
            TransactionType.Income -> "+$amount"
            TransactionType.Expense -> "-$amount"
            TransactionType.Transfer -> amount
        }
    }

    val isUnconfirmed = remember(note) {
        note?.startsWith("[UNCONFIRMED_SMS]") == true
    }

    val title = remember(category, note) {
        val cleanNote = if (isUnconfirmed) {
            note?.substringAfter("[UNCONFIRMED_SMS]")?.trim()
        } else {
            note
        }
        getMinimalTitle(category, cleanNote)
    }

    val formattedDate = remember(timestamp) {
        formatDateTime(timestamp)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                )
                .padding(
                    horizontal = spacing.md,
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,

        ) {

            // Minimal Icon Container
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

            // Main Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (isUnconfirmed) {
                        Surface(
                            color = colors.warning.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Pending",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = colors.warning,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount Section
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1
                )

                balanceAfter?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun cleanPunctuation(text: String): String {
    return text.replace(Regex("[\\.:;\\-_]"), "").replace(Regex("\\s+"), " ").trim()
}

private fun String.capitalizeWords(): String {
    return this.split(" ").filter { it.isNotBlank() }.joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }
}

private fun getMinimalTitle(category: String, note: String?): String {
    val cleanCategory = cleanPunctuation(category)
    if (note.isNullOrBlank()) return cleanCategory

    val cleanNote = cleanPunctuation(note)
    if (cleanNote.isBlank()) return cleanCategory

    val categoryLower = cleanCategory.lowercase(Locale.getDefault())
    val noteLower = cleanNote.lowercase(Locale.getDefault())

    // 1. Goal-related generic note check
    if (categoryLower.contains("goal")) {
        val genericGoalPhrases = listOf("contribution to goal", "contribute goals", "contribution", "contributed")
        if (genericGoalPhrases.any { noteLower == it || noteLower.startsWith(it + " ") }) {
            return cleanCategory
        }
    }

    // 2. Due-related generic note check
    if (categoryLower.contains("due")) {
        val genericDuePhrases = listOf("payments for due", "payment for due", "due payment", "due collection")
        if (genericDuePhrases.any { noteLower == it || noteLower.startsWith(it + " ") }) {
            return cleanCategory
        }
    }

    // 3. General duplication check (note shares exact match or contains category)
    if (categoryLower == noteLower) {
        return cleanCategory
    }

    if (noteLower.contains(categoryLower)) {
        return cleanNote.capitalizeWords()
    }

    if (categoryLower.contains(noteLower)) {
        return cleanCategory
    }

    // 4. Check if they share a common starting word
    val catWords = categoryLower.split(" ")
    val noteWords = noteLower.split(" ")
    if (noteWords.isNotEmpty() && catWords.contains(noteWords[0])) {
        return cleanNote.capitalizeWords()
    }

    return "$cleanCategory • ${cleanNote.capitalizeWords()}"
}

private fun formatDateTime(timestamp: Long): String {
    val date = Date(timestamp)

    val formatter = SimpleDateFormat(
        "MMM d • h:mm a",
        Locale.getDefault()
    )

    return formatter.format(date)
}

@Preview(showBackground = true)
@Composable
private fun TransactionItemPreview() {
    NexTrackTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            AppTransactionItem(
                category = "Salary",
                note = "November",
                amount = "৳50,000",
                timestamp = System.currentTimeMillis(),
                type = "income",
                onClick = {}
            )
        }
    }
}
