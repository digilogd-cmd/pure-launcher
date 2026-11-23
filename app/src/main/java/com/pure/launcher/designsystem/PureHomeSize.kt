package com.pure.launcher.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PURE Home Size Scale Settings
 * Controlled via PURE Settings, persisted across restarts.
 */
enum class PureHomeSize {
    SMALL,
    MEDIUM,
    LARGE;

    companion object {
        val DEFAULT = MEDIUM

        fun fromString(value: String?): PureHomeSize {
            return when (value?.uppercase()) {
                "SMALL" -> SMALL
                "LARGE" -> LARGE
                else -> DEFAULT
            }
        }
    }
}

/**
 * Intentional design tokens for each Home size.
 * Rather than blindly scaling raw values, each size defines cohesive typography,
 * optical icon stroke, and proportional spacing while preserving generous whitespace
 * and touch target accessibility (>= 48dp).
 */
@Immutable
data class HomeSizeTokens(
    val size: PureHomeSize,
    val timeFontSize: TextUnit,
    val timeLineHeight: TextUnit,
    val dateFontSize: TextUnit,
    val dateLineHeight: TextUnit,
    val timeDateSpacing: Dp,
    val favoriteIconSize: Dp,
    val favoriteStrokeWidth: Dp,
    val favoriteLabelFontSize: TextUnit,
    val favoriteLabelLineHeight: TextUnit,
    val favoriteIconLabelSpacing: Dp,
    val favoriteMinTouchTarget: Dp = 56.dp
)

object PureHomeSizes {

    val Large = HomeSizeTokens(
        size = PureHomeSize.LARGE,
        timeFontSize = 68.sp,
        timeLineHeight = 72.sp,
        dateFontSize = 22.sp,
        dateLineHeight = 28.sp,
        timeDateSpacing = 4.dp,
        favoriteIconSize = 48.dp,
        favoriteStrokeWidth = 2.0.dp,
        favoriteLabelFontSize = 12.sp,
        favoriteLabelLineHeight = 16.sp,
        favoriteIconLabelSpacing = 8.dp,
        favoriteMinTouchTarget = 56.dp
    )

    val Medium = HomeSizeTokens(
        size = PureHomeSize.MEDIUM,
        timeFontSize = 48.sp,
        timeLineHeight = 52.sp,
        dateFontSize = 16.sp,
        dateLineHeight = 22.sp,
        timeDateSpacing = 3.dp,
        favoriteIconSize = 36.dp,
        favoriteStrokeWidth = 1.75.dp,
        favoriteLabelFontSize = 11.sp,
        favoriteLabelLineHeight = 15.sp,
        favoriteIconLabelSpacing = 6.dp,
        favoriteMinTouchTarget = 56.dp
    )

    val Small = HomeSizeTokens(
        size = PureHomeSize.SMALL,
        timeFontSize = 36.sp,
        timeLineHeight = 40.sp,
        dateFontSize = 13.sp,
        dateLineHeight = 18.sp,
        timeDateSpacing = 2.dp,
        favoriteIconSize = 26.dp,
        favoriteStrokeWidth = 1.5.dp,
        favoriteLabelFontSize = 10.sp,
        favoriteLabelLineHeight = 14.sp,
        favoriteIconLabelSpacing = 4.dp,
        favoriteMinTouchTarget = 56.dp
    )

    fun tokensFor(size: PureHomeSize): HomeSizeTokens {
        return when (size) {
            PureHomeSize.SMALL -> Small
            PureHomeSize.MEDIUM -> Medium
            PureHomeSize.LARGE -> Large
        }
    }
}
