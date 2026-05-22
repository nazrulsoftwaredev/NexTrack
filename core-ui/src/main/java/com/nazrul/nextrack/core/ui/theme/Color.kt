package com.nazrul.nextrack.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════════════════════════════════
// BRAND
// ═══════════════════════════════════════════════════════════════════════════════

val BrandPrimary = Color(0xFF1D4ED8)
val BrandPrimaryDark = Color(0xFF1E40AF)
val BrandPrimaryLight = Color(0xFF60A5FA)
val Primary400 = BrandPrimaryLight
val Primary500 = BrandPrimary
val Primary200 = Color(0xFFBFDBFE)

val BrandAccent = Color(0xFFFF7A59)
val Accent500 = BrandAccent
val BrandAccentDark = Color(0xFFE85D3F)
val BrandAccentLight = Color(0xFFFFB199)

val BrandSecondary = Color(0xFFFACC15)
val BrandSecondaryDark = Color(0xFFEAB308)
val BrandSecondaryLight = Color(0xFFFDE68A)

// ═══════════════════════════════════════════════════════════════════════════════
// NEUTRAL SCALE (TRUE DESIGN SCALE)
// Optimized for AMOLED + Fintech UI
// ═══════════════════════════════════════════════════════════════════════════════

val Neutral0 = Color(0xFFFFFFFF)
val Neutral25 = Color(0xFFFCFCFD)
val Neutral50 = Color(0xFFF8FAFC)
val Neutral100 = Color(0xFFF1F5F9)
val Neutral200 = Color(0xFFE2E8F0)
val Neutral300 = Color(0xFFCBD5E1)
val Neutral400 = Color(0xFF94A3B8)
val Neutral500 = Color(0xFF64748B)
val Neutral600 = Color(0xFF475569)
val Neutral700 = Color(0xFF334155)
val Neutral750 = Color(0xFF26334D)
val Neutral800 = Color(0xFF1E293B)
val Neutral850 = Color(0xFF172033)
val Neutral900 = Color(0xFF0F172A)
val Neutral950 = Color(0xFF020617)
val Neutral1000 = Color(0xFF000000)

// ═══════════════════════════════════════════════════════════════════════════════
// SUCCESS
// ═══════════════════════════════════════════════════════════════════════════════

val Success50 = Color(0xFFF0FDF4)
val Success100 = Color(0xFFDCFCE7)
val Success200 = Color(0xFFBBF7D0)
val Success300 = Color(0xFF86EFAC)
val Success400 = Color(0xFF4ADE80)
val Success500 = Color(0xFF22C55E)
val Success600 = Color(0xFF16A34A)
val Success700 = Color(0xFF15803D)
val Success800 = Color(0xFF166534)

// ═══════════════════════════════════════════════════════════════════════════════
// ERROR
// ═══════════════════════════════════════════════════════════════════════════════

val Error50 = Color(0xFFFEF2F2)
val Error100 = Color(0xFFFEE2E2)
val Error200 = Color(0xFFFECACA)
val Error300 = Color(0xFFFCA5A5)
val Error400 = Color(0xFFF87171)
val Error500 = Color(0xFFEF4444)
val Error600 = Color(0xFFDC2626)
val Error700 = Color(0xFFB91C1C)
val Error800 = Color(0xFF991B1B)

// ═══════════════════════════════════════════════════════════════════════════════
// WARNING
// ═══════════════════════════════════════════════════════════════════════════════

val Warning50 = Color(0xFFFFFBEB)
val Warning100 = Color(0xFFFEF3C7)
val Warning200 = Color(0xFFFDE68A)
val Warning300 = Color(0xFFFCD34D)
val Warning400 = Color(0xFFFBBF24)
val Warning500 = Color(0xFFF59E0B)
val Warning600 = Color(0xFFD97706)
val Warning700 = Color(0xFFB45309)

// ═══════════════════════════════════════════════════════════════════════════════
// INFO
// ═══════════════════════════════════════════════════════════════════════════════

val Info400 = Color(0xFF38BDF8)
val Info500 = Color(0xFF0EA5E9)
val Info600 = Color(0xFF0284C7)

// ═══════════════════════════════════════════════════════════════════════════════
// FINANCE TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

