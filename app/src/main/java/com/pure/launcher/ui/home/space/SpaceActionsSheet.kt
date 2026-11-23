package com.pure.launcher.ui.home.space

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pure.launcher.designsystem.PureTheme

/**
 * PURE minimal SPACE action sheet (ORDER 09A Section 7/20; reworked for multi-widget SPACE).
 *
 * "Add widget" (only while under the per-page cap) and "Arrange widgets" (only once the page has
 * at least one) — text actions only, no cards, no tutorial illustration. Tapping the scrim
 * (anywhere outside the actions themselves) dismisses without acting.
 */
@Composable
fun SpaceActionsSheet(
    widgetCount: Int,
    canAddWidget: Boolean,
    onAddWidget: () -> Unit,
    onArrangeWidgets: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SPACE",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            if (canAddWidget) {
                Text(
                    text = "Add widget",
                    style = PureTheme.typography.title,
                    color = PureTheme.colors.textPrimary,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAddWidget
                        )
                        .padding(horizontal = PureTheme.spacing.lg, vertical = PureTheme.spacing.sm)
                )

                if (widgetCount > 0) {
                    Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                }
            }

            if (widgetCount > 0) {
                Text(
                    text = "Arrange widgets",
                    style = PureTheme.typography.title,
                    color = PureTheme.colors.textPrimary,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onArrangeWidgets
                        )
                        .padding(horizontal = PureTheme.spacing.lg, vertical = PureTheme.spacing.sm)
                )
            }
        }
    }
}
