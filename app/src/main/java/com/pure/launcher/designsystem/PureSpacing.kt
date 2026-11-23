package com.pure.launcher.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PURE Design System Spacing Tokens
 * Strict adherence to the 8-point based scale:
 * 4, 8, 12, 16, 24, 32, 48, 64 dp
 */
@Immutable
data class PureSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
    val huge: Dp = 64.dp,
)
