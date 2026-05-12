package com.nazrul.nextrack.core.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Premium Fintech Palette ────────────────────────────────────────────────────
// Deep navy-black layered system with muted, sophisticated accents

// Backgrounds - deep layered navy system
val Neutral950 = Color(0xFF040711)   // Deepest void
val Neutral900 = Color(0xFF070B14)   // Primary background (deep navy-black)
val Neutral850 = Color(0xFF0C1220)   // Elevated surface layer 1
val Neutral800 = Color(0xFF0F172A)   // Card surface layer 2
val Neutral750 = Color(0xFF131C31)   // Raised surface
val Neutral700 = Color(0xFF1E293B)   // Interactive surface / borders
val Neutral600 = Color(0xFF334155)   // Borders / dividers
val Neutral500 = Color(0xFF475569)   // Muted text
val Neutral400 = Color(0xFF94A3B8)   // Secondary text
val Neutral300 = Color(0xFFCBD5E1)   // Body text
val Neutral200 = Color(0xFFE2E8F0)   // Primary text
val Neutral100 = Color(0xFFF1F5F9)   // Bright text

// Primary - Muted Indigo (less saturated, more premium)
val Primary600 = Color(0xFF4338CA)
val Primary500 = Color(0xFF5B5BD6)   // Main primary (muted indigo)
val Primary400 = Color(0xFF7C7CEB)
val Primary300 = Color(0xFFA5A5F7)
val Primary200 = Color(0xFFC4C4FC)

// Accent - Soft Cyan/Teal
val Accent500 = Color(0xFF0EA5E9)
val Accent400 = Color(0xFF38BDF8)
val Accent300 = Color(0xFF7DD3FC)

// Semantic - Muted tones (premium apps avoid neon)
val Success600 = Color(0xFF047857)
val Success500 = Color(0xFF10B981)   // Emerald for income
val Success400 = Color(0xFF34D399)

val Warning500 = Color(0xFFF59E0B)   // Amber for warnings
val Warning400 = Color(0xFFFBBF24)

val Error600 = Color(0xFFBE123C)
val Error500 = Color(0xFFF43F5E)     // Rose for expense
val Error400 = Color(0xFFFB7185)

// Gradients
val GradientPrimary = listOf(Primary500, Accent500)
val GradientSuccess = listOf(Success500, Color(0xFF06D6A0))
val GradientWarning = listOf(Warning500, Error500)
val GradientCard = listOf(Neutral800, Neutral850)
val GradientHero = listOf(
    Color(0xFF1E3A8A).copy(alpha = 0.20f),
    Color(0xFF7C3AED).copy(alpha = 0.08f),
    Color.Transparent
)

// Legacy aliases for backward compatibility
val Background = Neutral900
val Surface = Neutral800
val Primary = Primary500
val Success = Success500
val Error = Error500
val Warning = Warning500
val OnBackground = Neutral100
val OnSurface = Neutral100
val OnPrimary = Color.White
val SurfaceVariant = Neutral750
val Outline = Neutral600
