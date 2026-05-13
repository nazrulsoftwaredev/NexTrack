package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.longPressable(
    onClick: () -> Unit = {},
    onLongPress: () -> Unit
): Modifier = this.combinedClickable(
    onClick = onClick,
    onLongClick = onLongPress
)

@Composable
fun rememberHaptic() = LocalHapticFeedback.current

fun androidx.compose.ui.hapticfeedback.HapticFeedback.tick() =
    performHapticFeedback(HapticFeedbackType.TextHandleMove)

fun androidx.compose.ui.hapticfeedback.HapticFeedback.heavy() =
    performHapticFeedback(HapticFeedbackType.LongPress)
