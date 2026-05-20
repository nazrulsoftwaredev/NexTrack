package com.nazrul.nextrack.core.ui.theme

import androidx.compose.ui.graphics.Color

// ─── NexTrack Premium Dark Theme ────────────────────────────────────────────────
// Inspired by: Revolut, Mercury, Linear — warm charcoal with electric accents
// Philosophy: Deep but not cold. Rich but not noisy. Readable at a glance.

// ─── Neutral Scale (Warm Charcoal) ──────────────────────────────────────────────
// Slight warm undertone (not blue-navy, not pure gray)
val Neutral950 = Color(0xFF09090B)   // True black (OLED)
val Neutral900 = Color(0xFF0C0C0F)   // App background
val Neutral850 = Color(0xFF141417)   // Surface layer 1 (cards)
val Neutral800 = Color(0xFF1A1A1F)   // Surface layer 2 (elevated)
val Neutral750 = Color(0xFF212126)   // Raised elements
val Neutral700 = Color(0xFF2C2C33)   // Borders / interactive
val Neutral600 = Color(0xFF3F3F46)   // Subtle borders
val Neutral500 = Color(0xFF5E5E6A)   // Muted text / icons
val Neutral400 = Color(0xFF9494A3)   // Secondary text
val Neutral300 = Color(0xFFBBBBC7)   // Body text
val Neutral200 = Color(0xFFDDDDE3)   // Primary text
val Neutral100 = Color(0xFFF4F4F7)   // Headings / emphasis

// ─── Primary (Electric Violet — distinctive, modern) ────────────────────────────
val Primary600 = Color(0xFF6D28D9)   // Pressed state
val Primary500 = Color(0xFF8B5CF6)   // Main brand color
val Primary400 = Color(0xFFA78BFA)   // Hover / active
val Primary300 = Color(0xFFC4B5FD)   // Light accent
val Primary200 = Color(0xFFDDD6FE)   // Subtle tint

// ─── Accent (Cyan — complementary to violet) ────────────────────────────────────
val Accent500 = Color(0xFF06B6D4)
val Accent400 = Color(0xFF22D3EE)
val Accent300 = Color(0xFF67E8F9)

// ─── Semantic Colors (Refined, not neon) ────────────────────────────────────────
val Success600 = Color(0xFF059669)
val Success500 = Color(0xFF10B981)   // Income / positive
val Success400 = Color(0xFF34D399)

val Warning500 = Color(0xFFF59E0B)   // Caution / pending
val Warning400 = Color(0xFFFBBF24)

val Error600 = Color(0xFFDC2626)
val Error500 = Color(0xFFEF4444)     // Expense / negative
val Error400 = Color(0xFFF87171)

// ─── Gradients ──────────────────────────────────────────────────────────────────
val GradientPrimary = listOf(Primary500, Accent500)
val GradientSuccess = listOf(Success500, Color(0xFF06D6A0))
val GradientWarning = listOf(Warning500, Error500)
val GradientCard = listOf(Neutral800, Neutral850)
val GradientHero = listOf(
    Primary600.copy(alpha = 0.12f),
    Accent500.copy(alpha = 0.05f),
    Color.Transparent
)

// ─── Legacy Aliases ─────────────────────────────────────────────────────────────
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
