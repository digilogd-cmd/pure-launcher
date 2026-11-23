package com.pure.launcher.ui.apps.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.icon.PureIconMode
import com.pure.launcher.icon.PureIconView

@Composable
fun AppListItem(
    app: InstalledApp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconMode: PureIconMode = PureIconMode.ORIGINAL
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = PureTheme.motion.quietSpringFloat,
        label = "item_press_scale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (isPressed) PureTheme.opacity.secondary else PureTheme.opacity.primary,
        animationSpec = PureTheme.motion.fastTweenFloat,
        label = "item_press_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = PureTheme.spacing.xs, horizontal = PureTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // PURE Unified Icon View based on currently selected experiment mode
        PureIconView(
            app = app,
            mode = iconMode
        )

        Spacer(modifier = Modifier.width(PureTheme.spacing.md))

        // App Label
        Text(
            text = app.label,
            style = PureTheme.typography.body,
            color = PureTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
