package com.pure.launcher.ui.home.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.FavoriteAppType
import com.pure.launcher.designsystem.PureTheme

@Composable
fun FavoriteAppsRow(
    apps: List<FavoriteApp>,
    onAppClick: (FavoriteApp) -> Unit,
    onAppLongClick: ((FavoriteApp, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        apps.forEachIndexed { index, app ->
            FavoriteAppItem(
                app = app,
                onClick = { onAppClick(app) },
                onLongClick = onAppLongClick?.let { callback -> { callback(app, index) } }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoriteAppItem(
    app: FavoriteApp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = PureTheme.homeSizeTokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = PureTheme.motion.quietSpringFloat,
        label = "press_scale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (isPressed) PureTheme.opacity.secondary else PureTheme.opacity.primary,
        animationSpec = PureTheme.motion.fastTweenFloat,
        label = "press_alpha"
    )

    Column(
        modifier = modifier
            // Ensures minimum 56dp hit target even when visual icon is small (accessibility compliant)
            .defaultMinSize(
                minWidth = tokens.favoriteMinTouchTarget,
                minHeight = tokens.favoriteMinTouchTarget
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            // Accessibility: TalkBack announces semantic app action / custom label
            .semantics(mergeDescendants = true) {
                contentDescription = app.name
                role = Role.Button
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick?.let { action ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MinimalGeometryIcon(
            type = app.type,
            tint = PureTheme.colors.textPrimary,
            strokeWidthDp = tokens.favoriteStrokeWidth,
            modifier = Modifier.size(tokens.favoriteIconSize)
        )

        Spacer(modifier = Modifier.height(tokens.favoriteIconLabelSpacing))

        Text(
            text = app.name,
            style = PureTheme.typography.caption.copy(
                fontSize = tokens.favoriteLabelFontSize,
                lineHeight = tokens.favoriteLabelLineHeight
            ),
            color = PureTheme.colors.textSecondary
        )
    }
}

/**
 * PURE Minimal Geometric Icon Renderer
 * Strict adherence to:
 * - monochrome
 * - uniform stroke width
 * - balanced optical bounding boxes
 * - simple geometric forms: Phone (○), Messages (□), Camera (◎), Browser (◉)
 */
@Composable
fun MinimalGeometryIcon(
    type: FavoriteAppType,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Dp = 2.dp
) {
    Canvas(modifier = modifier) {
        val strokeWidth = strokeWidthDp.toPx()
        val side = size.minDimension
        val centerOffset = Offset(size.width / 2f, size.height / 2f)

        when (type) {
            FavoriteAppType.PHONE -> {
                // Circle ○
                val radius = (side / 2f) - strokeWidth
                drawCircle(
                    color = tint,
                    radius = radius,
                    center = centerOffset,
                    style = Stroke(width = strokeWidth)
                )
            }
            FavoriteAppType.MESSAGES -> {
                // Rounded Square □
                val rectSize = side - strokeWidth * 2
                val topLeft = Offset(centerOffset.x - rectSize / 2f, centerOffset.y - rectSize / 2f)
                val corner = rectSize * 0.2f
                drawRoundRect(
                    color = tint,
                    topLeft = topLeft,
                    size = Size(rectSize, rectSize),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokeWidth)
                )
            }
            FavoriteAppType.CAMERA -> {
                // Concentric Aperture / Target ◎
                val outerRadius = (side / 2f) - strokeWidth
                drawCircle(
                    color = tint,
                    radius = outerRadius,
                    center = centerOffset,
                    style = Stroke(width = strokeWidth)
                )
                drawCircle(
                    color = tint,
                    radius = outerRadius * 0.45f,
                    center = centerOffset,
                    style = Stroke(width = strokeWidth)
                )
            }
            FavoriteAppType.BROWSER -> {
                // Filled Core / Globe Ring ◉
                val outerRadius = (side / 2f) - strokeWidth
                drawCircle(
                    color = tint,
                    radius = outerRadius,
                    center = centerOffset,
                    style = Stroke(width = strokeWidth)
                )
                drawCircle(
                    color = tint,
                    radius = outerRadius * 0.38f,
                    center = centerOffset
                )
            }
        }
    }
}
