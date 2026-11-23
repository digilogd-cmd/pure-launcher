package com.pure.launcher.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.icon.PureIconMode
import com.pure.launcher.ui.apps.components.AlphabetIndex
import com.pure.launcher.ui.apps.components.AppListItem
import com.pure.launcher.ui.apps.components.DrawerSearchBar
import kotlinx.coroutines.launch

@Composable
fun AppsScreen(
    uiState: AppDrawerUiState,
    onSearchQueryChange: (String) -> Unit,
    onIconModeChange: (PureIconMode) -> Unit = {},
    onAppLaunched: (InstalledApp) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PureTheme.spacing.lg)
        ) {
            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // Title
            Text(
                text = "APPS",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.sm))

            // Inline Search Bar
            DrawerSearchBar(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange
            )

            Spacer(modifier = Modifier.height(PureTheme.spacing.md))

            // Main App List with Alphabet Index
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Loading apps...",
                            style = PureTheme.typography.body,
                            color = PureTheme.colors.textTertiary
                        )
                    }
                } else if (uiState.searchQuery.isNotEmpty()) {
                    // Search Results List
                    if (uiState.filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No apps found",
                                style = PureTheme.typography.body,
                                color = PureTheme.colors.textTertiary
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = uiState.filteredApps,
                                key = { it.id }
                            ) { app ->
                                AppListItem(
                                    app = app,
                                    iconMode = uiState.iconMode,
                                    onClick = {
                                        app.launch(context)
                                        onAppLaunched(app)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // Full Alphabetical App List
                    Row(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            uiState.sections.forEach { section ->
                                // Section Letter Header
                                item(key = "header_${section.letter}") {
                                    Text(
                                        text = section.letter.toString(),
                                        style = PureTheme.typography.micro,
                                        color = PureTheme.colors.textTertiary,
                                        modifier = Modifier.padding(
                                            top = PureTheme.spacing.md,
                                            bottom = PureTheme.spacing.xxs,
                                            start = PureTheme.spacing.xs
                                        )
                                    )
                                }

                                items(
                                    items = section.apps,
                                    key = { it.id }
                                ) { app ->
                                    AppListItem(
                                        app = app,
                                        iconMode = uiState.iconMode,
                                        onClick = {
                                            app.launch(context)
                                            onAppLaunched(app)
                                        }
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(PureTheme.spacing.xl))
                            }
                        }

                        // Subtle Alphabet Fast Index on the right edge
                        AlphabetIndex(
                            availableLetters = uiState.availableLetters,
                            onLetterSelected = { letter ->
                                val targetIndex = uiState.letterToIndexMap[letter]
                                if (targetIndex != null) {
                                    coroutineScope.launch {
                                        listState.scrollToItem(targetIndex)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = PureTheme.spacing.xs)
                        )
                    }
                }
            }
        }
    }
}
