package com.pure.launcher.ui.main

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainViewModel : ViewModel() {

    private val _currentScreen = MutableStateFlow(LauncherScreen.HOME)
    val currentScreen: StateFlow<LauncherScreen> = _currentScreen.asStateFlow()

    // ORDER 08 Phase 0.2: the Favorite Picker's open/closed state now lives here instead of as
    // local MainContainer Compose state, so resetToHome() has a single place to clear it from.
    private val _favoritePickerSlotIndex = MutableStateFlow<Int?>(null)
    val favoritePickerSlotIndex: StateFlow<Int?> = _favoritePickerSlotIndex.asStateFlow()

    // ORDER 08: monotonically increasing token. Every increment tells the Home page pager to
    // land back on CALM. A plain value (rather than a one-shot event) so it fires reliably even
    // when currentScreen was already HOME (e.g. pressing Android Home while already on SPACE).
    private val _homeResetSignal = MutableStateFlow(0)
    val homeResetSignal: StateFlow<Int> = _homeResetSignal.asStateFlow()

    // ORDER 09A Section 21: a SPACE removal that would also destroy a widget needs confirmation.
    // A widget-less SPACE never sets this — MainContainer removes it immediately instead.
    private val _pendingSpaceRemoval = MutableStateFlow<String?>(null)
    val pendingSpaceRemoval: StateFlow<String?> = _pendingSpaceRemoval.asStateFlow()

    fun requestSpaceRemoval(spacePageId: String) {
        _pendingSpaceRemoval.value = spacePageId
    }

    fun cancelSpaceRemoval() {
        _pendingSpaceRemoval.value = null
    }

    fun navigateTo(screen: LauncherScreen) {
        _currentScreen.value = screen
    }

    fun openFavoritePicker(slotIndex: Int) {
        _favoritePickerSlotIndex.value = slotIndex
    }

    fun dismissFavoritePicker() {
        _favoritePickerSlotIndex.value = null
    }

    /**
     * PURE's single global "return to quiet" command (LOCKED, ORDER 08 Section 8).
     *
     * Android Home always means: close every transient PURE overlay (App Drawer, Search,
     * Settings, Favorite Picker) AND return the Home page pager to CALM — in one atomic call,
     * not a set of special cases scattered across callers. Called by Android Home
     * (MainActivity.onNewIntent), Back-to-Home, and every overlay's dismiss action.
     */
    fun resetToHome() {
        _currentScreen.value = LauncherScreen.HOME
        _favoritePickerSlotIndex.value = null
        _pendingSpaceRemoval.value = null
        _homeResetSignal.value += 1
    }
}
