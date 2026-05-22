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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexColors
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectItem(
    title: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
    clientName: String? = null,
    date: String? = null,
    progress: Int? = null,
    amount: String? = null,
    amountColor: Color? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val formattedProgress = remember(progress) {
        progress
            ?.takeIf { it in 1..99 }
            ?.let { "$it%" }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = onClick != null || onLongClick != null,
                onClick = onClick ?: {},
                onLongClick = onLongClick
            ),
        color = colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        shape = RoundedCornerShape(NexTheme.radius.md)
    ) {

        Row(
            modifier = Modifier.padding(
                horizontal = spacing.md,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Minimal Status Indicator
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {

                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {

                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                ProjectMetaRow(
                    clientName = clientName,
                    date = date,
                    progress = formattedProgress,
                    statusColor = statusColor,
                    colors = colors
                )
            }

            // Amount
            amount?.let {

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = it,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = amountColor ?: colors.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ProjectMetaRow(
    clientName: String?,
    date: String?,
    progress: String?,
    statusColor: Color,
    colors: NexColors
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        clientName?.let {

            MetaText(
                text = it,
                color = colors.textMuted,
                maxWidth = 90.dp
            )

            if (date != null || progress != null) {
                Separator()
            }
        }

        date?.let {

            MetaText(
                text = it,
                color = colors.textMuted
            )

            if (progress != null) {
                Separator()
            }
        }

        progress?.let {

            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetaText(
    text: String,
    color: Color,
    maxWidth: Dp = Dp.Unspecified
) {

    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = if (maxWidth != Dp.Unspecified) {
            Modifier.widthIn(max = maxWidth)
        } else {
            Modifier
        }
    )
}

@Composable
private fun Separator() {

    Text(
        text = "•",
        style = MaterialTheme.typography.labelSmall,
        color = NexTheme.colors.textMuted.copy(alpha = 0.7f)
    )
}