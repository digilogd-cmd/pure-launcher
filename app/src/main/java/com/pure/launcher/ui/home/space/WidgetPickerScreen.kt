package com.pure.launcher.ui.home.space

import android.appwidget.AppWidgetProviderInfo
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.WidgetCandidate
import com.pure.launcher.data.widget.WidgetPickerLogic
import com.pure.launcher.data.widget.WidgetPickerResults
import com.pure.launcher.designsystem.PureTheme
import kotlinx.coroutines.delay

/**
 * PURE app-grouped, searchable widget picker (ORDER 09B).
 *
 * Replaces the ORDER 09A flat list (unusable on a real phone with 60+ widgets installed) with
 * two levels: an app-grouped first level, and a per-app widget list one tap in. Typing in the
 * always-available search field bypasses the app-group level entirely and flattens straight to
 * matching widgets (ORDER 09B Section 6) — the grouping/search/sort decisions themselves live in
 * [WidgetPickerLogic], a pure function this Composable only calls into and renders.
 *
 * Two navigation layers, deliberately simple: Back at the drilled-in (single app) level goes up
 * one level; Back at the top level (grouped or searching) exits the picker; "Cancel" always
 * exits the picker outright regardless of level.
 */
@Composable
fun WidgetPickerScreen(
    providers: List<AppWidgetProviderInfo>,
    onProviderSelected: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    val candidates = remember(providers) {
        providers.map { info ->
            val appLabel = try {
                packageManager.getApplicationInfo(info.provider.packageName, 0)
                    .loadLabel(packageManager).toString()
            } catch (e: Exception) {
                info.provider.packageName
            }
            val widgetLabel = try {
                info.loadLabel(packageManager).ifBlank { appLabel }
            } catch (e: Exception) {
                appLabel
            }
            WidgetCandidate(
                providerPackageName = info.provider.packageName,
                providerClassName = info.provider.className,
                appLabel = appLabel,
                widgetLabel = widgetLabel
            )
        }
    }
    // Maps a WidgetCandidate's platform identity back to the real AppWidgetProviderInfo needed
    // to actually bind it — grouping/search only ever operate on the plain, testable candidates.
    val providerLookup = remember(providers) {
        providers.associateBy { it.provider.packageName to it.provider.className }
    }

    var query by remember { mutableStateOf("") }
    var selectedPackage by remember { mutableStateOf<String?>(null) }

    val allGroups = remember(candidates) { WidgetPickerLogic.group(candidates) }
    val results = remember(candidates, query) { WidgetPickerLogic.resultsFor(candidates, query) }
    val drilledGroup = selectedPackage?.let { pkg -> allGroups.find { it.packageName == pkg } }

    val listState = rememberLazyListState()
    LaunchedEffect(query, selectedPackage) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    BackHandler {
        if (selectedPackage != null) {
            selectedPackage = null
        } else {
            keyboardController?.hide()
            onDismiss()
        }
    }

    fun selectCandidate(candidate: WidgetCandidate) {
        val info = providerLookup[candidate.providerPackageName to candidate.providerClassName] ?: return
        keyboardController?.hide()
        onProviderSelected(info)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding()
            .padding(horizontal = PureTheme.spacing.lg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // ---- Header: top-level label, or a drilled-in app's back breadcrumb ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val group = drilledGroup
                if (group != null) {
                    Text(
                        text = "← ${group.appLabel}",
                        style = PureTheme.typography.caption,
                        color = PureTheme.colors.textSecondary,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { selectedPackage = null }
                            )
                            .padding(PureTheme.spacing.sm)
                    )
                } else {
                    Text(
                        text = "WIDGETS",
                        style = PureTheme.typography.caption,
                        color = PureTheme.colors.textSecondary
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
                            onClick = {
                                keyboardController?.hide()
                                onDismiss()
                            }
                        )
                        .padding(PureTheme.spacing.sm)
                )
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // ---- Search field: only at the top level; a drilled-in app is already a short list ----
            if (drilledGroup == null) {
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
                        if (query.isEmpty()) {
                            Text(
                                text = "Search widgets",
                                style = PureTheme.typography.body,
                                color = PureTheme.colors.textTertiary
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            textStyle = PureTheme.typography.body.copy(color = PureTheme.colors.textPrimary),
                            cursorBrush = SolidColor(PureTheme.colors.textPrimary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() })
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                style = PureTheme.typography.caption,
                                color = PureTheme.colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(PureTheme.spacing.md))
            }

            // ---- Content ----
            if (candidates.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No widgets available",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textTertiary
                    )
                }
            } else if (drilledGroup != null) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize().imePadding()) {
                    items(items = drilledGroup.widgets, key = { "${it.providerPackageName}/${it.providerClassName}" }) { candidate ->
                        WidgetRow(text = candidate.widgetLabel, onClick = { selectCandidate(candidate) })
                    }
                }
            } else when (val r = results) {
                is WidgetPickerResults.Grouped -> {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().imePadding()) {
                        items(items = r.groups, key = { it.packageName }) { group ->
                            AppGroupRow(
                                appLabel = group.appLabel,
                                widgetCount = group.widgets.size,
                                onClick = { selectedPackage = group.packageName }
                            )
                        }
                    }
                }
                is WidgetPickerResults.Flat -> {
                    if (r.widgets.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No widgets found",
                                style = PureTheme.typography.body,
                                color = PureTheme.colors.textTertiary
                            )
                        }
                    } else {
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().imePadding()) {
                            items(items = r.widgets, key = { "${it.providerPackageName}/${it.providerClassName}" }) { candidate ->
                                SearchResultRow(candidate = candidate, onClick = { selectCandidate(candidate) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGroupRow(
    appLabel: String,
    widgetCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(modifier = Modifier.padding(vertical = PureTheme.spacing.xs)) {
            Text(
                text = appLabel,
                style = PureTheme.typography.body,
                color = PureTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (widgetCount == 1) "1 widget" else "$widgetCount widgets",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textTertiary
            )
        }
    }
}

@Composable
private fun WidgetRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = PureTheme.typography.body,
            color = PureTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = PureTheme.spacing.xs)
        )
    }
}

@Composable
private fun SearchResultRow(
    candidate: WidgetCandidate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(modifier = Modifier.padding(vertical = PureTheme.spacing.xs)) {
            Text(
                text = candidate.appLabel,
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = candidate.widgetLabel,
                style = PureTheme.typography.body,
                color = PureTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
