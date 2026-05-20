package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    val shimmerColors = listOf(
        Color.White.copy(alpha = 0.08f),
        Color.White.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.08f)
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "shimmer_translate"
    )
    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 200f, 0f),
        end = Offset(translateAnim + 200f, 0f)
    )
    Box(modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(brush))
}

@Composable
fun ShimmerCircle(size: Dp = 40.dp) {
    ShimmerBox(modifier = Modifier.size(size).clip(CircleShape), cornerRadius = size / 2)
}

/** Skeleton that mimics a transaction list item */
@Composable
fun TransactionItemSkeleton(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        ShimmerCircle(40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ShimmerBox(Modifier.fillMaxWidth(0.6f).height(14.dp))
            Spacer(Modifier.height(8.dp))
            ShimmerBox(Modifier.fillMaxWidth(0.4f).height(10.dp))
        }
        Spacer(Modifier.width(12.dp))
        ShimmerBox(Modifier.width(60.dp).height(14.dp))
    }
}

/** Skeleton that mimics a card */
@Composable
fun CardSkeleton(modifier: Modifier = Modifier, height: Dp = 120.dp) {
    ShimmerBox(modifier = modifier.fillMaxWidth().height(height), cornerRadius = 16.dp)
}