val FinanceIncome = Success500
val FinanceExpense = Error500
val FinancePending = Warning500
val FinanceInvestment = BrandPrimary
val FinanceSavings = Info500
val FinanceOverdue = Error700
val FinanceCompleted = Success600

// ═══════════════════════════════════════════════════════════════════════════════
// PRIORITY TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

val PriorityLow = Success400
val PriorityMedium = Warning500
val PriorityHigh = Error500
val PriorityCritical = Error700

// ═══════════════════════════════════════════════════════════════════════════════
// SURFACE TOKENS
// Material 3 + AMOLED hierarchy
// ═══════════════════════════════════════════════════════════════════════════════

val SurfacePrimary = Neutral900
val SurfaceSecondary = Neutral850
val SurfaceTertiary = Neutral800
val SurfaceElevated = Color(0xFF202B3C)
val SurfaceCard = Color(0xFF1B2434)
val SurfaceGlass = Color(0x33FFFFFF)

// ═══════════════════════════════════════════════════════════════════════════════
// TEXT TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

val TextPrimary = Neutral50
val TextSecondary = Neutral300
val TextMuted = Neutral500
val TextDisabled = Neutral600
val TextOnPrimary = Neutral0

// ═══════════════════════════════════════════════════════════════════════════════
// BORDER TOKENS
// ═══════════════════════════════════════════════════════════════════════════════

val BorderSubtle = Color(0x1FFFFFFF)
val BorderDefault = Color(0x14FFFFFF)
val BorderStrong = Color(0x29FFFFFF)

// ═══════════════════════════════════════════════════════════════════════════════
// OVERLAYS
// ═══════════════════════════════════════════════════════════════════════════════

val OverlayDark = Color(0x99000000)
val OverlayLight = Color(0x66FFFFFF)

// ═══════════════════════════════════════════════════════════════════════════════
// GRADIENTS
// Use immutable lists to avoid reallocations
// ═══════════════════════════════════════════════════════════════════════════════

@Immutable
object NexGradients {

    val Primary = listOf(
        BrandPrimary,
        BrandAccent
    )

    val Success = listOf(
        Success500,
        Color(0xFF06D6A0)
    )

    val Warning = listOf(
        Warning500,
        Error500
    )

    val Hero = listOf(
        BrandPrimary.copy(alpha = 0.18f),
        BrandAccent.copy(alpha = 0.10f),
        Color.Transparent
    )

    val PremiumCard = listOf(
        Color(0xFF1E293B),
        Color(0xFF0F172A)
    )

    val Glass = listOf(
        Color(0x33FFFFFF),
        Color(0x11FFFFFF)
    )
}

// ═══════════════════════════════════════════════════════════════════════════════
// MATERIAL 3 MAPPINGS
// ═══════════════════════════════════════════════════════════════════════════════

val Primary = BrandPrimary
val OnPrimary = Neutral0

val Background = Neutral950
val OnBackground = Neutral50

val Surface = SurfacePrimary
val OnSurface = Neutral50

val SurfaceVariant = SurfaceSecondary
val Outline = BorderStrong

val Success = Success500
val Error = Error500
val Warning = Warning500

// ═══════════════════════════════════════════════════════════════════════════════
// CHART COLORS
// Better differentiation for analytics
// ═══════════════════════════════════════════════════════════════════════════════

val ChartBlue = Color(0xFF3B82F6)
val ChartGreen = Color(0xFF10B981)
val ChartOrange = Color(0xFFF59E0B)
val ChartPurple = Color(0xFF8B5CF6)
val ChartRed = Color(0xFFEF4444)
val ChartCyan = Color(0xFF06B6D4)

// ═══════════════════════════════════════════════════════════════════════════════
// WALLET COLORS
// Useful for dynamic wallet cards
// ═══════════════════════════════════════════════════════════════════════════════

val WalletBlue = Color(0xFF2563EB)
val WalletPurple = Color(0xFF7C3AED)
val WalletEmerald = Color(0xFF059669)
val WalletOrange = Color(0xFFEA580C)
val WalletPink = Color(0xFFDB2777)
val WalletGold = Color(0xFFEAB308)
