package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*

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
            QuickActionUi("Income", Icons.Rounded.Add, Success400, "income"),
            QuickActionUi("Expense", Icons.Rounded.Remove, Error400, "expense"),
            QuickActionUi("Project", Icons.Rounded.BusinessCenter, Accent400, "work"),
            QuickActionUi("Due", Icons.Rounded.Flag, Warning400, "due"),
            QuickActionUi("Transfer", Icons.AutoMirrored.Rounded.CompareArrows, Accent400, "transfer"),
            QuickActionUi("Wallet", Icons.Rounded.AccountBalanceWallet, colors.primary, "wallet")
        )
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.screenPadding + 2.dp),
        contentPadding = PaddingValues(horizontal = spacing.cardPadding)
    ) {
        items(actions) { action ->
            QuickActionIcon(
                label = action.label,
                icon = action.icon,
                color = action.color,
                onClick = { onActionClick(action.action) }
            )
        }
    }
}

@Composable
private fun QuickActionIcon(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs + 2.dp),
        modifier = Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color.copy(alpha = 0.8f),
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary.copy(alpha = 0.7f),
            fontWeight = FontWeight.Medium
        )
    }
}
