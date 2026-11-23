package com.pure.launcher.data.widget

/**
 * Pure, platform-free widget resize decision logic (ORDER 09C Section 6/34; reworked for
 * freeform drag-resize post-ORDER-10).
 *
 * Takes plain-integer provider metadata (mirroring how [com.pure.launcher.data.model.SpaceWidgetPlacement]
 * keeps platform identity as plain strings) rather than `android.appwidget.AppWidgetProviderInfo`
 * directly, so this is independently unit-testable without Robolectric. The caller (UI layer) is
 * responsible for extracting these primitives from the real provider info.
 *
 * [resizeMode] mirrors `AppWidgetProviderInfo`'s bit-flag constants: 0 = RESIZE_NONE,
 * 1 = RESIZE_HORIZONTAL, 2 = RESIZE_VERTICAL, 3 = RESIZE_BOTH.
 */
object WidgetResizeLogic {

    const val RESIZE_NONE = 0
    const val RESIZE_HORIZONTAL = 1
    const val RESIZE_VERTICAL = 2
    const val RESIZE_BOTH = 3

    /**
     * Clamps a freely-dragged width to what this provider can actually honor. An axis the
     * provider doesn't declare resize support for (per [resizeMode]) is pinned to its minimum —
     * the drag simply has no effect on that axis — rather than silently accepting an unsupported
     * size.
     */
    fun clampWidthDp(desiredWidthDp: Int, minWidthDp: Int, maxWidthDp: Int?, resizeMode: Int): Int {
        val lower = minWidthDp.coerceAtLeast(1)
        if (resizeMode and RESIZE_HORIZONTAL == 0) return lower
        val upper = maxWidthDp?.coerceAtLeast(lower) ?: Int.MAX_VALUE
        return desiredWidthDp.coerceIn(lower, upper)
    }

    /** Height counterpart of [clampWidthDp], gated by [RESIZE_VERTICAL] instead. */
    fun clampHeightDp(desiredHeightDp: Int, minHeightDp: Int, maxHeightDp: Int?, resizeMode: Int): Int {
        val lower = minHeightDp.coerceAtLeast(1)
        if (resizeMode and RESIZE_VERTICAL == 0) return lower
        val upper = maxHeightDp?.coerceAtLeast(lower) ?: Int.MAX_VALUE
        return desiredHeightDp.coerceIn(lower, upper)
    }
}
