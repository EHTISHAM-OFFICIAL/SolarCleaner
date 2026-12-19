package com.solarcleaner.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Design tokens for the Solar Cleaner industrial look (shared with the web control panel). */
object SolarColors {
    // Surfaces (dark navy)
    val Background = Color(0xFF0A1322)
    val Surface = Color(0xFF10203A)
    val SurfaceElevated = Color(0xFF172B4D)
    val Outline = Color(0xFF25395E)

    // Text
    val TextPrimary = Color(0xFFEDF3FB)
    val TextSecondary = Color(0xFF8CA1C2)
    val TextMuted = Color(0xFF5F7497)

    // Accents
    val Cyan = Color(0xFF3DD6F5)
    val Green = Color(0xFF3DDC97)

    // Semantic status colours
    val Ok = Green
    val Warning = Color(0xFFF5B84A)
    val Danger = Color(0xFFFF6370)
    val DangerStrong = Color(0xFFE5303A)
    val Unknown = Color(0xFF7C8BA5)

    // Light theme counterparts
    val LightBackground = Color(0xFFEAF0F7)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFE2EAF4)
    val LightOutline = Color(0xFFC4D2E4)
    val LightTextPrimary = Color(0xFF0C1A30)
    val LightTextSecondary = Color(0xFF4F627E)
    val LightCyan = Color(0xFF0A86A3)
    val LightGreen = Color(0xFF0B8F5B)
}
