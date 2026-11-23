package com.pure.launcher.widget

import com.pure.launcher.data.model.HomePageConfiguration
import com.pure.launcher.data.model.PendingWidgetAdd
import com.pure.launcher.data.model.SpaceWidgetPlacement
import com.pure.launcher.data.widget.SpaceWidgetReconciler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of SpaceWidgetReconciler — the pure decision core of ORDER 09A's
 * widget lifecycle, reworked for multi-widget-per-SPACE freeform placement (placements are now
 * `Map<spacePageId, List<SpaceWidgetPlacement>>`, not `Map<spacePageId, SpaceWidgetPlacement>`).
 * No production logic is duplicated here; every assertion calls the real
 * [SpaceWidgetReconciler] functions.
 */
class SpaceWidgetReconcilerTest {

    private fun placement(
        spaceId: String,
        widgetId: Int,
        pkg: String = "com.example.app",
        cls: String = "Widget",
        x: Float = 0f,
        y: Float = 0f,
        width: Float = 1f,
        height: Float = 0.3f
    ) = SpaceWidgetPlacement(widgetId, spaceId, pkg, cls, x, y, width, height)

    @Test
    fun testPlacementBelongsToStableSpacePageId() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1)), "space_right" to listOf(placement("space_right", 2)))
        assertEquals(1, SpaceWidgetReconciler.widgetsForSpace(placements, "space_left").single().appWidgetId)
        assertEquals(2, SpaceWidgetReconciler.widgetsForSpace(placements, "space_right").single().appWidgetId)
        assertTrue(SpaceWidgetReconciler.widgetsForSpace(placements, "space_nonexistent").isEmpty())
    }

    // A page may now hold several widgets: commit() appends rather than overwriting.
    @Test
    fun testCommitAppendsAnotherWidgetToTheSameSpace() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1)))
        val pending = PendingWidgetAdd(2, "space_left", "com.example.new", "NewWidget", null, null)
        val rect = SpaceWidgetPlacement.Rect(0f, 0.3f, 1f, 0.3f)
        val updated = SpaceWidgetReconciler.commit(placements, pending, rect)

        assertEquals(2, updated["space_left"]?.size)
        assertEquals(setOf(1, 2), updated["space_left"]?.map { it.appWidgetId }?.toSet())
    }

    @Test
    fun testCommitOnASeparateSpaceLeavesTheOtherSpaceUntouched() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1)), "space_right" to listOf(placement("space_right", 2)))
        val pending = PendingWidgetAdd(99, "space_left", "com.example.new", "NewWidget", null, null)
        val rect = SpaceWidgetPlacement.Rect(0f, 0.3f, 1f, 0.3f)
        val updated = SpaceWidgetReconciler.commit(placements, pending, rect)

        assertEquals(2, updated["space_left"]?.size) // widget 1 + new widget 99
        assertEquals(listOf(2), updated["space_right"]?.map { it.appWidgetId })
    }

    @Test
    fun testCanAddWidgetRespectsMaxWidgetsPerSpace() {
        val full = (1..SpaceWidgetReconciler.MAX_WIDGETS_PER_SPACE).map { placement("space_a", it) }
        val placements = mapOf("space_a" to full)
        assertFalse(SpaceWidgetReconciler.canAddWidget(placements, "space_a"))

        val notFull = full.dropLast(1)
        assertTrue(SpaceWidgetReconciler.canAddWidget(mapOf("space_a" to notFull), "space_a"))
        assertTrue(SpaceWidgetReconciler.canAddWidget(emptyMap(), "space_b"))
    }

    // C. same widget cannot accidentally attach to both pages, or twice to the same page
    @Test
    fun testNoDuplicateWidgetIdsAcrossOrWithinSpaces() {
        val valid = mapOf("space_left" to listOf(placement("space_left", 1)), "space_right" to listOf(placement("space_right", 2)))
        assertTrue(SpaceWidgetReconciler.hasNoDuplicateWidgetIds(valid))

        val corruptedAcrossSpaces = mapOf("space_left" to listOf(placement("space_left", 1)), "space_right" to listOf(placement("space_right", 1)))
        assertFalse(SpaceWidgetReconciler.hasNoDuplicateWidgetIds(corruptedAcrossSpaces))

        val corruptedWithinSpace = mapOf("space_left" to listOf(placement("space_left", 1), placement("space_left", 1)))
        assertFalse(SpaceWidgetReconciler.hasNoDuplicateWidgetIds(corruptedWithinSpace))
    }

    // D. remove widget removes only that placement, leaving siblings on the same page intact
    @Test
    fun testWithPlacementRemoved() {
        val placements = mapOf(
            "space_left" to listOf(placement("space_left", 1), placement("space_left", 2)),
            "space_right" to listOf(placement("space_right", 3))
        )
        val afterRemoval = SpaceWidgetReconciler.withPlacementRemoved(placements, 1)
        assertEquals(listOf(2), afterRemoval["space_left"]?.map { it.appWidgetId })
        assertEquals(listOf(3), afterRemoval["space_right"]?.map { it.appWidgetId })
    }

    @Test
    fun testWithPlacementRemovedDropsTheSpaceKeyEntirelyOnceEmpty() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1)))
        val afterRemoval = SpaceWidgetReconciler.withPlacementRemoved(placements, 1)
        assertFalse(afterRemoval.containsKey("space_left"))
    }

    @Test
    fun testWidgetById() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1), placement("space_left", 2)))
        assertEquals("space_left", SpaceWidgetReconciler.widgetById(placements, 2)?.spacePageId)
        assertNull(SpaceWidgetReconciler.widgetById(placements, 999))
    }

    @Test
    fun testUpdatePlacementMovesAWidgetWithinItsOwnSpaceWithoutDuplicating() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1, x = 0f, y = 0f)))
        val moved = placement("space_left", 1, x = 0.2f, y = 0.4f)
        val updated = SpaceWidgetReconciler.updatePlacement(placements, moved)

        assertEquals(1, updated["space_left"]?.size)
        assertEquals(0.2f, updated["space_left"]?.single()?.x)
        assertEquals(0.4f, updated["space_left"]?.single()?.y)
    }

    // E. delete SPACE identifies associated widgets cleanup (multiple widgets, not just one)
    @Test
    fun testDeleteSpaceIdentifiesAllAssociatedWidgets() {
        val placements = mapOf("space_left" to listOf(placement("space_left", 1), placement("space_left", 2)))
        val widgets = SpaceWidgetReconciler.widgetsForSpace(placements, "space_left")
        assertEquals(setOf(1, 2), widgets.map { it.appWidgetId }.toSet())

        val widgetLessSpace = "space_right"
        assertTrue(SpaceWidgetReconciler.widgetsForSpace(placements, widgetLessSpace).isEmpty())
    }

    // F. malformed persisted placement fails safely -- covered directly against
    // SpaceWidgetPlacement.deserialize in SpaceWidgetPlacementTest.

    // G. provider mismatch does not resolve to another widget
    @Test
    fun testProviderMismatchDetection() {
        val p = placement("space_left", 1, "com.google.android.calendar", "CalendarAppWidgetProvider")
        assertTrue(SpaceWidgetReconciler.providerMatches(p, "com.google.android.calendar", "CalendarAppWidgetProvider"))
        assertFalse(SpaceWidgetReconciler.providerMatches(p, "com.google.android.calendar", "MonthViewWidgetProvider"))
        assertFalse(SpaceWidgetReconciler.providerMatches(p, "com.different.app", "CalendarAppWidgetProvider"))
        assertFalse(SpaceWidgetReconciler.providerMatches(p, null, null))
    }

    @Test
    fun testStalePlacementsDetectsUninstalledOrChangedProviderAcrossMultipleWidgetsOnOnePage() {
        val stillInstalled = placement("space_a", 1, "com.example.a", "WidgetA")
        val uninstalled = placement("space_a", 2, "com.example.b", "WidgetB")
        val providerChanged = placement("space_c", 3, "com.example.c", "WidgetC")
        val placements = mapOf(
            "space_a" to listOf(stillInstalled, uninstalled),
            "space_c" to listOf(providerChanged)
        )

        val stale = SpaceWidgetReconciler.stalePlacements(placements) { appWidgetId ->
            when (appWidgetId) {
                1 -> "com.example.a" to "WidgetA" // unchanged, still valid
                2 -> null // provider info gone entirely (app uninstalled)
                3 -> "com.example.c" to "WidgetC_Renamed" // id reused / class renamed
                else -> null
            }
        }

        assertEquals(setOf(2, 3), stale.map { it.appWidgetId }.toSet())
    }

    @Test
    fun testOrphanHostIdsFindsIdsWithNoPlacement() {
        val placements = mapOf("space_a" to listOf(placement("space_a", 10)))
        val hostIds = setOf(10, 11, 12)
        assertEquals(setOf(11, 12), SpaceWidgetReconciler.orphanHostIds(hostIds, placements))
    }

    @Test
    fun testOrphanHostIdsEmptyWhenAllAccountedForAcrossMultipleWidgetsPerPage() {
        val placements = mapOf("space_a" to listOf(placement("space_a", 10), placement("space_a", 11)))
        assertTrue(SpaceWidgetReconciler.orphanHostIds(setOf(10, 11), placements).isEmpty())
    }

    // H. page normalization does not migrate widget ownership
    @Test
    fun testPageNormalizationNeverMigratesWidgetOwnership() {
        val leftId = "space_left_stable_id"
        val rightId = "space_right_stable_id"
        var pageConfig = HomePageConfiguration.DEFAULT.addSpace(rightId).addSpace(leftId)
        assertEquals(leftId, pageConfig.leftSpaceId)
        assertEquals(rightId, pageConfig.rightSpaceId)

        val placements = mapOf(
            leftId to listOf(placement(leftId, 1, "com.example.left", "LeftWidget")),
            rightId to listOf(placement(rightId, 2, "com.example.right", "RightWidget"))
        )

        // Remove the left SPACE: HomePageConfiguration normalizes rightId onto the "right" slot
        // (it already was), but the widget map is a completely separate structure keyed by the
        // SAME stable ids -- normalization must not have touched it at all.
        pageConfig = pageConfig.removeSpace(leftId)
        assertEquals(rightId, pageConfig.rightSpaceId)
        assertNull(pageConfig.leftSpaceId)

        // The remaining page's widget must still resolve correctly by its own stable id.
        assertEquals(2, SpaceWidgetReconciler.widgetsForSpace(placements, pageConfig.rightSpaceId!!).single().appWidgetId)
        // And the removed page's widget entry is still there in this (separate) map until the
        // caller explicitly calls withPlacementRemoved for it -- proving the two data
        // structures are independent and neither silently migrates the other's ownership.
        assertEquals(1, SpaceWidgetReconciler.widgetsForSpace(placements, leftId).single().appWidgetId)
    }

    // I. pending add remembers original targetSpacePageId
    @Test
    fun testPendingAddRemembersOriginalTarget() {
        val pending = PendingWidgetAdd(
            appWidgetId = 55,
            targetSpacePageId = "space_captured_at_start",
            providerPackageName = "com.example",
            providerClassName = "Widget",
            configurePackageName = null,
            configureClassName = null
        )

        // Simulate "the user later navigated elsewhere" -- an unrelated local variable changing
        // has no bearing on the already-created PendingWidgetAdd's own captured target.
        var whateverPageIsNowVisible = "space_totally_different"
        whateverPageIsNowVisible = "space_changed_again"

        assertEquals("space_captured_at_start", pending.targetSpacePageId)
        assertFalse(pending.targetSpacePageId == whateverPageIsNowVisible)
    }

    // J. cancel add results in no committed placement
    @Test
    fun testCancelNeverCommitsAPlacement() {
        val placements = mapOf("space_existing" to listOf(placement("space_existing", 1)))
        val pending = PendingWidgetAdd(77, "space_new", "com.example", "Widget", null, null)

        val afterCancel = SpaceWidgetReconciler.cancel(placements, pending)

        assertEquals(placements, afterCancel)
        assertFalse(afterCancel.containsKey("space_new"))
        assertTrue(SpaceWidgetReconciler.widgetsForSpace(afterCancel, "space_new").isEmpty())
    }

    @Test
    fun testCommitVsCancelProduceDifferentOutcomesForTheSamePending() {
        val placements = emptyMap<String, List<SpaceWidgetPlacement>>()
        val pending = PendingWidgetAdd(1, "space_x", "com.example", "Widget", null, null)
        val rect = SpaceWidgetPlacement.Rect(0f, 0f, 1f, 0.3f)

        val committed = SpaceWidgetReconciler.commit(placements, pending, rect)
        val cancelled = SpaceWidgetReconciler.cancel(placements, pending)

        assertTrue(committed.containsKey("space_x"))
        assertFalse(cancelled.containsKey("space_x"))
    }

    // K. default placement for a new widget stacks below existing ones, full width
    @Test
    fun testDefaultRectForNewWidgetStacksBelowExistingOnes() {
        val first = SpaceWidgetReconciler.defaultRectForNewWidget(emptyList())
        assertEquals(0f, first.x)
        assertEquals(0f, first.y)
        assertEquals(1f, first.width)

        val existing = listOf(placement("space_a", 1, x = 0f, y = 0f, width = 1f, height = 0.3f))
        val second = SpaceWidgetReconciler.defaultRectForNewWidget(existing)
        assertEquals(0.3f, second.y, 0.0001f)
        assertEquals(1f, second.width)
    }

    @Test
    fun testDefaultRectForNewWidgetCascadesOnceThePageIsFull() {
        val existing = listOf(placement("space_a", 1, x = 0f, y = 0f, width = 1f, height = 0.95f))
        val rect = SpaceWidgetReconciler.defaultRectForNewWidget(existing)
        // No room below 0.95 for another default-height widget -- must not silently produce a
        // rect that overflows the page (y + height must stay within [0,1]).
        assertTrue(rect.y + rect.height <= 1f + 0.0001f)
    }
}
