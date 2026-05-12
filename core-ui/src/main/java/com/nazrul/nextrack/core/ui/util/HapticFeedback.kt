package com.nazrul.nextrack.core.ui.util

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

class HapticFeedback(private val view: View) {
    fun tick() = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    fun click() = view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    fun heavy() = view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    fun success() = view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    fun reject() = view.performHapticFeedback(HapticFeedbackConstants.REJECT)
}

@Composable
fun rememberHaptic(): HapticFeedback {
    val view = LocalView.current
    return remember(view) { HapticFeedback(view) }
}
