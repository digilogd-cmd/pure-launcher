package com.pure.launcher.ui.search

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.icon.PureIconMode
import com.pure.launcher.icon.PureIconView
import kotlinx.coroutines.delay
import java.net.URLEncoder

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onAppLaunched: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val haptics = LocalHapticFeedback.current

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()

    // ORDER 06 REAL DEVICE FIX: Search must always start at top (index = 0, scrollOffset = 0)
    // Whenever the effective search query changes, reset result list scroll immediately
    LaunchedEffect(uiState.query) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0, 0)
        }
    }

    // Auto-focus, reset scroll and open keyboard on enter
    LaunchedEffect(Unit) {
        listState.scrollToItem(0, 0)
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // Back key returns toward Home
    BackHandler {
        keyboardController?.hide()
        onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding()
            // Gesture: Swipe up to dismiss Search
            .draggable(
                state = rememberDraggableState { delta ->
                    dragOffsetY += delta
                },
                orientation = Orientation.Vertical,
                onDragStarted = { dragOffsetY = 0f },
                onDragStopped = { velocity ->
                    if (velocity < -200f || dragOffsetY < -60f) {
                        keyboardController?.hide()
                        onDismiss()
                    }
                    dragOffsetY = 0f
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PureTheme.spacing.lg)
                .imePadding() // ORDER 05 P0: Ensures entire list & web fallback are scrollable above soft keyboard
        ) {
            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // 1. SECTION LABEL
            Text(
                text = "SEARCH",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // 2. MINIMAL SEARCH INPUT
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = PureTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Korean/Japanese IME fix: uiState.query round-trips through a StateFlow
                    // combine() pipeline, so it can lag one recomposition behind the keystroke.
                    // Binding BasicTextField's value directly to that lagging state resets the
                    // IME's in-progress jamo composition on every recomposition (e.g. typing
                    // "웹" renders as "ㅞㅇ"). Buffering locally first — same pattern already
                    // used for Personal Line below — keeps the field in sync with the IME and
                    // only re-syncs from uiState.query when it actually differs (e.g. clear).
                    var localQuery by remember(uiState.query) { mutableStateOf(uiState.query) }

                    if (localQuery.isEmpty()) {
                        Text(
                            text = "Search or type...",
                            style = PureTheme.typography.title,
                            color = PureTheme.colors.textTertiary
                        )
                    }

                    BasicTextField(
                        value = localQuery,
                        onValueChange = {
                            localQuery = it
                            onQueryChange(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        textStyle = PureTheme.typography.title.copy(
                            color = PureTheme.colors.textPrimary
                        ),
                        cursorBrush = SolidColor(PureTheme.colors.textPrimary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val topApp = uiState.appResults.firstOrNull()?.app
                                if (topApp != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topApp.launch(context)
                                    onAppLaunched(topApp)
                                    keyboardController?.hide()
                                    onDismiss()
                                } else if (uiState.query.isNotBlank()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    launchWebSearch(context, uiState.query)
                                    keyboardController?.hide()
                                    onDismiss()
                                }
                            }
                        )
                    )
                }

                if (uiState.query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onClearQuery() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕",
                            style = PureTheme.typography.body,
                            color = PureTheme.colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.lg))

            // 3. RESULTS / RECENTS
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Empty state: show RECENT if available
                if (uiState.query.isBlank()) {
                    if (uiState.recentApps.isNotEmpty()) {
                        item(key = "header_recent") {
                            Text(
                                text = "RECENT",
                                style = PureTheme.typography.caption,
                                color = PureTheme.colors.textSecondary,
                                modifier = Modifier.padding(bottom = PureTheme.spacing.xs)
                            )
                        }

                        items(
                            items = uiState.recentApps,
                            key = { "recent_${it.id}" }
                        ) { app ->
                            SearchResultAppItem(
                                app = app,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    app.launch(context)
                                    onAppLaunched(app)
                                    keyboardController?.hide()
                                    onDismiss()
                                }
                            )
                        }
                    }
                } else {
                    // Query is active: APPS Section
                    if (uiState.appResults.isNotEmpty()) {
                        item(key = "header_apps") {
                            Text(
                                text = "APPS",
                                style = PureTheme.typography.caption,
                                color = PureTheme.colors.textSecondary,
                                modifier = Modifier.padding(bottom = PureTheme.spacing.xs)
                            )
                        }

                        items(
                            items = uiState.appResults,
                            key = { it.id }
                        ) { result ->
                            val app = result.app
                            if (app != null) {
                                SearchResultAppItem(
                                    app = app,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        app.launch(context)
                                        onAppLaunched(app)
                                        keyboardController?.hide()
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        item(key = "spacer_between_sections") {
                            Spacer(modifier = Modifier.height(PureTheme.spacing.lg))
                        }
                    }

                    // Query is active: WEB Section (always available, zero dead-end)
                    uiState.webResult?.let { web ->
                        item(key = "header_web") {
                            Text(
                                text = "WEB",
                                style = PureTheme.typography.caption,
                                color = PureTheme.colors.textSecondary,
                                modifier = Modifier.padding(bottom = PureTheme.spacing.xs)
                            )
                        }

                        item(key = "item_web") {
                            SearchResultWebItem(
                                text = web.primaryText,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    launchWebSearch(context, web.query ?: uiState.query)
                                    keyboardController?.hide()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                item(key = "bottom_breathing_space") {
                    Spacer(modifier = Modifier.height(PureTheme.spacing.xl))
                }
            }
        }
    }
}

@Composable
fun SearchResultAppItem(
    app: InstalledApp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = PureTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PureIconView(
            app = app,
            mode = PureIconMode.OUTLINE,
            modifier = Modifier.size(36.dp)
        )

        Spacer(modifier = Modifier.width(PureTheme.spacing.md))

        Text(
            text = app.label,
            style = PureTheme.typography.body,
            color = PureTheme.colors.textPrimary
        )
    }
}

@Composable
fun SearchResultWebItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = PureTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Quiet web indicator
        Text(
            text = "↗",
            style = PureTheme.typography.body,
            color = PureTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = PureTheme.spacing.xs)
        )

        Spacer(modifier = Modifier.width(PureTheme.spacing.sm))

        Text(
            text = text,
            style = PureTheme.typography.body,
            color = PureTheme.colors.textPrimary
        )
    }
}

private fun launchWebSearch(context: Context, query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return

    try {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, trimmed)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        try {
            val url = "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        } catch (ignored: Exception) {}
    }
}
