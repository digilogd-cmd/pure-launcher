package com.pure.launcher.ui.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pure.launcher.data.model.CalendarEvent
import com.pure.launcher.designsystem.PureTheme

/**
 * PURE Next Event Display
 * Non-card visual representation: pure typography, subtle hierarchy, spacing.
 * No borders, containers, elevation, or shadows.
 */
@Composable
fun NextEventSection(
    event: CalendarEvent,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "NEXT",
            style = PureTheme.typography.micro,
            color = PureTheme.colors.textTertiary
        )

        Spacer(modifier = Modifier.height(PureTheme.spacing.xxs))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = event.time,
                style = PureTheme.typography.body,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.width(PureTheme.spacing.md))

            Text(
                text = event.title,
                style = PureTheme.typography.body,
                color = PureTheme.colors.textPrimary
            )
        }
    }
}
