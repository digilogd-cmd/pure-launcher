package com.pure.launcher.icon

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PURE Icon System — Optical Rules Specification
 * Explicit mathematical and visual constraints for consistency.
 */
object PureIconOpticalRules {
    val canvasSize: Dp = 40.dp
    val glyphSize: Dp = 22.dp
    val containerCornerRadius: Dp = 12.dp
    val strokeWidth: Dp = 1.75.dp
    val innerPadding: Dp = 8.dp
    val fallbackLetterSize: Dp = 15.dp

    // Visual balance factor for circular vs square icons
    const val OPTICAL_SCALE_CIRCLE = 1.05f
    const val OPTICAL_SCALE_SQUARE = 0.95f
}
