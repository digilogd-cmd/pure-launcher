package com.pure.launcher.main

import com.pure.launcher.ui.main.LauncherScreen
import com.pure.launcher.ui.main.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of MainViewModel's single "return to quiet" reset path
 * (ORDER 08 Phase 0.2). No Android framework dependency — MainViewModel is a plain
 * ViewModel, so this runs as a pure JVM test against the real production class.
 */
class MainViewModelTest {

    // H. Home reset target -> CALM, from every transient state at once.
    @Test
    fun testResetToHomeClearsEveryTransientStateAtOnce() {
        val viewModel = MainViewModel()

        viewModel.navigateTo(LauncherScreen.SETTINGS)
        viewModel.openFavoritePicker(2)
        assertEquals(LauncherScreen.SETTINGS, viewModel.currentScreen.value)
        assertEquals(2, viewModel.favoritePickerSlotIndex.value)

        viewModel.resetToHome()

        assertEquals(LauncherScreen.HOME, viewModel.currentScreen.value)
        assertNull(viewModel.favoritePickerSlotIndex.value)
    }

    @Test
    fun testResetToHomeSignalFiresOnEveryCallIncludingWhenAlreadyHome() {
        val viewModel = MainViewModel()
        val initialSignal = viewModel.homeResetSignal.value

        // Already on HOME with nothing open — resetToHome() must still bump the signal so the
        // Home page pager reliably snaps back to CALM (e.g. pressing Android Home while already
        // sitting on a SPACE page, where currentScreen never changes value).
        viewModel.resetToHome()
        assertEquals(initialSignal + 1, viewModel.homeResetSignal.value)

        viewModel.resetToHome()
        assertEquals(initialSignal + 2, viewModel.homeResetSignal.value)
    }

    @Test
    fun testFavoritePickerOpenAndDismiss() {
        val viewModel = MainViewModel()
        assertNull(viewModel.favoritePickerSlotIndex.value)

        viewModel.openFavoritePicker(0)
        assertEquals(0, viewModel.favoritePickerSlotIndex.value)

        viewModel.dismissFavoritePicker()
        assertNull(viewModel.favoritePickerSlotIndex.value)
    }

    @Test
    fun testNavigateToDoesNotAffectFavoritePicker() {
        val viewModel = MainViewModel()
        viewModel.openFavoritePicker(1)
        viewModel.navigateTo(LauncherScreen.APPS)

        // Regular screen navigation (Drawer/Search/Settings) is independent of the Favorite
        // Picker's own state — only resetToHome() clears both together.
        assertEquals(LauncherScreen.APPS, viewModel.currentScreen.value)
        assertEquals(1, viewModel.favoritePickerSlotIndex.value)
        assertTrue(viewModel.favoritePickerSlotIndex.value != null)
    }
}
