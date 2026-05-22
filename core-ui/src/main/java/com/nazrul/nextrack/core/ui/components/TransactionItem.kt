package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun TransactionItem(
    headline: String,
    amount: String,
    date: String,
    type: String, // "Income", "Expense", "Transfer"
    modifier: Modifier = Modifier,
    note: String? = null,
    balanceAfter: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val colors = NexTheme.colors
    val isIncome = type == "Income"
    val isTransfer = type == "Transfer"
    
    val color = when {
        isIncome -> colors.success
        isTransfer -> colors.primary
        else -> colors.error
    }

    AppItem(
        headline = headline,
        modifier = modifier,
        supportingText = note ?: type,
        extraSupportingText = date,
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isIncome -> Icons.AutoMirrored.Rounded.TrendingUp
                        isTransfer -> Icons.Rounded.SwapHoriz
                        else -> Icons.Rounded.Payments
                    },
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isIncome) "+" else "-") + amount,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isIncome) colors.success else colors.error
                )
                balanceAfter?.let { balance ->
                    Text(
                        text = balance,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
        },
        onClick = onClick,
        onLongClick = onLongClick
    )
}
