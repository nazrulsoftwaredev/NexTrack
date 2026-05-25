package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NexTheme.colors.card,
    contentColor: Color = NexTheme.colors.textPrimary,
    shape: Shape = RoundedCornerShape(NexTheme.radius.lg),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.border(
            width = 1.dp,
            color = NexTheme.colors.border.copy(alpha = 0.5f),
            shape = shape
        ),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = NexTheme.elevation.none)
    ) {
        Column(modifier = Modifier.padding(NexTheme.spacing.lg)) {
            content()
        }
    }
}
