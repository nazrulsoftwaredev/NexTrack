package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun ProjectItem(
    title: String,
    status: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
    clientName: String? = null,
    date: String? = null,
    progress: Int? = null,
    amount: String? = null,
    amountColor: Color? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    AppItem(
        headline = title,
        modifier = modifier,
        leadingContent = {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
        },
        middleContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (clientName != null) {
                    Text(
                        text = clientName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 80.dp)
                    )
                    Text("·", color = colors.border)
                }
                if (date != null) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
                if (progress != null && progress in 1..99) {
                    Text("·", color = colors.border)
                    Text(
                        text = "$progress%",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        trailingContent = amount?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor ?: colors.textSecondary
                )
            }
        },
        onClick = onClick,
        onLongClick = onLongClick,
        containerColor = Color.Transparent, // Project items in list often use transparent background
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    )
}
