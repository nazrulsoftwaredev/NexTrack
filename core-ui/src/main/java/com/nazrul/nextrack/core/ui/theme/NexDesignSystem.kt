package com.nazrul.nextrack.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class NexSpacing(
    val none: Dp = 0.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp,
    val huge: Dp = 48.dp,
    val massive: Dp = 64.dp
)

@Immutable
data class NexRadius(
    val none: Dp = 0.dp,
    val xs: Dp = 6.dp,
    val sm: Dp = 10.dp,
    val md: Dp = 14.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp,
    val full: Dp = 999.dp
)

@Immutable
data class NexElevation(
    val none: Dp = 0.dp,
    val xs: Dp = 1.dp,
    val sm: Dp = 2.dp,
    val md: Dp = 4.dp,
    val lg: Dp = 8.dp,
    val xl: Dp = 16.dp
)

val LocalNexSpacing = staticCompositionLocalOf { NexSpacing() }
val LocalNexRadius = staticCompositionLocalOf { NexRadius() }
val LocalNexElevation = staticCompositionLocalOf { NexElevation() }

object NexTheme {
    val spacing: NexSpacing
        @Composable get() = LocalNexSpacing.current

    val radius: NexRadius
        @Composable get() = LocalNexRadius.current

    val elevation: NexElevation
        @Composable get() = LocalNexElevation.current
}

// Legacy compat aliases
@Suppress("unused")
object Dimensions {
    val SpacingSmall = 4.dp
    val SpacingMedium = 8.dp
    val SpacingLarge = 16.dp
    val SpacingExtraLarge = 24.dp
    val SpacingHuge = 32.dp
    val CornerRadiusSmall = 6.dp
    val CornerRadiusMedium = 10.dp
    val CornerRadiusLarge = 14.dp
    val CornerRadiusExtraLarge = 20.dp
    val CornerRadiusFull = 999.dp
    val ElevationSmall = 2.dp
    val ElevationMedium = 4.dp
    val ElevationLarge = 8.dp
    val IconSmall = 18.dp
    val IconMedium = 24.dp
    val IconLarge = 32.dp
}
