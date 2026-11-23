package com.pure.launcher.widget

import com.pure.launcher.data.widget.WidgetResizeLogic
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Direct production test of WidgetResizeLogic (ORDER 09C Section 34; reworked for freeform
 * drag-resize clamping post-ORDER-10 -- no more discrete presets, just continuous min/max
 * bounds per axis, gated by the provider's declared resizeMode).
 */
class WidgetResizeLogicTest {

    @Test
    fun testClampWidthWithinBoundsIsUnchanged() {
        val result = WidgetResizeLogic.clampWidthDp(
            desiredWidthDp = 200,
            minWidthDp = 40,
            maxWidthDp = 400,
            resizeMode = WidgetResizeLogic.RESIZE_BOTH
        )
        assertEquals(200, result)
    }

    @Test
    fun testClampWidthBelowMinimumIsRaisedToMinimum() {
        val result = WidgetResizeLogic.clampWidthDp(
            desiredWidthDp = 10,
            minWidthDp = 40,
            maxWidthDp = null,
            resizeMode = WidgetResizeLogic.RESIZE_BOTH
        )
        assertEquals(40, result)
    }

    @Test
    fun testClampWidthAboveMaximumIsLoweredToMaximum() {
        val result = WidgetResizeLogic.clampWidthDp(
            desiredWidthDp = 900,
            minWidthDp = 40,
            maxWidthDp = 500,
            resizeMode = WidgetResizeLogic.RESIZE_BOTH
        )
        assertEquals(500, result)
    }

    @Test
    fun testClampWidthWithNoMaximumIsUnbounded() {
        val result = WidgetResizeLogic.clampWidthDp(
            desiredWidthDp = 10_000,
            minWidthDp = 40,
            maxWidthDp = null,
            resizeMode = WidgetResizeLogic.RESIZE_BOTH
        )
        assertEquals(10_000, result)
    }

    // A provider that doesn't declare RESIZE_HORIZONTAL support is pinned to its minimum width
    // regardless of what the user drags to -- one honest size, not a fake follow-the-finger.
    @Test
    fun testClampWidthPinnedToMinimumWhenProviderDoesNotSupportHorizontalResize() {
        val result = WidgetResizeLogic.clampWidthDp(
            desiredWidthDp = 500,
            minWidthDp = 120,
            maxWidthDp = null,
            resizeMode = WidgetResizeLogic.RESIZE_VERTICAL // no RESIZE_HORIZONTAL bit
        )
        assertEquals(120, result)
    }

    @Test
    fun testClampHeightPinnedToMinimumWhenProviderDoesNotSupportVerticalResize() {
        val result = WidgetResizeLogic.clampHeightDp(
            desiredHeightDp = 900,
            minHeightDp = 80,
            maxHeightDp = null,
            resizeMode = WidgetResizeLogic.RESIZE_HORIZONTAL // no RESIZE_VERTICAL bit
        )
        assertEquals(80, result)
    }

    @Test
    fun testClampHeightWithinBoundsIsUnchanged() {
        val result = WidgetResizeLogic.clampHeightDp(
            desiredHeightDp = 300,
            minHeightDp = 40,
            maxHeightDp = 600,
            resizeMode = WidgetResizeLogic.RESIZE_BOTH
        )
        assertEquals(300, result)
    }

    @Test
    fun testResizeNoneAlsoPinsBothAxesToMinimum() {
        val width = WidgetResizeLogic.clampWidthDp(500, 100, null, WidgetResizeLogic.RESIZE_NONE)
        val height = WidgetResizeLogic.clampHeightDp(500, 60, null, WidgetResizeLogic.RESIZE_NONE)
        assertEquals(100, width)
        assertEquals(60, height)
    }

    // A nonsensical minimum (<= 0) still yields a usable, positive size when the axis is pinned
    // to its minimum (unsupported resize direction).
    @Test
    fun testNonPositiveMinimumCoercesToAtLeastOneDpWhenPinned() {
        val width = WidgetResizeLogic.clampWidthDp(50, 0, null, WidgetResizeLogic.RESIZE_VERTICAL)
        assertEquals(1, width)
    }

    // When the axis IS resizable, a nonsensical minimum still lets the drag follow the finger
    // (lower bound floors at 1dp, not 0 or negative) rather than clamping everything to 1dp.
    @Test
    fun testNonPositiveMinimumStillAllowsFreeDragWhenAxisIsResizable() {
        val width = WidgetResizeLogic.clampWidthDp(50, 0, null, WidgetResizeLogic.RESIZE_HORIZONTAL)
        assertEquals(50, width)
    }

    // A maximum declared smaller than the minimum never produces an invalid (max < min) range.
    @Test
    fun testMaximumSmallerThanMinimumIsCoercedUpToMinimum() {
        val result = WidgetResizeLogic.clampWidthDp(
            desiredWidthDp = 1000,
            minWidthDp = 200,
            maxWidthDp = 50,
            resizeMode = WidgetResizeLogic.RESIZE_BOTH
        )
        assertEquals(200, result)
    }
}
