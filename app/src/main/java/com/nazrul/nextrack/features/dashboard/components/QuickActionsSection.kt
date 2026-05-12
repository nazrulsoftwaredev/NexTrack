package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

private data class QuickActionUi(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val action: String
)

@Composable
fun QuickActionsSection(
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val actions = remember(colors) {
        listOf(
            QuickActionUi("Income", Icons.Rounded.TrendingUp, colors.success, "income"),
            QuickActionUi("Expense", Icons.Rounded.TrendingDown, colors.error, "expense"),
            QuickActionUi("Transfer", Icons.AutoMirrored.Rounded.CompareArrows, colors.primary, "transfer"),
            QuickActionUi("Due", Icons.Rounded.Flag, colors.warning, "due"),
            QuickActionUi("Project", Icons.Rounded.BusinessCenter, colors.accent, "work"),
            QuickActionUi("Wallet", Icons.Rounded.AccountBalanceWallet, colors.textSecondary, "wallet")
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {
        SectionHeader(
            title = "Quick Actions",
            modifier = Modifier.padding(horizontal = spacing.xs),
            action = null,
            onAction = {}
        )

        Column(
            modifier = Modifier.padding(horizontal = spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                actions.take(3).forEach { action ->
                    QuickActionCard(
                        label = action.label,
                        icon = action.icon,
                        color = action.color,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionClick(action.action) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                actions.drop(3).forEach { action ->
                    QuickActionCard(
                        label = action.label,
                        icon = action.icon,
                        color = action.color,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionClick(action.action) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = colors.surface.copy(alpha = 0.64f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        modifier = modifier.height(104.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(NexTheme.radius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
