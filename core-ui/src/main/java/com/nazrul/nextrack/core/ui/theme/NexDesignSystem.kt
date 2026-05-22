package com.nazrul.nextrack.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ═══════════════════════════════════════════════════════════════════════════════
// SPACING SYSTEM
// 4pt Grid
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexSpacing(

    // Base
    val none: Dp = 0.dp,
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp,
    val huge: Dp = 40.dp,
    val massive: Dp = 56.dp,

    // Semantic
    val screenHorizontal: Dp = 20.dp,
    val screenPadding: Dp = 20.dp,
    val screenVertical: Dp = 16.dp,

    val cardPadding: Dp = 16.dp,
    val cardPaddingLarge: Dp = 24.dp,

    val sectionGap: Dp = 28.dp,
    val itemGap: Dp = 12.dp,
    val gridGap: Dp = 14.dp,
    val chipGap: Dp = 8.dp,

    // Components
    val buttonHeight: Dp = 56.dp,
    val inputHeight: Dp = 56.dp,
    val appBarHeight: Dp = 64.dp,
    val bottomBarHeight: Dp = 72.dp,

    // Icons
    val iconXs: Dp = 14.dp,
    val iconSm: Dp = 18.dp,
    val iconMd: Dp = 24.dp,
    val iconLg: Dp = 32.dp,
    val iconXl: Dp = 40.dp
)

// ═══════════════════════════════════════════════════════════════════════════════
// RADIUS SYSTEM
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexRadius(
    val none: Dp = 0.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 28.dp,
    val pill: Dp = 999.dp,
    val full: Dp = 999.dp
)

// ═══════════════════════════════════════════════════════════════════════════════
// ELEVATION SYSTEM
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexElevation(
    val none: Dp = 0.dp,
    val xs: Dp = 1.dp,
    val sm: Dp = 2.dp,
    val md: Dp = 4.dp,
    val lg: Dp = 8.dp,
    val xl: Dp = 16.dp,
    val xxl: Dp = 24.dp
)

// ═══════════════════════════════════════════════════════════════════════════════
// MOTION TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexMotion(
    val fast: Int = 150,
    val medium: Int = 300,
    val slow: Int = 500
)

// ═══════════════════════════════════════════════════════════════════════════════
// OPACITY TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexOpacity(
    val disabled: Float = 0.38f,
    val muted: Float = 0.60f,
    val subtle: Float = 0.08f,
    val hover: Float = 0.12f,
    val pressed: Float = 0.16f,
    val focus: Float = 0.20f
)

// ═══════════════════════════════════════════════════════════════════════════════
// TYPOGRAPHY TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
data class NexTypographyScale(

    val displayLarge: TextUnit = 40.sp,
    val displayMedium: TextUnit = 34.sp,
    val displaySmall: TextUnit = 30.sp,

    val headlineLarge: TextUnit = 28.sp,
    val headlineMedium: TextUnit = 24.sp,
    val headlineSmall: TextUnit = 20.sp,

    val titleLarge: TextUnit = 18.sp,
    val titleMedium: TextUnit = 16.sp,
    val titleSmall: TextUnit = 14.sp,

    val bodyLarge: TextUnit = 16.sp,
    val bodyMedium: TextUnit = 14.sp,
    val bodySmall: TextUnit = 12.sp,

    val labelLarge: TextUnit = 14.sp,
    val labelMedium: TextUnit = 12.sp,
    val labelSmall: TextUnit = 11.sp
)

// ═══════════════════════════════════════════════════════════════════════════════
// COLOR SYSTEM
// ═══════════════════════════════════════════════════════════════════════════════

@Stable
data class NexColors(

    // Backgrounds
    val background: Color,
    val backgroundSecondary: Color,

    // Surfaces
    val surface: Color,
    val surfaceSecondary: Color,
    val surfaceTertiary: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val card: Color,
    val cardElevated: Color,

    // Brand
    val primary: Color,
    val primaryVariant: Color,
    val accent: Color,
    val secondary: Color,

    // Text
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textDisabled: Color,
    val textOnPrimary: Color,

    // Borders
    val border: Color,
    val borderSubtle: Color,
    val divider: Color,

    // Status
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,

    // Finance
    val income: Color,
    val expense: Color,
    val pending: Color,
    val investment: Color,

    // Priority
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val priorityCritical: Color,

    // Utility
    val shimmer: Color,
    val overlay: Color,
    val glow: Color
)

// ═══════════════════════════════════════════════════════════════════════════════
// DARK THEME
// ═══════════════════════════════════════════════════════════════════════════════

