package com.musix.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Default Material3 scaffolding colors
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Accent Utilities
val MusixAccentGreen = Color(0xFF10B981)
val MusixAccentPink = Color(0xFFE53935)

/**
 * Semantic theme tokens for Musix supporting both Light and Dark themes.
 */
@Immutable
data class MusixColors(
    val background: Color,
    val card: Color,
    val surface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val border: Color,
    val accent: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val progressFilled: Color,
    val progressTrack: Color,
    val isDark: Boolean
)

// Light Mode Palette (User Specified)
val LightMusixColors = MusixColors(
    background = Color(0xFFF7F7F7),       // Soft Pearl White
    card = Color(0xFFFFFFFF),             // Pure White surface
    surface = Color(0xFFEFEFF2),          // Recessed surface for search bar & unselected chips
    primaryText = Color(0xFF191919),      // Deep Charcoal Black
    secondaryText = Color(0xFF6A6A6A),    // Mid-Tone Slate Gray
    mutedText = Color(0xFF8E8E93),        // Muted Caption Gray
    border = Color(0xFFEAEAEA),           // Light Gray divider
    accent = Color(0xFFF18701),           // Warm Amber Orange
    accentGradientStart = Color(0xFFF18701),
    accentGradientEnd = Color(0xFFE57C00),
    progressFilled = Color(0xFFF18701),
    progressTrack = Color(0xFFEAEAEA),
    isDark = false
)

// Dark Mode Palette (User Specified)
val DarkMusixColors = MusixColors(
    background = Color(0xFF121212),       // App Background
    card = Color(0xFF232329),             // Player Card / Nav Bars
    surface = Color(0xFF1B1B20),          // Inputs & chips
    primaryText = Color(0xFFFFFFFF),      // Song Titles & Headings
    secondaryText = Color(0xFF9A9A9A),    // Artist / Author Name
    mutedText = Color(0xFF6E6E73),        // Subdued Gray
    border = Color(0xFF3E3E42),           // Progress Bar (Track) / Divider
    accent = Color(0xFFFFA000),           // Play / Pause Button & Filled Track
    accentGradientStart = Color(0xFFFFA000),
    accentGradientEnd = Color(0xFFFF8F00),
    progressFilled = Color(0xFFFFA000),
    progressTrack = Color(0xFF3E3E42),
    isDark = true
)
