package com.pure.launcher.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset

/**
 * PURE Design System Motion Tokens
 * Principles: physical, quiet, subtle, spatial
 * No bouncy/flashy transitions.
 */
@Immutable
data class PureMotion(
    val fastDurationMs: Int = 150,
    val normalDurationMs: Int = 280,
    val slowDurationMs: Int = 450,

    val fastTweenFloat: FiniteAnimationSpec<Float> = tween(150, easing = FastOutSlowInEasing),
    val normalTweenFloat: FiniteAnimationSpec<Float> = tween(280, easing = FastOutSlowInEasing),
    val fastTweenColor: FiniteAnimationSpec<Color> = tween(150, easing = FastOutSlowInEasing),

    val quietSpringFloat: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    ),

    val quietSpringOffset: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)
