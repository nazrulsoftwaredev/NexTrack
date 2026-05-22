package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NetworkMemberItem(
    name: String,
    avatarChar: String,
    subtext: String,
    relationshipType: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
    balance: String? = null,
    balanceColor: Color? = null,
    isDue: Boolean = false,
    transactionCount: Int = 0,
    lastActivity: Long? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val timeAgo = remember(lastActivity) {
        lastActivity?.let { formatTimeAgo(it) }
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
                    enabled = onClick != null || onLongClick != null,
                    onClick = onClick ?: {},
                    onLongClick = onLongClick
                )
                .padding(horizontal = spacing.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceVariant.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                Text(avatarChar.uppercase(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = colors.primary)
            }

            Spacer(Modifier.width(spacing.sm))

            // Content
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (subtext != relationshipType) {
                        Text(subtext, style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("•", style = MaterialTheme.typography.labelSmall, color = colors.textMuted.copy(alpha = 0.5f))
                    }
                    if (transactionCount > 0) {
                        Text("${transactionCount} txns", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text("•", style = MaterialTheme.typography.labelSmall, color = colors.textMuted.copy(alpha = 0.5f))
                    }
                    timeAgo?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                }
            }

            Spacer(Modifier.width(spacing.sm))

            // Right side - balance + badge
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                balance?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = balanceColor ?: colors.textPrimary, maxLines = 1)
                }
                Surface(color = colors.primary.copy(alpha = 0.1f), shape = CircleShape) {
                    Text(relationshipType, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp), style = MaterialTheme.typography.labelSmall, color = colors.primary, fontWeight = FontWeight.Medium)
                }
                if (isDue) {
                    Text("Due", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = colors.error)
                }
            }
        }
    }
}

private fun formatTimeAgo(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val days = diff / 86400000L
    return when {
        days < 1 -> "Today"
        days == 1L -> "1d ago"
        days < 7 -> "${days}d ago"
        days < 30 -> "${days / 7}w ago"
        days < 365 -> "${days / 30}mo ago"
        else -> "${days / 365}y ago"
    }
}
