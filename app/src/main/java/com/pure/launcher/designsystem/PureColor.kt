package com.pure.launcher.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * PURE Design System Color Palette
 * Minimal, calm, restrained.
 */
@Immutable
data class PureColors(
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val divider: Color,
    val isDark: Boolean,
)

val PureLightColors = PureColors(
    background = Color(0xFFF9F9FB),      // near-white with subtle warm neutrality
    surface = Color(0xFFFFFFFF),         // pure white for elevated calm surfaces
    surfaceSubtle = Color(0xFFF1F1F4),   // very gentle fill
    textPrimary = Color(0xFF141416),     // near-black, never harsh pitch black
    textSecondary = Color(0xFF6E6E77),   // neutral balanced gray
    textTertiary = Color(0xFFA1A1AA),    // subtle hint text
    accent = Color(0xFF2C3E50),          // slate restrained accent
    divider = Color(0xFFE4E4E8),
    isDark = false,
)

val PureDarkColors = PureColors(
    background = Color(0xFF0C0D0F),      // near-black, deep OLED-friendly tone
    surface = Color(0xFF141519),         // elevated dark surface
    surfaceSubtle = Color(0xFF1E2026),   // calm dark container fill
    textPrimary = Color(0xFFEEEEF2),     // near-white, soft on the eyes
    textSecondary = Color(0xFF8E909B),   // neutral dark gray
    textTertiary = Color(0xFF555761),    // subtle quiet hint text
    accent = Color(0xFF90A4AE),          // cool neutral silver-slate accent
    divider = Color(0xFF22242C),
    isDark = true,
)
