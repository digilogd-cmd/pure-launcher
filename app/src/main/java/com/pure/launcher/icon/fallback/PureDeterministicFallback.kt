package com.pure.launcher.icon.fallback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.icon.PureIconOpticalRules

/**
 * PURE Deterministic Fallback System (Phase G)
 * Generates an instantly recognizable, geometrically balanced monogram for unknown applications.
 * Clean, restrained sans typography centered in a calibrated monochrome container.
 */
@Composable
fun PureDeterministicFallback(
    label: String,
    modifier: Modifier = Modifier
) {
    val char = label.trim().firstOrNull()?.uppercaseChar() ?: '?'

    Box(
        modifier = modifier
            .size(PureIconOpticalRules.canvasSize)
            .clip(RoundedCornerShape(PureIconOpticalRules.containerCornerRadius))
            .background(PureTheme.colors.surfaceSubtle),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = char.toString(),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            color = PureTheme.colors.textSecondary
        )
    }
}
