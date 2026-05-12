package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun DashboardStatusChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.full),
        color = colors.surface.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs + 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
            if (!trailing.isNullOrBlank()) {
                HorizontalDivider(
                    modifier = Modifier.size(width = 1.dp, height = 10.dp),
                    color = Color.White.copy(alpha = 0.12f)
                )
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun rememberDashboardStatusIcon(isRefreshing: Boolean): Pair<ImageVector, Color> {
    val colors = NexTheme.colors
    return if (isRefreshing) {
        Icons.Rounded.Autorenew to colors.primary
    } else {
        Icons.Rounded.CloudDone to colors.success
    }
}

@Composable
fun rememberOfflineStatusIcon(isOffline: Boolean): Pair<ImageVector, Color> {
    val colors = NexTheme.colors
    return if (isOffline) {
        Icons.Rounded.CloudOff to colors.warning
    } else {
        Icons.Rounded.CloudDone to colors.success
    }
}
