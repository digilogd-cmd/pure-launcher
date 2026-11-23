package com.pure.launcher.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.ui.apps.AppDrawerViewModel
import com.pure.launcher.ui.apps.AppsScreen
import com.pure.launcher.ui.home.AmbientViewModel
import com.pure.launcher.ui.home.HomePagerScreen
import com.pure.launcher.ui.home.HomeViewModel
import com.pure.launcher.ui.home.components.FavoriteAppPickerSheet
import com.pure.launcher.ui.home.space.SpaceActionsSheet
import com.pure.launcher.ui.home.space.SpaceArrangeScreen
import com.pure.launcher.ui.home.space.SpaceRemovalConfirmDialog
import com.pure.launcher.ui.home.space.SpaceWidgetViewModel
import com.pure.launcher.ui.home.space.WidgetPickerScreen
import com.pure.launcher.ui.search.SearchScreen
import com.pure.launcher.ui.search.SearchViewModel
import com.pure.launcher.ui.settings.LocationSearchScreen
import com.pure.launcher.ui.settings.SettingsScreen
import com.pure.launcher.ui.settings.SettingsViewModel

enum class LauncherScreen {
    HOME,
    APPS,
    SEARCH,
    SETTINGS
}

@Composable
fun MainContainer(
    mainViewModel: MainViewModel = viewModel(),
    homeViewModel: HomeViewModel = viewModel(),
    appDrawerViewModel: AppDrawerViewModel = viewModel(),
    searchViewModel: SearchViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    spaceWidgetViewModel: SpaceWidgetViewModel = viewModel(),
    ambientViewModel: AmbientViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val currentScreen by mainViewModel.currentScreen.collectAsState()
    val replacingSlotIndex by mainViewModel.favoritePickerSlotIndex.collectAsState()
    val homeResetSignal by mainViewModel.homeResetSignal.collectAsState()
    val pendingSpaceRemoval by mainViewModel.pendingSpaceRemoval.collectAsState()
    var drawerDragY by remember { mutableFloatStateOf(0f) }

    val homeUiState by homeViewModel.uiState.collectAsState()
    val ambientUiState by ambientViewModel.uiState.collectAsState()
    val settingsUiState by settingsViewModel.uiState.collectAsState()

    val spaceActionsPageId by spaceWidgetViewModel.spaceActionsPageId.collectAsState()
    val widgetPickerPageId by spaceWidgetViewModel.widgetPickerPageId.collectAsState()
    val arrangingPageId by spaceWidgetViewModel.arrangingPageId.collectAsState()
    val widgetPlacements by spaceWidgetViewModel.placements.collectAsState()

    // ORDER 09A: Android Home's global reset also closes SPACE-widget overlays. This piggybacks
    // on the SAME homeResetSignal MainViewModel already emits, rather than adding cross-
    // ViewModel coupling inside MainViewModel.resetToHome() itself.
    LaunchedEffect(homeResetSignal) {
        spaceWidgetViewModel.dismissAllOverlays()
        ambientViewModel.dismissLocationSearch()
    }

    // ORDER 09B Section 2: the reverse direction — widget-management flow completions that have
    // no direct Compose call site (bind/configure cancel, successful commit) ask, via this
    // signal, to be sent back to CALM. Same canonical resetToHome() every other overlay uses.
    LaunchedEffect(Unit) {
        spaceWidgetViewModel.requestCalmReturn.collect {
            mainViewModel.resetToHome()
        }
    }

    // Back key peels one layer at a time: Favorite Picker -> whatever is underneath -> Home.
    // This is deliberately distinct from Android Home (mainViewModel.resetToHome()), which
    // always drops straight to CALM regardless of how many layers are open.
    BackHandler(enabled = replacingSlotIndex != null || currentScreen != LauncherScreen.HOME) {
        if (replacingSlotIndex != null) {
            mainViewModel.dismissFavoritePicker()
        } else {
            mainViewModel.navigateTo(LauncherScreen.HOME)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Base HOME surface: SPACE <- CALM -> SPACE (ORDER 08 page architecture, ORDER 09A widgets)
        HomePagerScreen(
            uiState = homeUiState,
            resetSignal = homeResetSignal,
            widgetPlacements = widgetPlacements,
            arrangingPageId = arrangingPageId,
            ambientUiState = ambientUiState,
            onAppClick = { /* Handled */ },
            onSwipeUp = {
                mainViewModel.navigateTo(LauncherScreen.APPS)
            },
            onSwipeDown = {
                searchViewModel.clearQuery()
                mainViewModel.navigateTo(LauncherScreen.SEARCH)
            },
            onLongPressEmpty = {
                mainViewModel.navigateTo(LauncherScreen.SETTINGS)
            },
            onFavoriteLongPress = { slotIndex ->
                mainViewModel.openFavoritePicker(slotIndex)
            },
            onSpaceLongPress = { spacePageId ->
                spaceWidgetViewModel.openSpaceActions(spacePageId)
            }
        )

        // APP DRAWER overlay surface with quiet physical slide & fade transition (Swipe UP)
        AnimatedVisibility(
            visible = currentScreen == LauncherScreen.APPS,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> (fullHeight * 0.18f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> (fullHeight * 0.18f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .draggable(
                        state = rememberDraggableState { delta ->
                            drawerDragY += delta
                        },
                        orientation = Orientation.Vertical,
                        onDragStarted = { drawerDragY = 0f },
                        onDragStopped = { velocity ->
                            if (velocity > 250f || drawerDragY > 80f) {
                                mainViewModel.resetToHome()
                            }
                            drawerDragY = 0f
                        }
                    )
            ) {
                // ORDER 10 release hardening (Section 8/11): collected here, inside the overlay's
                // own content, rather than unconditionally at the top of MainContainer — Compose
                // does not enter this content block (and therefore does not subscribe to
                // appDrawerViewModel.uiState, which would start its combine/groupBy/Collator-sort
                // pipeline via stateIn's WhileSubscribed) until the Drawer is actually opened for
                // the first time. Previously this subscription started at cold start regardless
                // of whether the user ever opened the Drawer, competing with CALM's own first
                // frame for CPU — see the ORDER 10 completion report's before/after cold-start
                // measurements.
                val drawerUiState by appDrawerViewModel.uiState.collectAsState()
                AppsScreen(
                    uiState = drawerUiState,
                    onSearchQueryChange = { appDrawerViewModel.onSearchQueryChanged(it) },
                    onAppLaunched = {
                        mainViewModel.resetToHome()
                    }
                )
            }
        }

        // UNIVERSAL SEARCH overlay surface with quiet physical slide from top & fade (Swipe DOWN)
        AnimatedVisibility(
            visible = currentScreen == LauncherScreen.SEARCH,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> -(fullHeight * 0.15f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> -(fullHeight * 0.15f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            // Same reasoning as the Drawer's drawerUiState above — deferred until Search is
            // actually opened for the first time.
            val searchUiState by searchViewModel.uiState.collectAsState()
            SearchScreen(
                uiState = searchUiState,
                onQueryChange = { searchViewModel.onQueryChanged(it) },
                onClearQuery = { searchViewModel.clearQuery() },
                onAppLaunched = { app ->
                    searchViewModel.onAppLaunched(app)
                    mainViewModel.resetToHome()
                },
                onDismiss = {
                    mainViewModel.resetToHome()
                }
            )
        }

        // MINIMAL SETTINGS overlay surface (Long press on empty CALM)
        AnimatedVisibility(
            visible = currentScreen == LauncherScreen.SETTINGS,
            enter = fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            SettingsScreen(
                uiState = settingsUiState,
                onThemeSelected = { mode -> settingsViewModel.setThemeMode(mode) },
                onHomeSizeSelected = { size -> settingsViewModel.setHomeSize(size) },
                onPersonalLineTextChanged = { text -> settingsViewModel.setPersonalLineText(text) },
                onPersonalLinePositionSelected = { pos -> settingsViewModel.setPersonalLinePosition(pos) },
                onPersonalLineAlignmentSelected = { align -> settingsViewModel.setPersonalLineAlignment(align) },
                onFavoriteSlotSelected = { slotIndex -> mainViewModel.openFavoritePicker(slotIndex) },
                onAddSpacePage = { settingsViewModel.addSpacePage() },
                onRemoveSpacePage = { id ->
                    // ORDER 09A Section 21: removing a SPACE that holds a widget needs
                    // confirmation; a widget-less SPACE is removed immediately as before.
                    if (widgetPlacements.containsKey(id)) {
                        mainViewModel.requestSpaceRemoval(id)
                    } else {
                        settingsViewModel.removeSpacePage(id)
                    }
                },
                ambientUiState = ambientUiState,
                onAmbientEnabledChanged = { enabled -> ambientViewModel.setAmbientEnabled(enabled) },
                onAmbientSizeSelected = { size -> ambientViewModel.setAmbientSize(size) },
                onWeatherEnabledChanged = { enabled -> ambientViewModel.setWeatherEnabled(enabled) },
                onAirQualityEnabledChanged = { enabled -> ambientViewModel.setAirQualityEnabled(enabled) },
                onChangeLocation = { ambientViewModel.openLocationSearch() },
                onUseCurrentLocation = { ambientViewModel.selectCurrentLocationMode() },
                onDismiss = { mainViewModel.resetToHome() }
            )
        }

        // AMBIENT LOCATION SEARCH overlay (ORDER 09C Section 19/20)
        val locationSearchOpen by ambientViewModel.locationSearchOpen.collectAsState()
        AnimatedVisibility(
            visible = locationSearchOpen,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> (fullHeight * 0.2f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> (fullHeight * 0.2f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            LocationSearchScreen(
                onSearch = { query -> ambientViewModel.searchLocations(query) },
                onLocationSelected = { location ->
                    ambientViewModel.selectManualLocation(location)
                    ambientViewModel.dismissLocationSearch()
                },
                onDismiss = { ambientViewModel.dismissLocationSearch() }
            )
        }

        // FAVORITE APP PICKER SHEET overlay
        AnimatedVisibility(
            visible = replacingSlotIndex != null,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> (fullHeight * 0.2f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> (fullHeight * 0.2f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            replacingSlotIndex?.let { slotIndex ->
                FavoriteAppPickerSheet(
                    slotIndex = slotIndex,
                    onAppSelected = { selectedApp ->
                        homeViewModel.replaceFavorite(slotIndex, selectedApp)
                        mainViewModel.dismissFavoritePicker()
                    },
                    onDismiss = {
                        mainViewModel.dismissFavoritePicker()
                    }
                )
            }
        }

        // SPACE ACTIONS SHEET overlay (ORDER 09A: long press empty/occupied SPACE)
        AnimatedVisibility(
            visible = spaceActionsPageId != null,
            enter = fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            spaceActionsPageId?.let { spacePageId ->
                SpaceActionsSheet(
                    widgetCount = spaceWidgetViewModel.widgetCount(spacePageId),
                    canAddWidget = spaceWidgetViewModel.canAddWidget(spacePageId),
                    onAddWidget = { spaceWidgetViewModel.openWidgetPicker() },
                    onArrangeWidgets = { spaceWidgetViewModel.openArrangeMode(spacePageId) },
                    onDismiss = { spaceWidgetViewModel.dismissSpaceActions() }
                )
            }
        }

        // SPACE ARRANGE MODE overlay: freeform drag/resize/remove/add (replaces the ORDER 09C
        // preset-only WIDGET SIZE SHEET now that a page can hold more than one widget).
        AnimatedVisibility(
            visible = arrangingPageId != null,
            enter = fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            arrangingPageId?.let { spacePageId ->
                SpaceArrangeScreen(
                    spacePageId = spacePageId,
                    placements = widgetPlacements[spacePageId].orEmpty(),
                    canAddMore = spaceWidgetViewModel.canAddWidget(spacePageId),
                    onMoveWidget = { appWidgetId, x, y -> spaceWidgetViewModel.moveWidget(appWidgetId, x, y) },
                    onResizeWidget = { appWidgetId, width, height -> spaceWidgetViewModel.resizeWidget(appWidgetId, width, height) },
                    onRemoveWidget = { appWidgetId -> spaceWidgetViewModel.removeWidgetById(appWidgetId) },
                    onAddWidget = { spaceWidgetViewModel.openWidgetPicker() },
                    onDone = { spaceWidgetViewModel.exitArrangeMode() }
                )
            }
        }

        // WIDGET PICKER overlay (ORDER 09A)
        AnimatedVisibility(
            visible = widgetPickerPageId != null,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> (fullHeight * 0.2f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> (fullHeight * 0.2f).toInt() },
                animationSpec = PureTheme.motion.quietSpringOffset
            ) + fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            WidgetPickerScreen(
                providers = spaceWidgetViewModel.installedProviders(),
                onProviderSelected = { info -> spaceWidgetViewModel.selectProvider(info) },
                // ORDER 09B Section 2: Widget Picker's Back AND Cancel both exit the flow -> CALM.
                // resetToHome()'s cascading homeResetSignal already clears widgetPickerPageId via
                // the dismissAllOverlays() effect above, so no separate dismiss call is needed.
                onDismiss = { mainViewModel.resetToHome() }
            )
        }

        // SPACE REMOVAL CONFIRMATION overlay (ORDER 09A Section 21)
        AnimatedVisibility(
            visible = pendingSpaceRemoval != null,
            enter = fadeIn(animationSpec = PureTheme.motion.normalTweenFloat),
            exit = fadeOut(animationSpec = PureTheme.motion.fastTweenFloat)
        ) {
            pendingSpaceRemoval?.let { spacePageId ->
                SpaceRemovalConfirmDialog(
                    onCancel = { mainViewModel.cancelSpaceRemoval() },
                    onConfirm = {
                        spaceWidgetViewModel.removeAllWidgetsForSpace(spacePageId)
                        settingsViewModel.removeSpacePage(spacePageId)
                        mainViewModel.cancelSpaceRemoval()
                    }
                )
            }
        }
    }
}
