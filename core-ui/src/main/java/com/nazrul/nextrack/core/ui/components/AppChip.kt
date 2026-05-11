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
import com.nazrul.nextrack.core.ui.theme.Neutral600
import com.nazrul.nextrack.core.ui.theme.Neutral750
import com.nazrul.nextrack.core.ui.theme.Primary500

@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = Primary500
) {
    val shape = RoundedCornerShape(NexTheme.radius.full)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) selectedColor.copy(alpha = 0.15f) else Neutral750)
            .border(NexTheme.elevation.xs, if (selected) selectedColor.copy(alpha = 0.4f) else Neutral600.copy(alpha = 0.3f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = NexTheme.spacing.md, vertical = NexTheme.spacing.sm)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) selectedColor else Color.White.copy(alpha = 0.7f)
        )
    }
}
