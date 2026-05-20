package com.nazrul.nextrack.core.ui.theme

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.unit.IntOffset

object Animations {
    // ─── Durations (Material 3 motion tokens) ────────────────────────────────────
    const val Short1 = 100
    const val Short2 = 150
    const val Medium1 = 250
    const val Medium2 = 350
    const val Long1 = 450
    const val Long2 = 550

    // ─── Easing (Material 3 Emphasized) ──────────────────────────────────────────
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val StandardDecelerate = CubicBezierEasing(0f, 0f, 0f, 1f)
    val StandardAccelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    // ─── Springs (iOS-like feel) ─────────────────────────────────────────────────
    val DefaultSpring = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
    val GentleSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    val SnappySpring = spring<Float>(dampingRatio = 0.75f, stiffness = Spring.StiffnessHigh)
    val SheetSpring = spring<Float>(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
    val BouncySpring = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    // ─── Navigation Transitions (shared axis Z — forward/backward) ───────────────
    private val NavEnterOffset = tween<IntOffset>(Medium2, easing = EmphasizedDecelerate)
    private val NavExitOffset = tween<IntOffset>(Medium1, easing = EmphasizedAccelerate)
    private val NavFadeIn = tween<Float>(Medium1, delayMillis = Short1, easing = StandardDecelerate)
    private val NavFadeOut = tween<Float>(Short2, easing = StandardAccelerate)

    val slideInFromRight: EnterTransition = slideInHorizontally(NavEnterOffset) { (it * 0.25f).toInt() } +
            fadeIn(NavFadeIn)
    val slideOutToRight: ExitTransition = slideOutHorizontally(NavExitOffset) { (it * 0.25f).toInt() } +
            fadeOut(NavFadeOut)
    val slideInFromLeft: EnterTransition = slideInHorizontally(NavEnterOffset) { -(it * 0.25f).toInt() } +
            fadeIn(NavFadeIn)
    val slideOutToLeft: ExitTransition = slideOutHorizontally(NavExitOffset) { -(it * 0.1f).toInt() } +
            fadeOut(NavFadeOut)

    // ─── Tab/Pager Transitions (shared axis X — lateral) ─────────────────────────
    val fadeEnter: EnterTransition = fadeIn(tween(Medium1, easing = StandardDecelerate))
    val fadeExit: ExitTransition = fadeOut(tween(Short2, easing = StandardAccelerate))

    // ─── Content Transitions (vertical reveal) ──────────────────────────────────
    val slideUpEnter: EnterTransition = slideInVertically(
        tween(Medium2, easing = EmphasizedDecelerate)
    ) { it / 6 } + fadeIn(tween(Medium1, easing = StandardDecelerate))

    val slideUpExit: ExitTransition = slideOutVertically(
        tween(Medium1, easing = EmphasizedAccelerate)
    ) { -it / 8 } + fadeOut(tween(Short2, easing = StandardAccelerate))

    // ─── Stagger utility ─────────────────────────────────────────────────────────
    fun staggerDelay(index: Int, baseDelay: Int = 40) = index * baseDelay
}
