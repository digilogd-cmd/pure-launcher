package com.pure.launcher.ui.home.space

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pure.launcher.designsystem.PureTheme

/**
 * PURE minimal confirmation for deleting a SPACE that currently holds a widget (ORDER 09A
 * Section 21). Deleting a widget-less SPACE needs no confirmation — this dialog only ever
 * appears when removal would also destroy the user's widget configuration.
 */
@Composable
fun SpaceRemovalConfirmDialog(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onCancel() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Remove page?",
                style = PureTheme.typography.title,
                color = PureTheme.colors.textPrimary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.sm))

            Text(
                text = "This page contains a widget.",
                style = PureTheme.typography.body,
                color = PureTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.xl))

            Row {
                Text(
                    text = "Cancel",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textSecondary,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCancel
                        )
                        .padding(horizontal = PureTheme.spacing.lg, vertical = PureTheme.spacing.sm)
                )

                Spacer(modifier = Modifier.width(PureTheme.spacing.lg))

                Text(
                    text = "Remove",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textPrimary,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onConfirm
                        )
                        .padding(horizontal = PureTheme.spacing.lg, vertical = PureTheme.spacing.sm)
                )
            }
        }
    }
}
