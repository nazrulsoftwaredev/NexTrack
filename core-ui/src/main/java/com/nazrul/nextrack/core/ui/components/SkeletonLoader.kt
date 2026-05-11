package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Neutral700
import com.nazrul.nextrack.core.ui.theme.Neutral750

@Composable
fun SkeletonLoader(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(8.dp)
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "shimmer_offset"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Neutral750, Neutral700, Neutral750),
                start = Offset.Zero,
                end = Offset(offset, offset)
            ),
            shape
        )
    )
}