val NexDarkColors = NexColors(

    background = Neutral950,
    backgroundSecondary = Neutral900,

    surface = SurfacePrimary,
    surfaceSecondary = SurfaceSecondary,
    surfaceTertiary = SurfaceTertiary,
    surfaceVariant = SurfaceSecondary,
    surfaceElevated = SurfaceElevated,

    card = SurfaceCard,
    cardElevated = Neutral800,

    primary = BrandPrimaryLight,
    primaryVariant = BrandPrimary,
    accent = BrandAccent,
    secondary = BrandSecondary,

    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    textDisabled = TextDisabled,
    textOnPrimary = TextOnPrimary,

    border = BorderDefault,
    borderSubtle = BorderSubtle,
    divider = BorderSubtle,

    success = Success500,
    warning = Warning500,
    error = Error500,
    info = Info500,

    income = FinanceIncome,
    expense = FinanceExpense,
    pending = FinancePending,
    investment = FinanceInvestment,

    priorityLow = PriorityLow,
    priorityMedium = PriorityMedium,
    priorityHigh = PriorityHigh,
    priorityCritical = PriorityCritical,

    shimmer = Neutral800,
    overlay = OverlayDark,
    glow = BrandPrimary.copy(alpha = 0.12f)
)

// ═══════════════════════════════════════════════════════════════════════════════
// LIGHT THEME
// ═══════════════════════════════════════════════════════════════════════════════

val NexLightColors = NexColors(

    background = Neutral50,
    backgroundSecondary = Neutral100,

    surface = Neutral0,
    surfaceSecondary = Neutral50,
    surfaceTertiary = Neutral100,
    surfaceVariant = Neutral100,
    surfaceElevated = Neutral0,

    card = Neutral0,
    cardElevated = Neutral0,

    primary = BrandPrimary,
    primaryVariant = BrandPrimaryDark,
    accent = BrandAccentDark,
    secondary = BrandSecondaryDark,

    textPrimary = Neutral900,
    textSecondary = Neutral700,
    textMuted = Neutral500,
    textDisabled = Neutral400,
    textOnPrimary = Neutral0,

    border = Neutral200,
    borderSubtle = Neutral100,
    divider = Neutral200,

    success = Success700,
    warning = Warning700,
    error = Error600,
    info = Info600,

    income = Success700,
    expense = Error600,
    pending = Warning700,
    investment = BrandPrimary,

    priorityLow = Success500,
    priorityMedium = Warning500,
    priorityHigh = Error500,
    priorityCritical = Error700,

    shimmer = Neutral200,
    overlay = OverlayLight,
    glow = BrandPrimary.copy(alpha = 0.06f)
)

// ═══════════════════════════════════════════════════════════════════════════════
// AMOLED THEME
// ═══════════════════════════════════════════════════════════════════════════════

val NexAmoledColors = NexColors(

    background = Neutral1000,
    backgroundSecondary = Neutral950,

    surface = Color.Black,
    surfaceSecondary = Neutral950,
    surfaceTertiary = Neutral900,
    surfaceVariant = Neutral900,
    surfaceElevated = Neutral900,

    card = Color(0xFF050505),
    cardElevated = Color(0xFF101010),

    primary = BrandPrimaryLight,
    primaryVariant = BrandPrimary,
    accent = BrandAccent,
    secondary = BrandSecondary,

    textPrimary = Neutral0,
    textSecondary = Neutral300,
    textMuted = Neutral500,
    textDisabled = Neutral600,
    textOnPrimary = Neutral0,

    border = Color(0xFF1A1A1A),
    borderSubtle = Color(0xFF111111),
    divider = Color(0xFF1A1A1A),

    success = Success400,
    warning = Warning400,
    error = Error400,
    info = Info400,

    income = Success400,
    expense = Error400,
    pending = Warning400,
    investment = BrandPrimaryLight,

    priorityLow = Success400,
    priorityMedium = Warning400,
    priorityHigh = Error400,
    priorityCritical = Error700,

    shimmer = Neutral900,
    overlay = OverlayDark,
    glow = BrandPrimaryLight.copy(alpha = 0.10f)
)

// ═══════════════════════════════════════════════════════════════════════════════
// COMPOSITION LOCALS
// ═══════════════════════════════════════════════════════════════════════════════

val LocalNexSpacing = staticCompositionLocalOf { NexSpacing() }
val LocalNexRadius = staticCompositionLocalOf { NexRadius() }
val LocalNexElevation = staticCompositionLocalOf { NexElevation() }
val LocalNexMotion = staticCompositionLocalOf { NexMotion() }
val LocalNexOpacity = staticCompositionLocalOf { NexOpacity() }
val LocalNexTypographyScale = staticCompositionLocalOf { NexTypographyScale() }
val LocalNexColors = staticCompositionLocalOf { NexDarkColors }

// ═══════════════════════════════════════════════════════════════════════════════
// THEME ACCESSORS
// ═══════════════════════════════════════════════════════════════════════════════

object NexTheme {

    val spacing: NexSpacing
        @Composable get() = LocalNexSpacing.current

    val radius: NexRadius
        @Composable get() = LocalNexRadius.current

    val elevation: NexElevation
        @Composable get() = LocalNexElevation.current

    val motion: NexMotion
        @Composable get() = LocalNexMotion.current

    val opacity: NexOpacity
        @Composable get() = LocalNexOpacity.current

    val typographyScale: NexTypographyScale
        @Composable get() = LocalNexTypographyScale.current

    val colors: NexColors
        @Composable get() = LocalNexColors.current
}
