package com.nazrul.nextrack.features.analytics.components.loading

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AnalyticsSkeleton() {
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateX by transition.animateFloat(
        initialValue = -300f, targetValue = 300f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "x"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.05f)),
        start = Offset(translateX, 0f), end = Offset(translateX + 300f, 0f)
    )

    Column(
        Modifier.fillMaxSize().padding(horizontal = spacing.screenPadding, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
    ) {
        // Hero card placeholder
        Box(Modifier.fillMaxWidth().height(120.dp).background(shimmerBrush, RoundedCornerShape(radius.xl)))
        // Filter row placeholder
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            repeat(4) { Box(Modifier.width(56.dp).height(32.dp).background(shimmerBrush, RoundedCornerShape(radius.full))) }
        }
        // KPI grid placeholder
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            Box(Modifier.weight(1f).height(80.dp).background(shimmerBrush, RoundedCornerShape(radius.lg)))
            Box(Modifier.weight(1f).height(80.dp).background(shimmerBrush, RoundedCornerShape(radius.lg)))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.gridGap)) {
            Box(Modifier.weight(1f).height(80.dp).background(shimmerBrush, RoundedCornerShape(radius.lg)))
            Box(Modifier.weight(1f).height(80.dp).background(shimmerBrush, RoundedCornerShape(radius.lg)))
        }
        // Chart area placeholder
        Box(Modifier.fillMaxWidth().height(200.dp).background(shimmerBrush, RoundedCornerShape(radius.lg)))
    }
}
