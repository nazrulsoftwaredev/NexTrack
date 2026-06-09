package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme

private data class QuickActionUi(
    val label: String, val icon: ImageVector, val color: Color, val action: String
)

@Composable
fun QuickActionsSection(
    onActionClick: (String) -> Unit, modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val actions = remember(colors) {
        listOf(
            QuickActionUi(
                "Income",
                Icons.AutoMirrored.Rounded.TrendingUp,
                colors.success,
                "income"
            ),
            QuickActionUi(
                "Expense",
                Icons.AutoMirrored.Rounded.TrendingDown,
                colors.error,
                "expense"
            ),
            QuickActionUi(
                "Transfer",
                Icons.AutoMirrored.Rounded.CompareArrows,
                colors.primary,
                "transfer"
            ),
            QuickActionUi("Quick Due Add", Icons.Rounded.Flag, colors.warning, "quick_due_add"),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        SectionHeader(
            title = "Quick Actions",
            modifier = Modifier.padding(horizontal = spacing.xs),
            action = null,
            onAction = {})

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            actions.forEach { action ->
                ModernActionCard(
                    label = action.label,
                    icon = action.icon,
                    color = action.color,
                    modifier = Modifier.weight(1f),
                    onClick = { onActionClick(action.action) })
            }
        }
    }
}

@Composable
private fun ModernActionCard(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = colors.card,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickActionsSectionPreview() {
    NexTrackTheme {
        QuickActionsSection(
            onActionClick = {})
    }
}
