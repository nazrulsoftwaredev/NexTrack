package com.nazrul.nextrack.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val NexDarkColorScheme = darkColorScheme(
    primary = Primary500,
    onPrimary = Color.White,
    primaryContainer = Primary600,
    onPrimaryContainer = Primary200,
    secondary = Accent500,
    onSecondary = Color.White,
    secondaryContainer = Accent500.copy(alpha = 0.15f),
    onSecondaryContainer = Accent300,
    tertiary = Warning500,
    onTertiary = Color.White,
    background = Neutral900,
    onBackground = Neutral100,
    surface = Neutral850,
    onSurface = Neutral100,
    surfaceVariant = Neutral750,
    onSurfaceVariant = Neutral300,
    outline = Neutral600,
    outlineVariant = Neutral700,
    error = Error500,
    onError = Color.White,
    errorContainer = Error600.copy(alpha = 0.2f),
    onErrorContainer = Error400,
    inverseSurface = Neutral200,
    inverseOnSurface = Neutral900,
    surfaceTint = Primary500
)

@Composable
fun NexTrackTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalNexSpacing provides NexSpacing(),
        LocalNexRadius provides NexRadius(),
        LocalNexElevation provides NexElevation(),
        LocalNexColors provides NexColors()
    ) {
        MaterialTheme(
            colorScheme = NexDarkColorScheme,
            typography = Typography,
            content = content
        )
    }
}
