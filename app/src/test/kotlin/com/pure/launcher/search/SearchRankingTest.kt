package com.pure.launcher.search

import com.pure.launcher.data.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of SearchRanker.
 * Tests explainable ranking, single-character Latin noise elimination,
 * and Korean Choseong ranking directly against production code.
 */
class SearchRankingTest {

    private fun createApp(label: String, pkg: String = "com.test." + label.lowercase().replace(" ", "")): InstalledApp {
        return InstalledApp(
            packageName = pkg,
            activityName = "MainActivity",
            label = label
        )
    }

    @Test
    fun testSingleCharacterLatinExplainability_ExcludesTrailingSubstring() {
        val apps = listOf(
            createApp("YouTube Music"),
            createApp("Calendar"),
            createApp("Camera"),
            createApp("Chrome"),
            createApp("Clock"),
            createApp("Contacts")
        )

        // Query 'c': PURE Search Principle: SEARCH RESULTS SHOULD BE EXPLAINABLE BY WHAT THE USER CAN SEE.
        // YT Music contains 'c' at the end of "Music", but neither the label nor words start with 'c'.
        val ranked = SearchRanker.rankApps(apps, "c")

        // Must NOT contain YouTube Music merely by trailing substring
        assertFalse("YouTube Music should not match query 'c'", ranked.any { it.label == "YouTube Music" })

        // Must contain apps starting with 'C'
        assertTrue("Camera should match", ranked.any { it.label == "Camera" })
        assertTrue("Chrome should match", ranked.any { it.label == "Chrome" })
        assertTrue("Clock should match", ranked.any { it.label == "Clock" })
        assertTrue("Contacts should match", ranked.any { it.label == "Contacts" })
        assertTrue("Calendar should match", ranked.any { it.label == "Calendar" })
    }

    @Test
    fun testTwoCharacterLatinQuery_AllowsSubstring() {
        val apps = listOf(
            createApp("Pocket Casts"),
            createApp("Camera"),
            createApp("Calculator")
        )

        // Query 'ca': length >= 2 allows substring matches like "Pocket Casts" (contains 'ca')
        val ranked = SearchRanker.rankApps(apps, "ca")

        // Camera and Calculator (prefix) should rank before Pocket Casts (word prefix / substring)
        assertTrue(ranked.any { it.label == "Camera" })
        assertTrue(ranked.any { it.label == "Calculator" })
        assertTrue(ranked.any { it.label == "Pocket Casts" })
    }

    @Test
    fun testExactMatchRanksFirst() {
        val apps = listOf(
            createApp("Camera Pro"),
            createApp("Camera"),
            createApp("Action Camera")
        )

        val ranked = SearchRanker.rankApps(apps, "camera")
        assertEquals("Camera", ranked[0].label)
        assertEquals("Camera Pro", ranked[1].label)
        assertEquals("Action Camera", ranked[2].label)
    }

    @Test
    fun testWordPrefixRanksAheadOfSubstring() {
        val apps = listOf(
            createApp("YouTube Music"),
            createApp("Acoustic Music"),
            createApp("Amusic")
        )

        val ranked = SearchRanker.rankApps(apps, "music")
        assertEquals("YouTube Music", ranked[0].label)
        assertEquals("Acoustic Music", ranked[1].label)
        assertEquals("Amusic", ranked[2].label)
    }

    @Test
    fun testKoreanChoseongRankingPreserved() {
        val apps = listOf(
            createApp("카카오톡"),
            createApp("네이버"),
            createApp("토스")
        )

        val rankedK = SearchRanker.rankApps(apps, "ㅋ")
        assertTrue(rankedK.any { it.label == "카카오톡" })
        assertEquals("카카오톡", rankedK[0].label)

        val rankedT = SearchRanker.rankApps(apps, "ㅌ")
        assertTrue(rankedT.any { it.label == "토스" })
        assertEquals("토스", rankedT[0].label)
    }
}
