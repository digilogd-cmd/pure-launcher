package com.pure.launcher.settings

import com.pure.launcher.data.model.HomePageConfiguration
import com.pure.launcher.designsystem.PureHomeSize
import com.pure.launcher.designsystem.PureThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Direct production test of PureSettingsRepository's persistence/parsing logic.
 *
 * PureSettingsRepository itself requires an Android Context (DataStore), so its Flow wiring
 * is not exercised on the plain JVM here. What IS exercised, directly against production code
 * (ORDER 08 improvement — this file previously reimplemented theme-mode resolution locally
 * instead of calling it): the exact parsing functions the repository's `.map { }` blocks call
 * for every persisted field — PureThemeMode.fromString, PureHomeSize.fromString, and
 * HomePageConfiguration.fromPersisted. A regression in any of these would fail here without
 * needing Robolectric or an instrumented test.
 */
class SettingsRepositoryTest {

    @Test
    fun testDefaultSettings() {
        assertEquals(PureThemeMode.SYSTEM, PureThemeMode.fromString(null))
        assertEquals(PureHomeSize.MEDIUM, PureHomeSize.DEFAULT)
        assertEquals(HomePageConfiguration.DEFAULT, HomePageConfiguration.fromPersisted(null, null))
    }

    @Test
    fun testThemeModeResolution() {
        assertEquals(PureThemeMode.SYSTEM, PureThemeMode.fromString(null))
        assertEquals(PureThemeMode.SYSTEM, PureThemeMode.fromString("SYSTEM"))
        assertEquals(PureThemeMode.LIGHT, PureThemeMode.fromString("LIGHT"))
        assertEquals(PureThemeMode.DARK, PureThemeMode.fromString("DARK"))
        assertEquals(PureThemeMode.SYSTEM, PureThemeMode.fromString("unknown"))
    }

    @Test
    fun testHomeSizeResolution() {
        assertEquals(PureHomeSize.MEDIUM, PureHomeSize.fromString(null))
        assertEquals(PureHomeSize.SMALL, PureHomeSize.fromString("SMALL"))
        assertEquals(PureHomeSize.MEDIUM, PureHomeSize.fromString("MEDIUM"))
        assertEquals(PureHomeSize.LARGE, PureHomeSize.fromString("LARGE"))
    }

    @Test
    fun testPageConfigurationResolution() {
        // Mirrors exactly what PureSettingsRepository.pageConfiguration's map{} block does
        // with the two raw DataStore string fields.
        assertEquals(
            HomePageConfiguration.DEFAULT,
            HomePageConfiguration.fromPersisted(rawLeft = null, rawRight = null)
        )
        assertEquals(
            listOf("space_a"),
            HomePageConfiguration.fromPersisted(rawLeft = null, rawRight = "space_a")
                .let { listOfNotNull(it.rightSpaceId) }
        )
    }
}
