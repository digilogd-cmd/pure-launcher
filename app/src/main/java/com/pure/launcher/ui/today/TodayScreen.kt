package com.pure.launcher.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pure.launcher.designsystem.PureTheme

/**
 * PURE Today Surface (Architecture Skeleton for future orders)
 */
@Composable
fun TodayScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "TODAY",
            style = PureTheme.typography.title,
            color = PureTheme.colors.textSecondary
        )
    }
}
