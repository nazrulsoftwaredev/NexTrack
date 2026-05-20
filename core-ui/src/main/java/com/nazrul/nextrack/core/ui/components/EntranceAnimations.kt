package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Staggered entrance — smooth spring-based fade + slide up with cascading delay.
 * Uses graphicsLayer for GPU-accelerated rendering (no recomposition during animation).
 */
@Composable
fun StaggeredEntrance(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    var triggered by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            delay(index * 40L)
            triggered = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_$index"
    )

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 24f
        }
    ) {
        content()
    }
}

/**
 * Scale entrance — pops in with a subtle scale + fade for cards and buttons.
 */
@Composable
fun ScaleEntrance(
    visible: Boolean,
    delayMs: Long = 0,
    content: @Composable () -> Unit
) {
    var triggered by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            delay(delayMs)
            triggered = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "scale_entrance"
    )

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress
            scaleX = 0.92f + (progress * 0.08f)
            scaleY = 0.92f + (progress * 0.08f)
        }
    ) {
        content()
    }
}
