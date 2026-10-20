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
import androidx.compose.ui.graphics.toArgb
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
    primary = LightMusixColors.accent,
    secondary = LightMusixColors.secondaryText,
    tertiary = MusixAccentGreen,
    background = LightMusixColors.background,
    surface = LightMusixColors.card,
    onPrimary = LightMusixColors.primaryText,
    onSecondary = LightMusixColors.primaryText,
    onBackground = LightMusixColors.primaryText,
    onSurface = LightMusixColors.primaryText
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkMusixColors.accent,
    secondary = DarkMusixColors.secondaryText,
    tertiary = MusixAccentGreen,
    background = DarkMusixColors.background,
    surface = DarkMusixColors.card,
    onPrimary = DarkMusixColors.primaryText,
    onSecondary = DarkMusixColors.primaryText,
    onBackground = DarkMusixColors.primaryText,
    onSurface = DarkMusixColors.primaryText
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
            val window = (view.context as Activity).window
            window.statusBarColor = musixColors.background.toArgb()
            window.navigationBarColor = musixColors.background.toArgb()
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
