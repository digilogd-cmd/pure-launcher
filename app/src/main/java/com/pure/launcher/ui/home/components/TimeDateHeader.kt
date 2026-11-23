package com.pure.launcher.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.pure.launcher.designsystem.PureTheme

@Composable
fun TimeDateHeader(
    timeText: String,
    dateText: String,
    modifier: Modifier = Modifier,
    onTimeClick: (() -> Unit)? = null,
    onDateClick: (() -> Unit)? = null
) {
    val tokens = PureTheme.homeSizeTokens
    val timeInteractionSource = remember { MutableInteractionSource() }
    val dateInteractionSource = remember { MutableInteractionSource() }

    Column(modifier = modifier) {
        // High impact, minimal, clean time display scaled by HomeSize.
        // Tapping opens the default clock app (alarms/timer/stopwatch/world clock) -- the
        // standard launcher pattern -- with zero visual weight added when idle.
        Text(
            text = timeText,
            style = PureTheme.typography.display.copy(
                fontSize = tokens.timeFontSize,
                lineHeight = tokens.timeLineHeight
            ),
            color = PureTheme.colors.textPrimary,
            modifier = if (onTimeClick != null) {
                Modifier.clickable(
                    interactionSource = timeInteractionSource,
                    indication = null,
                    onClick = onTimeClick
                )
            } else {
                Modifier
            }
        )

        Spacer(modifier = Modifier.height(tokens.timeDateSpacing))

        // Calm, readable date scaled by HomeSize. Tapping opens the default calendar app.
        Text(
            text = dateText,
            style = PureTheme.typography.title.copy(
                fontSize = tokens.dateFontSize,
                lineHeight = tokens.dateLineHeight
            ),
            color = PureTheme.colors.textSecondary,
            modifier = if (onDateClick != null) {
                Modifier.clickable(
                    interactionSource = dateInteractionSource,
                    indication = null,
                    onClick = onDateClick
                )
            } else {
                Modifier
            }
        )
    }
}
