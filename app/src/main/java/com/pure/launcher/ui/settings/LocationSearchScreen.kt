package com.pure.launcher.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.AmbientLocation
import com.pure.launcher.designsystem.PureTheme
import kotlinx.coroutines.delay

/**
 * PURE minimal manual-location search (ORDER 09C Section 19).
 *
 * A practical human-readable place search ("Seoul", "Hannam-dong") — the user never types
 * coordinates. Debounces input before calling the real geocoding lookup so typing quickly does
 * not fire a network request per keystroke.
 */
@Composable
fun LocationSearchScreen(
    onSearch: suspend (String) -> List<AmbientLocation>,
    onLocationSelected: (AmbientLocation) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AmbientLocation>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(400) // debounce: avoid a network call per keystroke
        results = onSearch(query)
        isSearching = false
    }

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
    }

    BackHandler {
        keyboardController?.hide()
        onDismiss()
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOCATION",
                    style = PureTheme.typography.caption,
                    color = PureTheme.colors.textSecondary
                )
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = PureTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search location",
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
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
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
                        Text(text = "✕", style = PureTheme.typography.caption, color = PureTheme.colors.textSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            when {
                query.isBlank() -> Unit // nothing to show yet; keep it quiet
                isSearching -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Searching…", style = PureTheme.typography.body, color = PureTheme.colors.textTertiary)
                }
                results.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "No locations found", style = PureTheme.typography.body, color = PureTheme.colors.textTertiary)
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize().imePadding()) {
                    items(items = results, key = { "${it.latitude},${it.longitude},${it.displayName}" }) { location ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        keyboardController?.hide()
                                        onLocationSelected(location)
                                    }
                                ),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = location.displayName,
                                style = PureTheme.typography.body,
                                color = PureTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = PureTheme.spacing.xs)
                            )
                        }
                    }
                }
            }
        }
    }
}
