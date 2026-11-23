package com.pure.launcher.home

import com.pure.launcher.data.model.HomePage
import com.pure.launcher.data.model.HomePageConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of HomePageConfiguration (ORDER 08 Page architecture).
 * Exercises the real domain model — no logic is duplicated here.
 */
class HomePageConfigurationTest {

    // A. Default configuration -> CALM only
    @Test
    fun testDefaultConfigurationIsCalmOnly() {
        val config = HomePageConfiguration.DEFAULT
        assertEquals(listOf(HomePage.Calm), config.pages)
        assertEquals(1, config.totalPageCount)
        assertTrue(config.canAddPage())
    }

    // B. Add first SPACE -> CALM + SPACE ("CALM -> SPACE")
    @Test
    fun testAddFirstSpaceProducesCalmThenSpace() {
        val config = HomePageConfiguration.DEFAULT.addSpace("space_right")
        assertEquals(listOf(HomePage.Calm, HomePage.Space("space_right")), config.pages)
        assertEquals(2, config.totalPageCount)
    }

    // C. Add second SPACE -> canonical "SPACE <- CALM -> SPACE"
    @Test
    fun testAddSecondSpaceProducesCanonicalLayout() {
        val config = HomePageConfiguration.DEFAULT
            .addSpace("space_right")
            .addSpace("space_left")
        assertEquals(
            listOf(HomePage.Space("space_left"), HomePage.Calm, HomePage.Space("space_right")),
            config.pages
        )
        assertEquals(3, config.totalPageCount)
        assertEquals(1, config.calmIndex)
    }

    // D. Attempt a fourth total page -> rejected
    @Test
    fun testFourthPageIsRejected() {
        val full = HomePageConfiguration.DEFAULT.addSpace("a").addSpace("b")
        assertFalse(full.canAddPage())

        val unchanged = full.addSpace("c")
        assertEquals(full, unchanged)
        assertEquals(3, unchanged.totalPageCount)
    }

    // E. CALM deletion -> rejected
    @Test
    fun testCalmCannotBeRemoved() {
        val config = HomePageConfiguration.DEFAULT.addSpace("a").addSpace("b")
        val afterAttempt = config.removePage(HomePage.Calm)
        assertEquals(config, afterAttempt)
        assertTrue(afterAttempt.pages.contains(HomePage.Calm))
    }

    // F. SPACE deletion -> succeeds
    @Test
    fun testSpaceCanBeRemoved() {
        val config = HomePageConfiguration.DEFAULT.addSpace("only_space")
        val afterRemoval = config.removePage(HomePage.Space("only_space"))
        assertEquals(HomePageConfiguration.DEFAULT, afterRemoval)
    }

    // F (continued). Removing the left SPACE of a two-SPACE config normalizes the
    // remaining single SPACE back onto the canonical right slot.
    @Test
    fun testRemovingLeftSpaceNormalizesRemainingSpaceToRight() {
        val twoSpaces = HomePageConfiguration.DEFAULT.addSpace("right").addSpace("left")
        val afterRemoval = twoSpaces.removeSpace("left")
        assertEquals(listOf(HomePage.Calm, HomePage.Space("right")), afterRemoval.pages)
        assertEquals(null, afterRemoval.leftSpaceId)
        assertEquals("right", afterRemoval.rightSpaceId)
    }

    // G. SPACE stable ID survives serialization/deserialization
    @Test
    fun testSpaceIdSurvivesPersistenceRoundTrip() {
        val id = HomePageConfiguration.newSpaceId()
        val config = HomePageConfiguration.DEFAULT.addSpace(id)

        // Simulate persisting to and reading back from DataStore raw string fields.
        val restored = HomePageConfiguration.fromPersisted(rawLeft = config.leftSpaceId, rawRight = config.rightSpaceId)

        assertEquals(config, restored)
        assertEquals(id, restored.rightSpaceId)
    }

    @Test
    fun testStableSpaceIdsAreUnique() {
        val id1 = HomePageConfiguration.newSpaceId()
        val id2 = HomePageConfiguration.newSpaceId()
        assertFalse(id1 == id2)
    }

    // I. Page configuration persistence parsing
    @Test
    fun testFromPersistedHandlesNullsAndBlanks() {
        assertEquals(HomePageConfiguration.DEFAULT, HomePageConfiguration.fromPersisted(null, null))
        assertEquals(HomePageConfiguration.DEFAULT, HomePageConfiguration.fromPersisted("", "   "))
    }

    @Test
    fun testFromPersistedReconstructsTwoSpaceLayout() {
        val restored = HomePageConfiguration.fromPersisted(rawLeft = "space_l", rawRight = "space_r")
        assertEquals(
            listOf(HomePage.Space("space_l"), HomePage.Calm, HomePage.Space("space_r")),
            restored.pages
        )
    }

    @Test
    fun testFromPersistedNormalizesLoneLeftSpaceOntoRight() {
        // A left-only persisted state should never occur through normal use, but must be
        // handled safely rather than producing an invalid/unreachable layout.
        val restored = HomePageConfiguration.fromPersisted(rawLeft = "orphaned_left", rawRight = null)
        assertEquals(listOf(HomePage.Calm, HomePage.Space("orphaned_left")), restored.pages)
    }

    // J. Malformed persisted page configuration -> safe CALM fallback
    @Test
    fun testFromPersistedFallsBackToCalmOnlyWhenBothSlotsMatch() {
        // Both slots pointing at the same id could never happen through addSpace()/removeSpace();
        // treat it as corruption and recover to the always-safe CALM-only state rather than
        // risking a duplicate-key crash in the Home pager.
        val restored = HomePageConfiguration.fromPersisted(rawLeft = "dup_id", rawRight = "dup_id")
        assertEquals(HomePageConfiguration.DEFAULT, restored)
    }
}
