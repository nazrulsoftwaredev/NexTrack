package com.nazrul.nextrack.core.ui.theme

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.unit.IntOffset

object Animations {
    // Durations
    val FastDuration = 150
    val MediumDuration = 300
    val SlowDuration = 450
    val EmphasizedDuration = 500

    // Easing (Material 3 motion)
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    // Tweens
    val DefaultTween = tween<Float>(MediumDuration, easing = EmphasizedEasing)
    val FastTween = tween<Float>(FastDuration, easing = FastOutSlowInEasing)
    val SlowTween = tween<Float>(SlowDuration, easing = EmphasizedDecelerateEasing)

    // Navigation transitions
    val ScreenEnterTween = tween<Float>(MediumDuration, easing = EmphasizedDecelerateEasing)
    val ScreenExitTween = tween<Float>(MediumDuration, easing = EmphasizedAccelerateEasing)
    val ScreenEnterOffset = tween<IntOffset>(MediumDuration, easing = EmphasizedDecelerateEasing)
    val ScreenExitOffset = tween<IntOffset>(200, easing = EmphasizedAccelerateEasing)

    // Springs — Apple-like feel (low bounce, responsive)
    val DefaultSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val GentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    val SnappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessHigh
    )

    val SheetSpring = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow
    )

    // Enter/Exit specs for composables
    val fadeEnter = fadeIn(tween(MediumDuration, easing = EmphasizedDecelerateEasing))
    val fadeExit = fadeOut(tween(200, easing = EmphasizedAccelerateEasing))

    val slideUpEnter = slideInVertically(tween(MediumDuration, easing = EmphasizedDecelerateEasing)) { it / 4 } + fadeEnter
    val slideUpExit = slideOutVertically(tween(200, easing = EmphasizedAccelerateEasing)) { it / 4 } + fadeExit

    val slideInFromRight = slideInHorizontally(ScreenEnterOffset) { it }
    val slideOutToRight = slideOutHorizontally(ScreenExitOffset) { it }
    val slideInFromLeft = slideInHorizontally(ScreenEnterOffset) { -it }
    val slideOutToLeft = slideOutHorizontally(ScreenExitOffset) { -it / 3 }

    // Stagger utility for list animations
    fun staggerDelay(index: Int, baseDelay: Int = 30) = index * baseDelay
}
