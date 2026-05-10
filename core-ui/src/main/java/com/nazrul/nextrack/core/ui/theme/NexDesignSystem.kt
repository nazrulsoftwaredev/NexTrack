package com.nazrul.nextrack.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class NexSpacing(
    val none: Dp = 0.dp,
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val huge: Dp = 48.dp
)

@Immutable
data class NexRadius(
    val none: Dp = 0.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val full: Dp = 999.dp
)

@Immutable
data class NexElevation(
    val none: Dp = 0.dp,
    val extraLow: Dp = 2.dp,
    val low: Dp = 4.dp,
    val medium: Dp = 8.dp,
    val high: Dp = 16.dp
)

val LocalNexSpacing = staticCompositionLocalOf { NexSpacing() }
val LocalNexRadius = staticCompositionLocalOf { NexRadius() }
val LocalNexElevation = staticCompositionLocalOf { NexElevation() }

object NexTheme {
    val spacing: NexSpacing
        @Composable
        get() = LocalNexSpacing.current

    val radius: NexRadius
        @Composable
        get() = LocalNexRadius.current

    val elevation: NexElevation
        @Composable
        get() = LocalNexElevation.current
}
