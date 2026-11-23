package com.pure.launcher.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ORDER 09C.2 Part A — Ambient Info size preset, independent of [PureHomeSize].
 *
 * Persisted via PURE Settings. Deliberately three presets, not freeform scaling (Section 2) —
 * mirrors the same "intentional design tokens per size" pattern as [PureHomeSizes] rather than a
 * single multiplied scale factor, so each size stays a deliberate, reviewed typographic choice.
 */
enum class AmbientSize {
    SMALL,
    MEDIUM,
    LARGE;

    companion object {
        val DEFAULT = MEDIUM

        fun fromString(value: String?): AmbientSize {
            return when (value?.uppercase()) {
                "SMALL" -> SMALL
                "LARGE" -> LARGE
                else -> DEFAULT
            }
        }
    }
}

/**
 * Typography scale + vertical density tokens for one [AmbientSize] (ORDER 09C.2 Section 2/3).
 *
 * Section 3's visual rule is enforced by construction here, not by convention: even
 * [AmbientSize.LARGE]'s [weatherFontSize] (18sp) stays well below [PureTypography.title] (24sp),
 * which itself stays well below the clock's [PureTypography.display] (68sp) — Ambient can never
 * visually compete with clock or date at any size. [PureTypography.MEDIUM] values match PURE's
 * existing base [PureTypography] micro/body/caption sizes exactly, so upgrading users who never
 * touch this new setting see zero visual change (same migration-safety pattern as
 * [com.pure.launcher.data.model.SpaceWidgetSize]'s FULL default).
 */
@Immutable
data class AmbientSizeTokens(
    val size: AmbientSize,
    val locationFontSize: TextUnit,
    val locationLineHeight: TextUnit,
    val weatherFontSize: TextUnit,
    val weatherLineHeight: TextUnit,
    val airQualityFontSize: TextUnit,
    val airQualityLineHeight: TextUnit,
    val lineSpacing: Dp
)

object PureAmbientSizes {

    val Small = AmbientSizeTokens(
        size = AmbientSize.SMALL,
        locationFontSize = 9.sp,
        locationLineHeight = 12.sp,
        weatherFontSize = 13.sp,
        weatherLineHeight = 18.sp,
        airQualityFontSize = 11.sp,
        airQualityLineHeight = 14.sp,
        lineSpacing = 3.dp
    )

    val Medium = AmbientSizeTokens(
        size = AmbientSize.MEDIUM,
        locationFontSize = 10.sp,
        locationLineHeight = 14.sp,
        weatherFontSize = 15.sp,
        weatherLineHeight = 22.sp,
        airQualityFontSize = 12.sp,
        airQualityLineHeight = 16.sp,
        lineSpacing = 4.dp
    )

    val Large = AmbientSizeTokens(
        size = AmbientSize.LARGE,
        locationFontSize = 12.sp,
        locationLineHeight = 16.sp,
        weatherFontSize = 18.sp,
        weatherLineHeight = 24.sp,
        airQualityFontSize = 14.sp,
        airQualityLineHeight = 18.sp,
        lineSpacing = 6.dp
    )

    fun tokensFor(size: AmbientSize): AmbientSizeTokens {
        return when (size) {
            AmbientSize.SMALL -> Small
            AmbientSize.MEDIUM -> Medium
            AmbientSize.LARGE -> Large
        }
    }
}
