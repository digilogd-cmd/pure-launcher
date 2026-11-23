package com.pure.launcher.widget

import com.pure.launcher.data.model.SpaceWidgetPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of SpaceWidgetPlacement (ORDER 09A; freeform x/y/width/height fields
 * post-ORDER-10 reversal of the "one widget per SPACE, preset sizes only" 1.0 lock).
 */
class SpaceWidgetPlacementTest {

    @Test
    fun testSerializeRoundTrip() {
        val placement = SpaceWidgetPlacement(
            appWidgetId = 42,
            spacePageId = "space_abc",
            providerPackageName = "com.google.android.calendar",
            providerClassName = "com.android.calendar.widget.CalendarAppWidgetProvider",
            x = 0.1f,
            y = 0.2f,
            width = 0.6f,
            height = 0.3f
        )
        val serialized = SpaceWidgetPlacement.serialize(placement)
        assertEquals(
            "42|com.google.android.calendar|com.android.calendar.widget.CalendarAppWidgetProvider|0.1|0.2|0.6|0.3",
            serialized
        )

        val restored = SpaceWidgetPlacement.deserialize("space_abc", serialized)
        assertEquals(placement, restored)
    }

    @Test
    fun testSerializeV2RoundTripIncludesSpacePageId() {
        val placement = SpaceWidgetPlacement(
            appWidgetId = 42,
            spacePageId = "space_abc",
            providerPackageName = "com.example",
            providerClassName = "Widget",
            x = 0f,
            y = 0.5f,
            width = 1f,
            height = 0.25f
        )
        val serialized = SpaceWidgetPlacement.serializeV2(placement)
        val restored = SpaceWidgetPlacement.deserializeV2(serialized)
        assertEquals(placement, restored)
    }

    @Test
    fun testDeserializeV2HandlesMalformedDataSafely() {
        assertNull(SpaceWidgetPlacement.deserializeV2(null))
        assertNull(SpaceWidgetPlacement.deserializeV2(""))
        assertNull(SpaceWidgetPlacement.deserializeV2("no-pipe-at-all"))
    }

    // F. malformed persisted placement fails safely
    @Test
    fun testDeserializeHandlesMalformedDataSafely() {
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", null))
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", ""))
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "   "))
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "not-enough-parts"))
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "abc|com.example|Provider")) // non-numeric id
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "0|com.example|Provider")) // non-positive id
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "-5|com.example|Provider"))
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "5||Provider")) // blank package
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "5|com.example|")) // blank class
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "5|com.example|Provider|extra|parts|here|nope|way-too-many")) // too many parts
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "5|com.example|Provider|0.1|0.2|0|0.3")) // zero width
        assertNull(SpaceWidgetPlacement.deserialize("space_abc", "5|com.example|Provider|0.1|0.2|0.3|not-a-float")) // non-numeric height
    }

    @Test
    fun testDeserializeAssignsGivenSpacePageId() {
        val restored = SpaceWidgetPlacement.deserialize("space_xyz", "7|com.example.app|com.example.app.MyWidget|0|0|1|1")
        assertEquals("space_xyz", restored?.spacePageId)
        assertEquals(7, restored?.appWidgetId)
    }

    // Pre-freeform 3-part data (no size field at all) migrates to a full-page rect — the old
    // unsized rendering already filled the maximum safe SPACE region.
    @Test
    fun testLegacyThreePartDataMigratesToFullRect() {
        val restored = SpaceWidgetPlacement.deserialize("space_abc", "9|com.google.android.deskclock|com.android.alarmclock.AnalogAppWidgetProvider")
        assertEquals(0f, restored?.x)
        assertEquals(0f, restored?.y)
        assertEquals(1f, restored?.width)
        assertEquals(1f, restored?.height)
    }

    // ORDER 09C legacy preset data (4 parts: id|pkg|cls|PRESET_NAME) migrates to the same
    // full-width, preset-height rect it used to render as -- zero visual change on upgrade.
    @Test
    fun testLegacyFourPartPresetDataMigratesToMatchingHeightFraction() {
        val full = SpaceWidgetPlacement.deserialize("space_abc", "9|com.example|Provider|FULL")
        assertEquals(1f, full?.height)
        val large = SpaceWidgetPlacement.deserialize("space_abc", "9|com.example|Provider|LARGE")
        assertEquals(0.775f, large?.height)
        val medium = SpaceWidgetPlacement.deserialize("space_abc", "9|com.example|Provider|MEDIUM")
        assertEquals(0.625f, medium?.height)
        val compact = SpaceWidgetPlacement.deserialize("space_abc", "9|com.example|Provider|COMPACT")
        assertEquals(0.475f, compact?.height)
        // All legacy presets were always full-width, top-aligned.
        assertEquals(0f, full?.x)
        assertEquals(1f, full?.width)
    }

    @Test
    fun testUnknownLegacyPresetTokenFallsBackToFull() {
        val restored = SpaceWidgetPlacement.deserialize("space_abc", "9|com.example|Provider|NOT_A_REAL_SIZE")
        assertEquals(1f, restored?.height)
    }

    @Test
    fun testNegativeOrOutOfRangeFreeformValuesStillDeserialize() {
        // Defensive read: this class stores whatever it's given; clamping to valid bounds is the
        // ViewModel/gesture layer's responsibility, not the model's, so out-of-range persisted
        // data (e.g. from a future bug) must not be silently discarded on read.
        val restored = SpaceWidgetPlacement.deserialize("space_abc", "9|com.example|Provider|-0.5|1.5|2.0|0.9")
        assertTrue(restored != null)
        assertEquals(-0.5f, restored?.x)
        assertEquals(1.5f, restored?.y)
    }
}
