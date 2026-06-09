package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = NexTheme.colors.primary
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val shape = RoundedCornerShape(radius.full)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) selectedColor.copy(alpha = 0.12f) else colors.surfaceSecondary)
            .border(
                NexTheme.elevation.xs,
                if (selected) selectedColor.copy(alpha = 0.3f) else colors.border.copy(alpha = 0.5f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) selectedColor else colors.textSecondary
        )
    }
}
