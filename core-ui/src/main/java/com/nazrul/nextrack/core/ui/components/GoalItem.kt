package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun GoalItem(
    title: String,
    targetAmount: String,
    currentAmount: String,
    remainingAmount: String,
    progress: Float,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    bottomContent: @Composable (() -> Unit)? = null
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "GoalProgress"
    )

    AppCard(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "Target: $targetAmount",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = if (isCompleted) colors.success else colors.primary
            )
        }

        Spacer(modifier = Modifier.height(spacing.md))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(spacing.sm),
            color = if (isCompleted) colors.success else colors.primary,
            trackColor = (if (isCompleted) colors.success else colors.primary).copy(alpha = 0.1f),
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Saved: $currentAmount",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            Text(
                text = "Left: $remainingAmount",
                style = MaterialTheme.typography.labelSmall,
                color = if (!isCompleted) colors.textMuted else colors.success
            )
        }

        if (bottomContent != null) {
            Spacer(modifier = Modifier.height(spacing.md))
            bottomContent()
        }
    }
}
