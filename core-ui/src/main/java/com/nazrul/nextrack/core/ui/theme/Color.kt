package com.nazrul.nextrack.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════════════════════════════════
// BRAND
// ═══════════════════════════════════════════════════════════════════════════════

val BrandPrimary = Color(0xFF4F46E5) // Indigo 600
val BrandPrimaryDark = Color(0xFF4338CA) // Indigo 700
val BrandPrimaryLight = Color(0xFF818CF8) // Indigo 400
val Primary400 = BrandPrimaryLight
val Primary500 = Color(0xFF6366F1) // Indigo 500
val Primary200 = Color(0xFFC7D2FE) // Indigo 200

val BrandAccent = Color(0xFFF43F5E) // Rose 500
val Accent500 = BrandAccent
val BrandAccentDark = Color(0xFFE11D48) // Rose 600
val BrandAccentLight = Color(0xFFFDA4AF) // Rose 300

val BrandSecondary = Color(0xFF10B981) // Emerald 500
val BrandSecondaryDark = Color(0xFF059669) // Emerald 600
val BrandSecondaryLight = Color(0xFF6EE7B7) // Emerald 300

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
// Modern Midnight Slate theme for excellent contrast and premium styling
// ═══════════════════════════════════════════════════════════════════════════════

val SurfacePrimary = Color(0xFF0A0F1D)      // Dark deep navy-slate background
val SurfaceSecondary = Color(0xFF141D2F)    // Distinct secondary surface for fields
val SurfaceTertiary = Color(0xFF1E293B)     // Tertiary slate surface
val SurfaceElevated = Color(0xFF24324D)     // Lighter elevated surface for dialogs/modals
val SurfaceCard = Color(0xFF121B2A)         // Clean distinct color for cards
val SurfaceGlass = Color(0x1AFFFFFF)

// ═══════════════════════════════════════════════════════════════════════════════
// TEXT TOKENS
// High contrast readable slate text scale
// ═══════════════════════════════════════════════════════════════════════════════

val TextPrimary = Color(0xFFF8FAFC)         // Slate 50 (Crisp off-white)
val TextSecondary = Color(0xFFE2E8F0)       // Slate 200 (Highly readable secondary text)
val TextMuted = Color(0xFF94A3B8)           // Slate 400 (Informational/Muted text)
val TextDisabled = Color(0xFF64748B)        // Slate 500 (Disabled/Hint text)
val TextOnPrimary = Neutral0

// ═══════════════════════════════════════════════════════════════════════════════
// BORDER TOKENS
// High contrast, defined borders for inputs and divisions
// ═══════════════════════════════════════════════════════════════════════════════

val BorderSubtle = Color(0xFF1E293B)        // Subtle inner dividers (Slate 800)
val BorderDefault = Color(0xFF2D3B55)       // Standard visible borders for inputs
val BorderStrong = Color(0xFF3E4F70)        // Focus state/emphasis borders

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
        Color(0xFF1E2230),
        Color(0xFF0F1115)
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
