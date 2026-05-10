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
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Dimensions
import com.nazrul.nextrack.core.ui.theme.Surface

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Surface.copy(alpha = 0.5f),
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(28.dp),
    border: BorderStroke? = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        shape = shape,
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        ) {
            content()
        }
    }
}
