/**
 * Theme composable establishing color schemes, typography, and shapes for Folio.
 * Defaults to Dark theme while seamlessly supporting Light and System modes.
 */
package com.folio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ExtendedColors(
    val cardBackground: Color,
    val cardSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val separator: Color,
    val accent: Color,
    val pillBackground: Color,
    val success: Color = IosSystemGreen,
    val warning: Color = IosSystemOrange,
    val danger: Color = IosSystemRed
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        cardBackground = IosDarkCard,
        cardSecondary = IosDarkCardSecondary,
        textPrimary = IosDarkTextPrimary,
        textSecondary = IosDarkTextSecondary,
        textTertiary = IosDarkTextTertiary,
        separator = IosDarkSeparator,
        accent = IosDarkAccent,
        pillBackground = IosPillBackground
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = IosDarkAccent,
    onPrimary = Color.White,
    background = IosDarkBackground,
    onBackground = IosDarkTextPrimary,
    surface = IosDarkCard,
    onSurface = IosDarkTextPrimary,
    surfaceVariant = IosDarkCardSecondary,
    onSurfaceVariant = IosDarkTextSecondary,
    outline = IosDarkSeparator
)

private val LightColorScheme = lightColorScheme(
    primary = IosLightAccent,
    onPrimary = Color.White,
    background = IosLightBackground,
    onBackground = IosLightTextPrimary,
    surface = IosLightCard,
    onSurface = IosLightTextPrimary,
    surfaceVariant = IosLightCardSecondary,
    onSurfaceVariant = IosLightTextSecondary,
    outline = IosLightSeparator
)

@Composable
fun FolioTheme(
    isDarkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDarkTheme) {
        ExtendedColors(
            cardBackground = IosDarkCard,
            cardSecondary = IosDarkCardSecondary,
            textPrimary = IosDarkTextPrimary,
            textSecondary = IosDarkTextSecondary,
            textTertiary = IosDarkTextTertiary,
            separator = IosDarkSeparator,
            accent = IosDarkAccent,
            pillBackground = IosPillBackground
        )
    } else {
        ExtendedColors(
            cardBackground = IosLightCard,
            cardSecondary = IosLightCardSecondary,
            textPrimary = IosLightTextPrimary,
            textSecondary = IosLightTextSecondary,
            textTertiary = IosLightTextTertiary,
            separator = IosLightSeparator,
            accent = IosLightAccent,
            pillBackground = IosPillBackgroundLight
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
