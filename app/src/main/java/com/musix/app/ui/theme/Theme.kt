package com.musix.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalMusixColors = staticCompositionLocalOf { LightMusixColors }

object MusixTheme {
    val colors: MusixColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMusixColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = IconCobaltBlue,
    onPrimary = PureWhite,
    primaryContainer = LightActivePill,
    onPrimaryContainer = IconSapphireBlue,
    secondary = IconSapphireBlue,
    onSecondary = PureWhite,
    secondaryContainer = LightActivePill,
    onSecondaryContainer = IconSapphireBlue,
    tertiary = IconCeruleanBlue,
    onTertiary = PureWhite,
    tertiaryContainer = LightNestedSurface,
    onTertiaryContainer = LightPrimaryText,
    background = LightCanvas,
    onBackground = LightPrimaryText,
    surface = PureWhite,
    onSurface = LightPrimaryText,
    surfaceVariant = PureWhite,
    onSurfaceVariant = LightSecondaryText,
    outline = LightIceBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = IconGlowBlue,
    onPrimary = DarkCanvas,
    primaryContainer = DarkActivePill,
    onPrimaryContainer = DarkActivePillText,
    secondary = DarkActivePillText,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkActivePill,
    onSecondaryContainer = DarkActivePillText,
    tertiary = IconCeruleanBlue,
    onTertiary = DarkCanvas,
    tertiaryContainer = DarkNestedSurface,
    onTertiaryContainer = DarkPrimaryText,
    background = DarkCanvas,
    onBackground = DarkPrimaryText,
    surface = DarkCard,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder
)

@Composable
fun MusixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val musixColors = if (darkTheme) DarkMusixColors else LightMusixColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalMusixColors provides musixColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
