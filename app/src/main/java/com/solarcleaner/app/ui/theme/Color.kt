package com.solarcleaner.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Design tokens for the Solar Cleaner industrial look. */
object SolarColors {
    // Surfaces (dark navy / charcoal)
    val Background = Color(0xFF0A1220)
    val Surface = Color(0xFF101B2E)
    val SurfaceElevated = Color(0xFF16243B)
    val Outline = Color(0xFF243552)

    // Text
    val TextPrimary = Color(0xFFF4F7FB)
    val TextSecondary = Color(0xFF9AA9C2)
    val TextMuted = Color(0xFF66768F)

    // Accents
    val Cyan = Color(0xFF22D3EE)
    val Green = Color(0xFF34D399)

    // Semantic status colours
    val Ok = Green
    val Warning = Color(0xFFFBBF24)
    val Danger = Color(0xFFF87171)
    val DangerStrong = Color(0xFFDC2626)
    val Unknown = Color(0xFF7C8BA5)

    // Light theme counterparts
    val LightBackground = Color(0xFFF1F5FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFE8EEF6)
    val LightOutline = Color(0xFFCBD5E3)
    val LightTextPrimary = Color(0xFF0E1A2D)
    val LightTextSecondary = Color(0xFF4A5B75)
    val LightCyan = Color(0xFF0891B2)
    val LightGreen = Color(0xFF059669)
}
