package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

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
    onClick: (() -> Unit)? = null
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    AppItem(
        headline = name,
        modifier = modifier,
        supportingText = subtext,
        containerColor = colors.surface,
        leadingContent = {
            Box {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarChar,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .align(Alignment.BottomEnd)
                        .padding(1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                }
            }
        },
        middleContent = {
            TagPill(text = relationshipType, color = colors.primary)
        },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                if (balance != null && isDue) {
                    Text(
                        text = balance,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = balanceColor ?: colors.success
                    )
                }
                Text(
                    text = if (isDue) "Due" else "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDue) colors.error.copy(alpha = 0.7f) else colors.textMuted
                )
            }
        },
        onClick = onClick,
        contentPadding = PaddingValues(spacing.itemGap)
    )
}

@Composable
private fun TagPill(text: String, color: Color) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = CircleShape,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}
