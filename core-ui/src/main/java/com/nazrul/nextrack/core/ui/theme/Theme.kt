package com.nazrul.nextrack.core.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ═══════════════════════════════════════════════════════════════════════════════
// THEME MODE
// ═══════════════════════════════════════════════════════════════════════════════

enum class NexThemeMode {
    Light,
    Dark,
    Amoled,
    System
}

// ═══════════════════════════════════════════════════════════════════════════════
// THEME STATE
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexThemeState(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val mode: NexThemeMode
)

val LocalNexThemeMode = staticCompositionLocalOf {
    NexThemeMode.System
}

val LocalNexThemeState = staticCompositionLocalOf {
    NexThemeState(
        isDark = false,
        isAmoled = false,
        mode = NexThemeMode.System
    )
}

// ═══════════════════════════════════════════════════════════════════════════════
// MATERIAL COLOR SCHEMES
// ═══════════════════════════════════════════════════════════════════════════════

private val NexLightMaterialScheme = lightColorScheme(

    primary = BrandPrimary,
    onPrimary = Neutral0,
    primaryContainer = BrandPrimary.copy(alpha = 0.10f),
    onPrimaryContainer = BrandPrimaryDark,

    secondary = BrandSecondary,
    onSecondary = Neutral900,
    secondaryContainer = BrandSecondary.copy(alpha = 0.16f),
    onSecondaryContainer = Neutral900,

    tertiary = BrandAccent,
    onTertiary = Neutral0,
    tertiaryContainer = BrandAccent.copy(alpha = 0.16f),
    onTertiaryContainer = BrandAccentDark,

    background = Neutral50,
    onBackground = Neutral900,

    surface = Neutral0,
    onSurface = Neutral900,

    surfaceVariant = Neutral100,
    onSurfaceVariant = Neutral700,

    surfaceTint = BrandPrimary,

    outline = Neutral200,
    outlineVariant = Neutral100,

    error = Error600,
    onError = Neutral0,

    errorContainer = Error100,
    onErrorContainer = Error700,

    inverseSurface = Neutral900,
    inverseOnSurface = Neutral50
)

private val NexDarkMaterialScheme = darkColorScheme(

    primary = BrandPrimaryLight,
    onPrimary = Neutral0,
    primaryContainer = BrandPrimaryDark,
    onPrimaryContainer = Primary200,

    secondary = BrandSecondary,
    onSecondary = Neutral950,
    secondaryContainer = BrandSecondary.copy(alpha = 0.18f),
    onSecondaryContainer = BrandSecondaryLight,

    tertiary = BrandAccent,
    onTertiary = Neutral0,
    tertiaryContainer = BrandAccent.copy(alpha = 0.18f),
    onTertiaryContainer = BrandAccentLight,

    background = Neutral950,
    onBackground = Neutral50,

    surface = SurfacePrimary,
    onSurface = Neutral50,

    surfaceVariant = SurfaceSecondary,
    onSurfaceVariant = Neutral400,

    surfaceTint = BrandPrimaryLight,

    outline = BorderDefault,
    outlineVariant = BorderSubtle,

    error = Error500,
    onError = Neutral0,

    errorContainer = Error700.copy(alpha = 0.24f),
    onErrorContainer = Error200,

    inverseSurface = Neutral50,
    inverseOnSurface = Neutral950
)

private val NexAmoledMaterialScheme = darkColorScheme(

    primary = BrandPrimaryLight,
    onPrimary = Neutral0,
    primaryContainer = BrandPrimaryDark,
    onPrimaryContainer = Primary200,

    secondary = BrandSecondary,
    onSecondary = Neutral1000,
    secondaryContainer = BrandSecondary.copy(alpha = 0.14f),
    onSecondaryContainer = BrandSecondaryLight,

    tertiary = BrandAccent,
    onTertiary = Neutral0,
    tertiaryContainer = BrandAccent.copy(alpha = 0.16f),
    onTertiaryContainer = BrandAccentLight,

    background = Neutral1000,
    onBackground = Neutral0,

    surface = Color.Black,
    onSurface = Neutral0,

    surfaceVariant = Neutral950,
    onSurfaceVariant = Neutral300,

    surfaceTint = BrandPrimaryLight,

    outline = Color(0xFF1A1A1A),
    outlineVariant = Color(0xFF101010),

    error = Error400,
    onError = Neutral0,

    errorContainer = Error700.copy(alpha = 0.20f),
    onErrorContainer = Error200,

    inverseSurface = Neutral0,
    inverseOnSurface = Neutral1000
)

