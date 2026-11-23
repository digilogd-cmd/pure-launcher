package com.pure.launcher.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class PureThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromString(value: String?): PureThemeMode {
            return when (value) {
                "LIGHT" -> LIGHT
                "DARK" -> DARK
                else -> SYSTEM
            }
        }
    }
}

private val LocalPureColors = staticCompositionLocalOf<PureColors> {
    error("No PureColors provided")
}

private val LocalPureTypography = staticCompositionLocalOf { PureTypography() }
private val LocalPureSpacing = staticCompositionLocalOf { PureSpacing() }
private val LocalPureRadius = staticCompositionLocalOf { PureRadius() }
private val LocalPureIconSize = staticCompositionLocalOf { PureIconSize() }
private val LocalPureOpacity = staticCompositionLocalOf { PureOpacity() }
private val LocalPureMotion = staticCompositionLocalOf { PureMotion() }
private val LocalPureThemeMode = staticCompositionLocalOf { PureThemeMode.SYSTEM }
private val LocalPureHomeSize = staticCompositionLocalOf { PureHomeSize.MEDIUM }
private val LocalPureHomeSizeTokens = staticCompositionLocalOf { PureHomeSizes.Medium }

object PureTheme {
    val colors: PureColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPureColors.current

    val typography: PureTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPureTypography.current

    val spacing: PureSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalPureSpacing.current

    val radius: PureRadius
        @Composable
        @ReadOnlyComposable
        get() = LocalPureRadius.current

    val iconSize: PureIconSize
        @Composable
        @ReadOnlyComposable
        get() = LocalPureIconSize.current

    val opacity: PureOpacity
        @Composable
        @ReadOnlyComposable
        get() = LocalPureOpacity.current

    val motion: PureMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalPureMotion.current

    val themeMode: PureThemeMode
        @Composable
        @ReadOnlyComposable
        get() = LocalPureThemeMode.current

    val homeSize: PureHomeSize
        @Composable
        @ReadOnlyComposable
        get() = LocalPureHomeSize.current

    val homeSizeTokens: HomeSizeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalPureHomeSizeTokens.current
}

@Composable
fun PureTheme(
    themeMode: PureThemeMode = PureThemeMode.SYSTEM,
    homeSize: PureHomeSize = PureHomeSize.MEDIUM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        PureThemeMode.SYSTEM -> systemDark
        PureThemeMode.LIGHT -> false
        PureThemeMode.DARK -> true
    }

    val colors = if (isDark) PureDarkColors else PureLightColors
    val tokens = PureHomeSizes.tokensFor(homeSize)

    CompositionLocalProvider(
        LocalPureColors provides colors,
        LocalPureTypography provides PureTypography(),
        LocalPureSpacing provides PureSpacing(),
        LocalPureRadius provides PureRadius(),
        LocalPureIconSize provides PureIconSize(),
        LocalPureOpacity provides PureOpacity(),
        LocalPureMotion provides PureMotion(),
        LocalPureThemeMode provides themeMode,
        LocalPureHomeSize provides homeSize,
        LocalPureHomeSizeTokens provides tokens,
        content = content
    )
}
