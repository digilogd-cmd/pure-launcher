package com.pure.launcher.icon

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.icon.fallback.PureDeterministicFallback
import com.pure.launcher.icon.glyphs.PureHybridGlyph
import com.pure.launcher.icon.glyphs.PureOutlineGlyph

/**
 * PURE Unified Icon Renderer (Icon Lab Engine)
 * Seamlessly switches between the 4 experimental variants:
 * 1. ORIGINAL (Control: native unmodified icon)
 * 2. MONOCHROME (Neutral container + native monochrome vector or silhouette)
 * 3. OUTLINE (Pure geometric 1.75dp stroke outline language)
 * 4. HYBRID (PURE container + iconic brand silhouette/glyph)
 */
@Composable
fun PureIconView(
    app: InstalledApp,
    mode: PureIconMode,
    modifier: Modifier = Modifier,
    size: Dp = PureIconOpticalRules.canvasSize
) {
    val glyphKey = app.glyphKey

    when (mode) {
        PureIconMode.ORIGINAL -> {
            // Variant A: Original Native Color Icon
            val icon = app.composeIcon
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.label,
                    modifier = modifier
                        .size(size)
                        .clip(RoundedCornerShape(PureIconOpticalRules.containerCornerRadius))
                )
            } else {
                PureDeterministicFallback(label = app.label, modifier = modifier)
            }
        }

        PureIconMode.MONOCHROME -> {
            // Variant B: Neutral Monochrome Container + Native/Silhouette Glyph
            val monoIcon = app.composeMonochromeIcon ?: app.composeIcon
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(PureIconOpticalRules.containerCornerRadius))
                    .background(PureTheme.colors.surfaceSubtle),
                contentAlignment = Alignment.Center
            ) {
                if (monoIcon != null) {
                    Image(
                        bitmap = monoIcon,
                        contentDescription = app.label,
                        colorFilter = ColorFilter.tint(PureTheme.colors.textPrimary),
                        modifier = Modifier.size(PureIconOpticalRules.glyphSize)
                    )
                } else {
                    PureDeterministicFallback(label = app.label)
                }
            }
        }

        PureIconMode.OUTLINE -> {
            // Variant C: PURE Minimalist Outline
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                if (glyphKey != null) {
                    PureOutlineGlyph(
                        glyphKey = glyphKey,
                        tint = PureTheme.colors.textPrimary,
                        size = PureIconOpticalRules.glyphSize
                    )
                } else {
                    // Fallback to geometric outline monogram
                    PureDeterministicFallback(label = app.label)
                }
            }
        }

        PureIconMode.HYBRID -> {
            // Variant D: PURE Hybrid (Container + Brand Silhouette or Native Themed Glyph)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(PureIconOpticalRules.containerCornerRadius))
                    .background(PureTheme.colors.surfaceSubtle),
                contentAlignment = Alignment.Center
            ) {
                if (glyphKey != null) {
                    PureHybridGlyph(
                        glyphKey = glyphKey,
                        tint = PureTheme.colors.textPrimary,
                        size = PureIconOpticalRules.glyphSize
                    )
                } else if (app.composeMonochromeIcon != null) {
                    Image(
                        bitmap = app.composeMonochromeIcon!!,
                        contentDescription = app.label,
                        colorFilter = ColorFilter.tint(PureTheme.colors.textPrimary),
                        modifier = Modifier.size(PureIconOpticalRules.glyphSize)
                    )
                } else {
                    PureDeterministicFallback(label = app.label)
                }
            }
        }
    }
}
