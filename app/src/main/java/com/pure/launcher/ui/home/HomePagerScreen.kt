package com.pure.launcher.ui.home

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.HomePage
import com.pure.launcher.data.model.SpaceWidgetPlacement
import com.pure.launcher.ui.home.space.SpaceScreen

/**
 * PURE Home Page architecture (ORDER 08): SPACE <- CALM -> SPACE.
 *
 * Hosts CALM (the existing [HomeScreen]) and up to two SPACE pages inside a single
 * [HorizontalPager]. CALM's own gesture detector yields horizontal-dominant drags to
 * this pager (see [com.pure.launcher.ui.home.gesture.HomeGestureClassifier]), while the
 * pager itself is orientation-locked to horizontal drags and therefore never claims
 * vertical gestures — CALM's Swipe Up/Down (Drawer/Search) keeps working unmodified,
 * and SPACE pages stay free for future ORDER 09 vertical widget gestures.
 *
 * The visible page is intentionally never persisted (see [HomeViewModel]/
 * [com.pure.launcher.data.repository.PureSettingsRepository]) — every recomposition
 * starts the pager at CALM, and [resetSignal] is the single channel used to snap back
 * to CALM on demand (Android Home button, overlay dismissal, etc).
 */
@Composable
fun HomePagerScreen(
    uiState: HomeUiState,
    resetSignal: Int,
    widgetPlacements: Map<String, List<SpaceWidgetPlacement>> = emptyMap(),
    arrangingPageId: String? = null,
    ambientUiState: AmbientUiState = AmbientUiState(),
    onAppClick: (FavoriteApp) -> Unit,
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onLongPressEmpty: () -> Unit = {},
    onFavoriteLongPress: (Int) -> Unit = {},
    onSpaceLongPress: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pages = uiState.pageConfiguration.pages
    val calmIndex = uiState.pageConfiguration.calmIndex.coerceAtLeast(0)

    val pagerState = rememberPagerState(initialPage = calmIndex) { pages.size }

    // Global "return to quiet" signal (bumped by MainViewModel.resetToHome()). Fires on every
    // increment, including repeats while already on CALM, so it's safe to call unconditionally.
    LaunchedEffect(resetSignal) {
        val targetIndex = pages.indexOfFirst { it is HomePage.Calm }.coerceAtLeast(0)
        if (pagerState.currentPage != targetIndex) {
            pagerState.scrollToPage(targetIndex)
        }
    }

    // Defensive: if the page configuration shrinks (a SPACE the user is currently sitting on
    // gets deleted from Settings, which renders as a full-screen overlay on top of this pager)
    // keep the pager index valid rather than crashing.
    LaunchedEffect(pages.size) {
        if (pagerState.currentPage >= pages.size) {
            pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier
    ) { pageIndex ->
        when (val page = pages.getOrNull(pageIndex)) {
            is HomePage.Space -> SpaceScreen(
                spacePageId = page.id,
                placements = widgetPlacements[page.id].orEmpty(),
                isArranging = arrangingPageId == page.id,
                onLongPress = onSpaceLongPress
            )
            else -> HomeScreen(
                uiState = uiState,
                ambientUiState = ambientUiState,
                onAppClick = onAppClick,
                onSwipeUp = onSwipeUp,
                onSwipeDown = onSwipeDown,
                onLongPressEmpty = onLongPressEmpty,
                onFavoriteLongPress = onFavoriteLongPress
            )
        }
    }
}
