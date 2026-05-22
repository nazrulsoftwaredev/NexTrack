package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        targetValue = progress.coerceIn(0f, 1f),
        label = "GoalProgress"
    )

    val accentColor = if (isCompleted) colors.success else colors.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.md,
                vertical = 14.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(modifier = Modifier.weight(1f)) {

                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    maxLines = 1
                )

                Text(
                    text = "Target • $targetAmount",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }

            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
            )
        }

        // Progress bar
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = accentColor,
            trackColor = accentColor.copy(alpha = 0.12f),
            strokeCap = StrokeCap.Round
        )

        // Footer stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "Saved • $currentAmount",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )

            Text(
                text = "Left • $remainingAmount",
                style = MaterialTheme.typography.labelMedium,
                color = if (isCompleted) colors.success else colors.textMuted
            )
        }

        // Optional bottom content
        bottomContent?.let {
            Spacer(modifier = Modifier.height(6.dp))
            it()
        }
    }
}