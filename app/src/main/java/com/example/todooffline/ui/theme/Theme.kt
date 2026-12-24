package com.example.todooffline.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = GreenMid,
    onPrimary = Color.White,
    secondary = GreenAccent,
    onSecondary = GreenInk,
    tertiary = GreenSoft,
    background = GreenBg,
    onBackground = InkText,
    surface = Color.White,
    onSurface = InkText,
    surfaceVariant = GreenBg,
    onSurfaceVariant = GrayText,
    outline = GreenAccent,
    error = SoftRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = GreenAccent,
    onPrimary = GreenInk,
    secondary = GreenAccent,
    onSecondary = GreenInk,
    tertiary = GreenAccent,
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = GreenAccent,
    error = SoftRed,
    onError = Color.White
)

@Composable
fun TodoOfflineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = {
            // Default LocalContentColor is black — force theme-aware color
            // so every Text/Icon without explicit color adapts to dark mode.
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground
            ) {
                content()
            }
        }
    )
}
