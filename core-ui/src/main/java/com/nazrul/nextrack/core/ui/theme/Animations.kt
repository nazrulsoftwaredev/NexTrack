package com.nazrul.nextrack.core.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object Animations {
    val FastDuration = 200
    val MediumDuration = 400
    val SlowDuration = 600

    val DefaultTween = tween<Float>(durationMillis = MediumDuration)
    val FastTween = tween<Float>(durationMillis = FastDuration)
    
    val DefaultSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )
}
