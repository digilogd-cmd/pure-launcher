package com.pure.launcher.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PURE Design System Radius Tokens
 * Hierarchy: small, medium, large, pill
 */
@Immutable
data class PureRadius(
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val pill: Dp = 999.dp,
    val smallShape: Shape = RoundedCornerShape(8.dp),
    val mediumShape: Shape = RoundedCornerShape(16.dp),
    val largeShape: Shape = RoundedCornerShape(24.dp),
    val pillShape: Shape = RoundedCornerShape(999.dp),
)
