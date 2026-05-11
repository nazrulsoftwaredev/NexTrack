package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val actions = remember {
        listOf(
            QuickActionUi("Income", Icons.Rounded.Add, Success400, "income"),
            QuickActionUi("Expense", Icons.Rounded.Remove, Error400, "expense"),
            QuickActionUi("Due", Icons.Rounded.Flag, Warning400, "due"),
            QuickActionUi("Transfer", Icons.AutoMirrored.Rounded.CompareArrows, Accent400, "transfer"),
            QuickActionUi("Wallet", Icons.Rounded.AccountBalanceWallet, Primary400, "wallet")
        )
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        items(actions) { action ->
            GlassActionChip(
                label = action.label,
                icon = action.icon,
                color = action.color,
                onClick = { onActionClick(action.action) }
            )
        }
    }
}

@Composable
private fun GlassActionChip(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.height(56.dp), // Height reduced to 56dp for extreme density
        shape = RoundedCornerShape(NexTheme.radius.full),
        color = Neutral850.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp) // Icon circle reduced to 32dp
                    .background(color.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Neutral100
            )
        }
    }
}
