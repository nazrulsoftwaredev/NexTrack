package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@Composable
fun DashboardFinanceSnapshot(
    income: Double,
    expense: Double,
    pendingReceivables: Double,
    pendingPayables: Double,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.98f else 1f, label = "scale")
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            ),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = colors.surface.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Column(
            modifier = Modifier.padding(spacing.gridGap),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactStatItem(
                    label = "Income",
                    amount = income,
                    modifier = Modifier.weight(1f)
                )
                CompactStatItem(
                    label = "Expense",
                    amount = expense,
                    modifier = Modifier.weight(1f)
                )
            }
            
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.8.dp)

            Row(modifier = Modifier.fillMaxWidth()) {
                CompactStatItem(
                    label = "Receivable",
                    amount = pendingReceivables,
                    modifier = Modifier.weight(1f)
                )
                CompactStatItem(
                    label = "Payable",
                    amount = pendingPayables,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactStatItem(
    label: String,
    amount: Double,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NexTheme.colors.textMuted,
            fontWeight = FontWeight.Normal
        )
        Spacer(Modifier.height(NexTheme.spacing.xs))
        Text(
            text = amount.formatToBDT(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = NexTheme.colors.textPrimary
        )
    }
}
