package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalItem(
    title: String,
    targetAmount: String,
    currentAmount: String,
    remainingAmount: String,
    progress: Float,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    bottomContent: @Composable (() -> Unit)? = null,
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "GoalProgress"
    )

    val accentColor = if (isCompleted) colors.success else colors.primary
    val backgroundColor = if (isCompleted) colors.success.copy(alpha = 0.08f) else colors.card
    val borderColor = if (isCompleted) colors.success.copy(alpha = 0.12f) else colors.borderSubtle

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = (onClick != null || onLongClick != null),
                onClick = onClick ?: {},
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(radius.lg),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Target • $targetAmount",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(radius.sm))
                        .background(accentColor.copy(alpha = 0.1f))
                        .padding(horizontal = spacing.sm, vertical = 2.dp)
                ) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(radius.full)),
                color = accentColor,
                trackColor = colors.border.copy(alpha = 0.3f),
                strokeCap = StrokeCap.Round
            )

            // Footer stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = currentAmount,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isCompleted) "Status" else "Remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = if (isCompleted) "Completed" else remainingAmount,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isCompleted) colors.success else colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Optional bottom content
            bottomContent?.let {
                it()
            }
        }
    }
}
