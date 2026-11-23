package com.pure.launcher.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PURE Design System Icon Sizing Tokens
 * Hierarchy: small, standard, large, favorite
 */
@Immutable
data class PureIconSize(
    val small: Dp = 16.dp,
    val standard: Dp = 24.dp,
    val large: Dp = 32.dp,
    val favorite: Dp = 48.dp,
)
