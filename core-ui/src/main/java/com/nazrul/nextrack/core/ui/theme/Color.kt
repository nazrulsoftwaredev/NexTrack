package com.nazrul.nextrack.core.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Core Palette ───────────────────────────────────────────────────────────────
// A refined dark palette with depth layers and vibrant accents

// Backgrounds - layered depth system
val Neutral950 = Color(0xFF0A0A0F)   // Deepest background
val Neutral900 = Color(0xFF111118)   // Primary background
val Neutral850 = Color(0xFF16161F)   // Elevated surface
val Neutral800 = Color(0xFF1C1C27)   // Card surface
val Neutral750 = Color(0xFF232330)   // Raised surface
val Neutral700 = Color(0xFF2A2A3A)   // Interactive surface
val Neutral600 = Color(0xFF3D3D52)   // Borders / dividers
val Neutral500 = Color(0xFF5C5C73)   // Muted text
val Neutral400 = Color(0xFF8888A0)   // Secondary text
val Neutral300 = Color(0xFFB0B0C8)   // Body text
val Neutral200 = Color(0xFFD4D4E8)   // Primary text
val Neutral100 = Color(0xFFF0F0FF)   // Bright text

// Primary - Electric Indigo
val Primary600 = Color(0xFF4F46E5)
val Primary500 = Color(0xFF6366F1)   // Main primary
val Primary400 = Color(0xFF818CF8)
val Primary300 = Color(0xFFA5B4FC)
val Primary200 = Color(0xFFC7D2FE)

// Accent - Cyan
val Accent500 = Color(0xFF06B6D4)
val Accent400 = Color(0xFF22D3EE)
val Accent300 = Color(0xFF67E8F9)

// Semantic
val Success600 = Color(0xFF059669)
val Success500 = Color(0xFF10B981)
val Success400 = Color(0xFF34D399)

val Warning500 = Color(0xFFF59E0B)
val Warning400 = Color(0xFFFBBF24)

val Error600 = Color(0xFFDC2626)
val Error500 = Color(0xFFEF4444)
val Error400 = Color(0xFFF87171)

// Gradients
val GradientPrimary = listOf(Primary500, Accent500)
val GradientSuccess = listOf(Success500, Color(0xFF06D6A0))
val GradientWarning = listOf(Warning500, Color(0xFFFF6B6B))
val GradientCard = listOf(Neutral800, Neutral850)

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