// ═══════════════════════════════════════════════════════════════════════════════
// MATERIAL SCHEME RESOLVER
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun resolveMaterialScheme(
    themeMode: NexThemeMode,
    dynamicColor: Boolean
): ColorScheme {

    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    val useDark = when (themeMode) {
        NexThemeMode.Dark -> true
        NexThemeMode.Amoled -> true
        NexThemeMode.Light -> false
        NexThemeMode.System -> systemDark
    }

    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return if (useDark) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
    }

    return when (themeMode) {
        NexThemeMode.Light -> NexLightMaterialScheme
        NexThemeMode.Dark -> NexDarkMaterialScheme
        NexThemeMode.Amoled -> NexAmoledMaterialScheme
        NexThemeMode.System -> {
            if (systemDark) {
                NexDarkMaterialScheme
            } else {
                NexLightMaterialScheme
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// NEX COLORS RESOLVER
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun resolveNexColors(
    themeMode: NexThemeMode
): NexColors {

    val systemDark = isSystemInDarkTheme()

    return when (themeMode) {
        NexThemeMode.Light -> NexLightColors
        NexThemeMode.Dark -> NexDarkColors
        NexThemeMode.Amoled -> NexAmoledColors
        NexThemeMode.System -> {
            if (systemDark) {
                NexDarkColors
            } else {
                NexLightColors
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// SYSTEM UI
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ConfigureSystemBars(
    darkTheme: Boolean,
    background: Color
) {

    val view = LocalView.current

    if (!view.isInEditMode) {

        SideEffect {

            val window = (view.context as Activity).window

            window.statusBarColor = background.toArgb()
            window.navigationBarColor = background.toArgb()

            WindowCompat
                .getInsetsController(window, view)
                .isAppearanceLightStatusBars = !darkTheme

            WindowCompat
                .getInsetsController(window, view)
                .isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// MAIN THEME
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun NexTrackTheme(

    themeMode: NexThemeMode = NexThemeMode.System,

    dynamicColor: Boolean = false,

    typography: Typography = Typography,

    shapes: Shapes = Shapes(),

    content: @Composable () -> Unit
) {

    val systemDark = isSystemInDarkTheme()

    val isDark = when (themeMode) {
        NexThemeMode.Dark -> true
        NexThemeMode.Amoled -> true
        NexThemeMode.Light -> false
        NexThemeMode.System -> systemDark
    }

    val isAmoled = themeMode == NexThemeMode.Amoled

    val materialScheme = resolveMaterialScheme(
        themeMode = themeMode,
        dynamicColor = dynamicColor
    )

    val nexColors = resolveNexColors(
        themeMode = themeMode
    )

    ConfigureSystemBars(
        darkTheme = isDark,
        background = materialScheme.background
    )

    CompositionLocalProvider(

        LocalNexThemeMode provides themeMode,

        LocalNexThemeState provides NexThemeState(
            isDark = isDark,
            isAmoled = isAmoled,
            mode = themeMode
        ),

        LocalNexSpacing provides NexSpacing(),

        LocalNexRadius provides NexRadius(),

        LocalNexElevation provides NexElevation(),

        LocalNexMotion provides NexMotion(),

        LocalNexOpacity provides NexOpacity(),

        LocalNexTypographyScale provides NexTypographyScale(),

        LocalNexColors provides nexColors

    ) {

        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
