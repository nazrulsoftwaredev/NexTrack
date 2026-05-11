package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.BorderStroke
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
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.Neutral600
import com.nazrul.nextrack.core.ui.theme.Neutral800

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Neutral800,
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(NexTheme.radius.lg),
    border: BorderStroke? = BorderStroke(NexTheme.elevation.xs, Neutral600.copy(alpha = 0.3f)),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        shape = shape,
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = NexTheme.elevation.none)
    ) {
        Column(modifier = Modifier.padding(NexTheme.spacing.lg)) {
            content()
        }
    }
}
