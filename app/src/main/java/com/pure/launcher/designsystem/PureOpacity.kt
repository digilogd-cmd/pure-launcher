package com.pure.launcher.designsystem

import androidx.compose.runtime.Immutable

/**
 * PURE Design System Opacity Tokens
 * Standard alpha levels: primary, secondary, tertiary, disabled
 */
@Immutable
data class PureOpacity(
    val primary: Float = 1.0f,
    val secondary: Float = 0.70f,
    val tertiary: Float = 0.40f,
    val disabled: Float = 0.20f,
)
