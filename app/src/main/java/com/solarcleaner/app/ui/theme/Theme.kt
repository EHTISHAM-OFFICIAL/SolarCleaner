package com.solarcleaner.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.solarcleaner.app.domain.ThemeMode

private val DarkScheme = darkColorScheme(
    primary = SolarColors.Cyan,
    onPrimary = SolarColors.Background,
    secondary = SolarColors.Green,
    onSecondary = SolarColors.Background,
    background = SolarColors.Background,
    onBackground = SolarColors.TextPrimary,
    surface = SolarColors.Surface,
    onSurface = SolarColors.TextPrimary,
    surfaceVariant = SolarColors.SurfaceElevated,
    onSurfaceVariant = SolarColors.TextSecondary,
    outline = SolarColors.Outline,
    error = SolarColors.Danger,
    onError = SolarColors.Background,
)

private val LightScheme = lightColorScheme(
    primary = SolarColors.LightCyan,
    onPrimary = SolarColors.LightSurface,
    secondary = SolarColors.LightGreen,
    onSecondary = SolarColors.LightSurface,
    background = SolarColors.LightBackground,
    onBackground = SolarColors.LightTextPrimary,
    surface = SolarColors.LightSurface,
    onSurface = SolarColors.LightTextPrimary,
    surfaceVariant = SolarColors.LightSurfaceElevated,
    onSurfaceVariant = SolarColors.LightTextSecondary,
    outline = SolarColors.LightOutline,
    error = SolarColors.DangerStrong,
    onError = SolarColors.LightSurface,
)

@Composable
fun SolarCleanerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = SolarTypography,
        content = content,
    )
}
