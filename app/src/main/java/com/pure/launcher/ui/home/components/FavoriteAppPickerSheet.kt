package com.pure.launcher.ui.home.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.data.repository.PureAppRepository
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.search.SearchRanker

/**
 * PURE Minimal Favorite App Picker
 * Strict adherence to PURE aesthetic:
 * - No heavy Material cards
 * - Typography-first layout
 * - Direct access to installed launchable activities via PureAppRepository
 * - Searchable for fast scanning
 */
@Composable
fun FavoriteAppPickerSheet(
    slotIndex: Int,
    onAppSelected: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onDismiss()
    }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val appRepository = remember { PureAppRepository.getInstance(context) }
    val allApps by appRepository.apps.collectAsState()
    // ORDER 08 Phase 0.4: reuse the repository's own loading state (no new repository) to avoid
    // flashing an empty list on a cold picker open before the first scan completes.
    val isLoading by appRepository.isLoading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val filteredApps = remember(searchQuery, allApps) {
        if (searchQuery.isBlank()) {
            allApps
        } else {
            SearchRanker.rankApps(allApps, searchQuery)
        }
    }

    val slotSymbol = when (slotIndex) {
        0 -> "○"
        1 -> "□"
        2 -> "◎"
        3 -> "◉"
        else -> "•"
    }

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
                .padding(vertical = PureTheme.spacing.xl)
        ) {
            // 1. Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "REPLACE FAVORITE",
                        style = PureTheme.typography.caption,
                        color = PureTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(PureTheme.spacing.xs))
                    Text(
                        text = "Slot ${slotIndex + 1}  $slotSymbol",
                        style = PureTheme.typography.title,
                        color = PureTheme.colors.textPrimary
                    )
                }

                Text(
                    text = "Cancel",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textSecondary,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .padding(PureTheme.spacing.sm)
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

            // 2. Minimal Search Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search apps...",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textTertiary
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = PureTheme.typography.body.copy(color = PureTheme.colors.textPrimary),
                    cursorBrush = SolidColor(PureTheme.colors.textPrimary),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // 3. Apps List
            if (isLoading && allApps.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading apps...",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textTertiary
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(PureTheme.spacing.xs)
                ) {
                    items(
                        items = filteredApps,
                        key = { it.id }
                    ) { app ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAppSelected(app)
                                    }
                                ),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = app.label,
                                style = PureTheme.typography.body,
                                color = PureTheme.colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
