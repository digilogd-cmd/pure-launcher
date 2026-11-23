package com.pure.launcher.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pure.launcher.BuildConfig
import com.pure.launcher.data.model.AmbientLocationMode
import com.pure.launcher.data.model.HomePage
import com.pure.launcher.data.model.PersonalLineAlignment
import com.pure.launcher.data.model.PersonalLineConfig
import com.pure.launcher.data.model.PersonalLinePosition
import com.pure.launcher.designsystem.AmbientSize
import com.pure.launcher.designsystem.PureHomeSize
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.designsystem.PureThemeMode
import com.pure.launcher.ui.home.AmbientUiState

/**
 * PURE Minimal Settings Screen (ORDER 07-08)
 * Follows strict visual restraint:
 * - No heavy cards or complex editors
 * - Clear typographical hierarchy
 * - APPEARANCE (Theme, Home size)
 * - HOME (Personal line, Favorites overview)
 * - PAGES (CALM / SPACE page configuration)
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onThemeSelected: (PureThemeMode) -> Unit,
    onHomeSizeSelected: (PureHomeSize) -> Unit,
    onPersonalLineTextChanged: (String) -> Unit = {},
    onPersonalLinePositionSelected: (PersonalLinePosition) -> Unit = {},
    onPersonalLineAlignmentSelected: (PersonalLineAlignment) -> Unit = {},
    onFavoriteSlotSelected: (Int) -> Unit = {},
    onAddSpacePage: () -> Unit = {},
    onRemoveSpacePage: (String) -> Unit = {},
    ambientUiState: AmbientUiState = AmbientUiState(),
    onAmbientEnabledChanged: (Boolean) -> Unit = {},
    onAmbientSizeSelected: (AmbientSize) -> Unit = {},
    onWeatherEnabledChanged: (Boolean) -> Unit = {},
    onAirQualityEnabledChanged: (Boolean) -> Unit = {},
    onChangeLocation: () -> Unit = {},
    onUseCurrentLocation: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onDismiss()
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding()
            .padding(horizontal = PureTheme.spacing.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(vertical = PureTheme.spacing.xl)
        ) {
            // Header
            Text(
                text = "PURE",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))

            Text(
                text = "Preferences",
                style = PureTheme.typography.title,
                color = PureTheme.colors.textPrimary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.xl))

            // ==========================================
            // 1. APPEARANCE
            // ==========================================
            Text(
                text = "APPEARANCE",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // Theme
            SettingsSectionHeader(title = "Theme")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
            ) {
                PureThemeMode.entries.forEach { mode ->
                    val isSelected = uiState.themeMode == mode
                    val label = when (mode) {
                        PureThemeMode.SYSTEM -> "System"
                        PureThemeMode.LIGHT -> "Light"
                        PureThemeMode.DARK -> "Dark"
                    }
                    SettingsOptionItem(
                        label = label,
                        isSelected = isSelected,
                        onClick = { onThemeSelected(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

            // Home Size
            SettingsSectionHeader(title = "Home size")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
            ) {
                PureHomeSize.entries.forEach { size ->
                    val isSelected = uiState.homeSize == size
                    val label = when (size) {
                        PureHomeSize.SMALL -> "Small"
                        PureHomeSize.MEDIUM -> "Medium"
                        PureHomeSize.LARGE -> "Large"
                    }
                    SettingsOptionItem(
                        label = label,
                        isSelected = isSelected,
                        onClick = { onHomeSizeSelected(size) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.xl))

            // ==========================================
            // 2. HOME (Personal line & Favorites)
            // ==========================================
            Text(
                text = "HOME",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // Personal Line Text Input
            SettingsSectionHeader(title = "Personal line")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))

            var localText by remember(uiState.personalLine.text) {
                mutableStateOf(uiState.personalLine.text)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (localText.isEmpty()) {
                    Text(
                        text = "Off (tap to enter sentence)",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textTertiary
                    )
                }
                BasicTextField(
                    value = localText,
                    onValueChange = {
                        if (it.length <= 120) {
                            localText = it
                            onPersonalLineTextChanged(it)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = PureTheme.typography.body.copy(color = PureTheme.colors.textPrimary),
                    cursorBrush = SolidColor(PureTheme.colors.textPrimary),
                    singleLine = false,
                    maxLines = 2
                )
            }

            if (localText.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Clear",
                        style = PureTheme.typography.caption,
                        color = PureTheme.colors.textTertiary,
                        modifier = Modifier
                            .clickable {
                                localText = ""
                                onPersonalLineTextChanged("")
                            }
                            .padding(PureTheme.spacing.xs)
                    )
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // Position (Top / Center / Bottom)
            SettingsSectionHeader(title = "Position")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
            ) {
                PersonalLinePosition.entries.forEach { pos ->
                    val isSelected = uiState.personalLine.position == pos
                    val label = when (pos) {
                        PersonalLinePosition.TOP -> "Top"
                        PersonalLinePosition.CENTER -> "Center"
                        PersonalLinePosition.BOTTOM -> "Bottom"
                    }
                    SettingsOptionItem(
                        label = label,
                        isSelected = isSelected,
                        onClick = { onPersonalLinePositionSelected(pos) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // Alignment (Left / Center / Right)
            SettingsSectionHeader(title = "Alignment")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
            ) {
                PersonalLineAlignment.entries.forEach { align ->
                    val isSelected = uiState.personalLine.alignment == align
                    val label = when (align) {
                        PersonalLineAlignment.LEFT -> "Left"
                        PersonalLineAlignment.CENTER -> "Center"
                        PersonalLineAlignment.RIGHT -> "Right"
                    }
                    SettingsOptionItem(
                        label = label,
                        isSelected = isSelected,
                        onClick = { onPersonalLineAlignmentSelected(align) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

            // Favorites Overview
            SettingsSectionHeader(title = "Favorites (tap slot to replace)")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.sm)
            ) {
                uiState.favorites.forEachIndexed { index, fav ->
                    val symbol = when (index) {
                        0 -> "○"
                        1 -> "□"
                        2 -> "◎"
                        3 -> "◉"
                        else -> "•"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onFavoriteSlotSelected(index) }
                            ),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column {
                            Text(
                                text = symbol,
                                style = PureTheme.typography.body,
                                color = PureTheme.colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = fav.name,
                                style = PureTheme.typography.caption,
                                color = PureTheme.colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.xl))

            // ==========================================
            // 3. PAGES (ORDER 08: CALM / SPACE)
            // ==========================================
            Text(
                text = "PAGES",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            uiState.pageConfiguration.pages.forEach { page ->
                val label = when (page) {
                    is HomePage.Calm -> "CALM"
                    is HomePage.Space -> "SPACE"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textPrimary
                    )
                    if (page is HomePage.Space) {
                        Text(
                            text = "Remove",
                            style = PureTheme.typography.caption,
                            color = PureTheme.colors.textTertiary,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onRemoveSpacePage(page.id) }
                                )
                                .padding(PureTheme.spacing.xs)
                        )
                    }
                }
            }

            if (uiState.pageConfiguration.canAddPage()) {
                Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                Text(
                    text = "+ Add page",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textSecondary,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAddSpacePage
                        )
                        .padding(vertical = PureTheme.spacing.xs)
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.xxl))

            // ==========================================
            // 4. AMBIENT INFO (ORDER 09C Part B: weather / air quality / location)
            // ==========================================
            Text(
                text = "AMBIENT INFO",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            SettingsSectionHeader(title = "Ambient info")
            Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
            ) {
                SettingsOptionItem(
                    label = "On",
                    isSelected = ambientUiState.settings.enabled,
                    onClick = { onAmbientEnabledChanged(true) },
                    modifier = Modifier.weight(1f)
                )
                SettingsOptionItem(
                    label = "Off",
                    isSelected = !ambientUiState.settings.enabled,
                    onClick = { onAmbientEnabledChanged(false) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (ambientUiState.settings.enabled) {
                Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

                SettingsSectionHeader(title = "Size")
                Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
                ) {
                    AmbientSize.entries.forEach { size ->
                        val label = when (size) {
                            AmbientSize.SMALL -> "Small"
                            AmbientSize.MEDIUM -> "Medium"
                            AmbientSize.LARGE -> "Large"
                        }
                        SettingsOptionItem(
                            label = label,
                            isSelected = ambientUiState.settings.size == size,
                            onClick = { onAmbientSizeSelected(size) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

                SettingsSectionHeader(title = "Weather")
                Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
                ) {
                    SettingsOptionItem(
                        label = "On",
                        isSelected = ambientUiState.settings.weatherEnabled,
                        onClick = { onWeatherEnabledChanged(true) },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsOptionItem(
                        label = "Off",
                        isSelected = !ambientUiState.settings.weatherEnabled,
                        onClick = { onWeatherEnabledChanged(false) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

                SettingsSectionHeader(title = "Air quality")
                Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.md)
                ) {
                    SettingsOptionItem(
                        label = "On",
                        isSelected = ambientUiState.settings.airQualityEnabled,
                        onClick = { onAirQualityEnabledChanged(true) },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsOptionItem(
                        label = "Off",
                        isSelected = !ambientUiState.settings.airQualityEnabled,
                        onClick = { onAirQualityEnabledChanged(false) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

                SettingsSectionHeader(title = "Location")
                Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                Text(
                    text = when {
                        ambientUiState.isResolvingCurrentLocation -> "Locating…"
                        ambientUiState.settings.locationMode == AmbientLocationMode.CURRENT &&
                            ambientUiState.currentLocationUnavailable -> "Location unavailable"
                        ambientUiState.settings.locationMode == AmbientLocationMode.CURRENT ->
                            ambientUiState.weather?.location?.displayName ?: "Current location"
                        else -> ambientUiState.settings.manualLocation?.displayName ?: "Not set"
                    },
                    style = PureTheme.typography.body,
                    color = if (ambientUiState.settings.locationMode == AmbientLocationMode.CURRENT &&
                        ambientUiState.currentLocationUnavailable && !ambientUiState.isResolvingCurrentLocation
                    ) {
                        PureTheme.colors.textSecondary
                    } else {
                        PureTheme.colors.textPrimary
                    }
                )

                Spacer(modifier = Modifier.height(PureTheme.spacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PureTheme.spacing.lg)
                ) {
                    Text(
                        text = "Change location",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textSecondary,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onChangeLocation
                            )
                            .padding(vertical = PureTheme.spacing.xs)
                    )
                    Text(
                        text = "Use current location",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textSecondary,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onUseCurrentLocation
                            )
                            .padding(vertical = PureTheme.spacing.xs)
                    )
                }

                // ORDER 10 release hardening: Open-Meteo's data license (CC BY 4.0) requires
                // attribution "next to any location Open-Meteo data are displayed" (see
                // PRIVACY_NOTES.md / ORDER 10 report for the sourced terms). Placed quietly here
                // in Settings, next to the weather/location controls it belongs to, rather than
                // on CALM itself — CALM's locked visual language (Section 3) forbids adding any
                // new always-visible text, but Settings already documents Ambient's data source.
                Spacer(modifier = Modifier.height(PureTheme.spacing.lg))
                val attributionContext = LocalContext.current
                Text(
                    text = "Weather data by Open-Meteo.com",
                    style = PureTheme.typography.micro,
                    color = PureTheme.colors.textTertiary,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                try {
                                    attributionContext.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } catch (e: Exception) {
                                    // No browser available or similar — attribution text still
                                    // satisfies "reasonable manner" even if the link can't open.
                                }
                            }
                        )
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.xxl))

            // Close / Done button at bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Done",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.xl))

            // Build identifier (ORDER 09A.2): prevents stale-APK confusion across
            // devices by giving every build a visible, distinct identity.
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PURE ${BuildConfig.VERSION_NAME} · ${BuildConfig.BUILD_TYPE} ${BuildConfig.BUILD_ID}",
                    style = PureTheme.typography.caption,
                    color = PureTheme.colors.textTertiary
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.lg))
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = PureTheme.typography.body,
        color = PureTheme.colors.textSecondary,
        modifier = modifier
    )
}

@Composable
private fun SettingsOptionItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) PureTheme.colors.textPrimary else PureTheme.colors.textTertiary,
        animationSpec = PureTheme.motion.fastTweenColor,
        label = "option_text_color"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = label,
                style = if (isSelected) PureTheme.typography.title else PureTheme.typography.body,
                color = textColor
            )
            if (isSelected) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .height(2.dp)
                        .fillMaxWidth(0.4f)
                        .background(PureTheme.colors.textPrimary)
                )
            }
        }
    }
}
