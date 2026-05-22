package com.nazrul.nextrack.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.nazrul.nextrack.core.ui.theme.Animations

object NavTransitions {
    val fadeEnter: EnterTransition = Animations.fadeEnter
    val fadeExit: ExitTransition = Animations.fadeExit
    
    val pushEnter: EnterTransition = Animations.slideInFromRight
    val pushExit: ExitTransition = Animations.slideOutToRight
    val popEnter: EnterTransition = Animations.slideInFromLeft
    val popExit: ExitTransition = Animations.slideOutToRight
    
    val modalEnter: EnterTransition = Animations.slideUpEnter
    val modalExit: ExitTransition = Animations.slideUpExit
}
