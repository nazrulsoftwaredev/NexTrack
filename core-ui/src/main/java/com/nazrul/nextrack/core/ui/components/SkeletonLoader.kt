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
import com.nazrul.nextrack.core.ui.theme.Neutral800

@Composable
fun SkeletonLoader(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Neutral800, Neutral700.copy(alpha = 0.6f), Neutral750, Neutral700.copy(alpha = 0.6f), Neutral800),
                start = Offset(offset, 0f),
                end = Offset(offset + 400f, 0f)
            ),
            shape
        )
    )
}
