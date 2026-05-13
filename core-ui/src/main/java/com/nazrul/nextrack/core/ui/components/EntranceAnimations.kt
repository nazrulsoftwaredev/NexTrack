package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable

/**
 * Staggered entrance animation wrapper — each section fades + slides up
 * with a delay based on its index for a cascading reveal effect.
 */
@Composable
fun StaggeredEntrance(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 400,
                delayMillis = index * 60
            )
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = 400,
                delayMillis = index * 60
            ),
            initialOffsetY = { it / 8 }
        )
    ) {
        content()
    }
}
