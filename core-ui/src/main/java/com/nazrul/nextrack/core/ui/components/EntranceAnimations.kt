package com.nazrul.nextrack.core.ui.components

import androidx.compose.runtime.Composable

/**
 * Renders content directly without animation.
 */
@Composable
fun StaggeredEntrance(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    if (visible) content()
}

/**
 * Renders content directly without animation.
 */
@Composable
fun ScaleEntrance(
    visible: Boolean,
    delayMs: Long = 0,
    content: @Composable () -> Unit
) {
    if (visible) content()
}
