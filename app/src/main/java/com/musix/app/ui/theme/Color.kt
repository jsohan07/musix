package com.musix.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core App Icon Palette (from ic_launcher_background.xml & ic_musix_logo.png)
val IconCeruleanBlue = Color(0xFF2094E2)    // Icon Top Gradient
val IconCobaltBlue = Color(0xFF1572CD)      // Icon Center Gradient
val IconSapphireBlue = Color(0xFF0255BE)    // Icon Bottom Gradient
val IconGlowBlue = Color(0xFF69AFE1)        // Icon Center Glow Highlight

// Light Mode Derived Palette
val LightCanvas = Color(0xFFF5F9FE)         // Cool porcelain off-white background
val PureWhite = Color(0xFFFFFFFF)           // Card & search bar surface
val LightNestedSurface = Color(0xFFEFF5FC)  // Soft mist fill for inactive pills & recessed boxes
val LightIceBorder = Color(0xFFDCE7F5)      // Subtle cool border & divider
val LightActivePill = Color(0xFFE0F1FD)     // Soft cerulean tint for active pills
val LightPrimaryText = Color(0xFF0B172A)    // Deep sapphire-navy primary text
val LightSecondaryText = Color(0xFF546881)  // Muted cool slate-blue secondary text

// Dark Mode Derived Palette
val DarkCanvas = Color(0xFF08111E)          // Deep midnight sapphire background
val DarkCard = Color(0xFF101D2F)            // Elevated sapphire-slate card surface
val DarkNestedSurface = Color(0xFF182942)   // Recessed container & inactive pill
val DarkBorder = Color(0xFF223654)          // Subtle navy border & track
val DarkActivePill = Color(0xFF0F3562)      // Rich sapphire active pill background
val DarkActivePillText = Color(0xFF95C9F0)  // Luminous sky text/icons on active pill
val DarkPrimaryText = Color(0xFFEFF6FC)     // Crisp ice-white primary text
val DarkSecondaryText = Color(0xFF8FA7C4)   // Muted steel-blue secondary text

/**
 * Semantic theme tokens for Musix derived directly from the app icon's blue palette.
 */
@Immutable
data class MusixColors(
    val background: Color,
    val card: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val nestedSurface: Color,
    val miniPlayerFill: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val accent: Color,
    val onAccent: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val progressTrack: Color,
    val progressFilled: Color,
    val progressFilledDragging: Color,
    val activeModePill: Color,
    val isDark: Boolean
)

// Dark Mode Palette
val DarkMusixColors = MusixColors(
    background = DarkCanvas,
    card = DarkCard,
    surface = DarkCard,
    surfaceVariant = DarkCard,
    nestedSurface = DarkNestedSurface,
    miniPlayerFill = DarkCard,
    border = DarkBorder,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    mutedText = DarkSecondaryText,
    accent = IconGlowBlue,
    onAccent = DarkCanvas,
    primaryContainer = DarkCard,
    onPrimaryContainer = DarkPrimaryText,
    secondary = DarkActivePillText,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkActivePill,
    onSecondaryContainer = DarkActivePillText,
    tertiary = DarkSecondaryText,
    tertiaryContainer = DarkNestedSurface,
    onTertiaryContainer = DarkPrimaryText,
    accentGradientStart = IconGlowBlue,
    accentGradientEnd = IconCeruleanBlue,
    progressTrack = DarkBorder,
    progressFilled = IconGlowBlue,
    progressFilledDragging = DarkActivePillText,
    activeModePill = DarkActivePill,
    isDark = true
)

// Light Mode Palette
val LightMusixColors = MusixColors(
    background = LightCanvas,
    card = PureWhite,
    surface = PureWhite,
    surfaceVariant = PureWhite,
    nestedSurface = LightNestedSurface,
    miniPlayerFill = PureWhite,
    border = LightIceBorder,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    mutedText = LightSecondaryText,
    accent = IconCobaltBlue,
    onAccent = PureWhite,
    primaryContainer = PureWhite,
    onPrimaryContainer = LightPrimaryText,
    secondary = IconSapphireBlue,
    onSecondary = PureWhite,
    secondaryContainer = LightActivePill,
    onSecondaryContainer = IconSapphireBlue,
    tertiary = LightSecondaryText,
    tertiaryContainer = LightNestedSurface,
    onTertiaryContainer = LightPrimaryText,
    accentGradientStart = IconCeruleanBlue,
    accentGradientEnd = IconSapphireBlue,
    progressTrack = LightIceBorder,
    progressFilled = IconCobaltBlue,
    progressFilledDragging = IconSapphireBlue,
    activeModePill = LightActivePill,
    isDark = false
)
