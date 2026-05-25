package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT

private data class InsightCard(
    val title: String,
    val amount: Double,
    val icon: ImageVector,
    val backgroundColor: Color,
    val iconColor: Color
)

@Composable
fun InsightCardsSection(
    pendingReceivables: Double,
    pendingPayables: Double,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val insightCards = remember(pendingReceivables, pendingPayables) {
        listOf(
            InsightCard(
                title = "Receivable",
                amount = pendingReceivables,
                icon = Icons.Rounded.AccountBalance,
                backgroundColor = colors.primary.copy(alpha = 0.1f),
                iconColor = colors.primary
            ),
            InsightCard(
                title = "Payable",
                amount = pendingPayables,
                icon = Icons.Rounded.Payments,
                backgroundColor = colors.warning.copy(alpha = 0.1f),
                iconColor = colors.warning
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        InsightCardItem(
            card = insightCards[0],
            modifier = Modifier.weight(1f)
        )
        InsightCardItem(
            card = insightCards[1],
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InsightCardItem(
    card: InsightCard,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = card.backgroundColor.copy(.08f),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary
                )

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(card.backgroundColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = card.icon,
                        contentDescription = card.title,
                        tint = card.iconColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = card.amount.formatToBDT(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightCardsSectionPreview() {
    NexTrackTheme {
        InsightCardsSection(
            pendingReceivables = 25000.0,
            pendingPayables = 15000.0
        )
    }
}
