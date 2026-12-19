package com.solarcleaner.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing scale and shapes used everywhere, so layouts stay consistent. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screenPadding = 16.dp
    val minTouchTarget = 52.dp
}

object SolarShapes {
    /** The machine hero is the one big, soft shape; everything else is quieter. */
    val Hero = RoundedCornerShape(24.dp)
    val Card = RoundedCornerShape(16.dp)
    val Button = RoundedCornerShape(14.dp)
    val Chip = RoundedCornerShape(50)
}
