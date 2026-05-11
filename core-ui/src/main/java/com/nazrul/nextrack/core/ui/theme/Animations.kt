package com.nazrul.nextrack.core.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object Animations {
    val FastDuration = 150
    val MediumDuration = 300
    val SlowDuration = 500

    val DefaultTween = tween<Float>(durationMillis = MediumDuration)
    val FastTween = tween<Float>(durationMillis = FastDuration)

    val DefaultSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val GentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )
}
