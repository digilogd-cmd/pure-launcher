package com.pure.launcher.data.widget

import com.pure.launcher.data.model.PendingWidgetAdd
import com.pure.launcher.data.model.SpaceWidgetPlacement

/**
 * PURE SPACE Widget reconciliation — pure, deterministic decision logic (ORDER 09A Section 30,
 * reworked for multi-widget-per-SPACE freeform placement).
 *
 * Every function here operates only on plain Kotlin data (maps/lists, [SpaceWidgetPlacement] /
 * [PendingWidgetAdd]) with zero Android framework dependency, so it runs as a normal JVM unit
 * test. Placements are keyed by spacePageId to a LIST (a page may now hold several widgets); the
 * actual Android platform calls (AppWidgetHost/AppWidgetManager) live in [PureWidgetHost] and
 * [com.pure.launcher.ui.home.space.SpaceWidgetViewModel], which call into these functions for the
 * actual decisions rather than inlining the logic.
 */
object SpaceWidgetReconciler {

    /** Soft cap on widgets per SPACE page — generous for the "a few pinned widgets" use case
     * while still bounding host/render cost. Not a product promise of "up to N", just a sanity
     * ceiling. */
    const val MAX_WIDGETS_PER_SPACE = 6

    private const val DEFAULT_WIDGET_HEIGHT = SpaceWidgetPlacement.DEFAULT_HEIGHT_FRACTION
    private const val CASCADE_STEP = 0.06f

    /** Invariant check: no two placements anywhere may reference the same underlying widget instance. */
    fun hasNoDuplicateWidgetIds(placements: Map<String, List<SpaceWidgetPlacement>>): Boolean {
        val ids = placements.values.flatten().map { it.appWidgetId }
        return ids.distinct().size == ids.size
    }

    fun widgetsForSpace(placements: Map<String, List<SpaceWidgetPlacement>>, spacePageId: String): List<SpaceWidgetPlacement> {
        return placements[spacePageId].orEmpty()
    }

    fun widgetById(placements: Map<String, List<SpaceWidgetPlacement>>, appWidgetId: Int): SpaceWidgetPlacement? {
        return placements.values.flatten().find { it.appWidgetId == appWidgetId }
    }

    fun canAddWidget(placements: Map<String, List<SpaceWidgetPlacement>>, spacePageId: String): Boolean {
        return widgetsForSpace(placements, spacePageId).size < MAX_WIDGETS_PER_SPACE
    }

    fun withPlacementRemoved(
        placements: Map<String, List<SpaceWidgetPlacement>>,
        appWidgetId: Int
    ): Map<String, List<SpaceWidgetPlacement>> {
        return placements
            .mapValues { (_, list) -> list.filterNot { it.appWidgetId == appWidgetId } }
            .filterValues { it.isNotEmpty() }
    }

    /** Removes [placement]'s existing entry (if any, it can only ever live on one page) and
     * appends/replaces it under its own [SpaceWidgetPlacement.spacePageId]. */
    private fun withPlacementUpserted(
        placements: Map<String, List<SpaceWidgetPlacement>>,
        placement: SpaceWidgetPlacement
    ): Map<String, List<SpaceWidgetPlacement>> {
        val withoutOldEntry = withPlacementRemoved(placements, placement.appWidgetId)
        val existingOnTarget = withoutOldEntry[placement.spacePageId].orEmpty()
        return withoutOldEntry + (placement.spacePageId to (existingOnTarget + placement))
    }

    fun updatePlacement(
        placements: Map<String, List<SpaceWidgetPlacement>>,
        updated: SpaceWidgetPlacement
    ): Map<String, List<SpaceWidgetPlacement>> {
        return withPlacementUpserted(placements, updated)
    }

    /**
     * Default rect for a newly added widget, given the widgets already on its target page.
     * Stacks new widgets top-to-bottom, full width, at [DEFAULT_WIDGET_HEIGHT] each — exactly
     * reproducing a clean vertical stack for the common "add a few widgets, done" case with zero
     * dragging required. Once the page is full top-to-bottom, cascades a fresh full-height widget
     * down-and-slightly-inset per existing widget so it is never placed invisibly underneath one.
     */
    fun defaultRectForNewWidget(existing: List<SpaceWidgetPlacement>): SpaceWidgetPlacement.Rect {
        val height = DEFAULT_WIDGET_HEIGHT
        val lowestBottom = existing.maxOfOrNull { (it.y + it.height).coerceIn(0f, 1f) } ?: 0f
        return if (lowestBottom + height <= 1f) {
            SpaceWidgetPlacement.Rect(x = 0f, y = lowestBottom, width = 1f, height = height)
        } else {
            val offset = (existing.size * CASCADE_STEP).coerceAtMost(1f - height)
            SpaceWidgetPlacement.Rect(x = 0f, y = offset, width = 1f, height = height)
        }
    }

    /** Commits a successfully-bound (and, if required, configured) pending add at [rect]. */
    fun commit(
        placements: Map<String, List<SpaceWidgetPlacement>>,
        pending: PendingWidgetAdd,
        rect: SpaceWidgetPlacement.Rect
    ): Map<String, List<SpaceWidgetPlacement>> {
        return withPlacementUpserted(
            placements,
            SpaceWidgetPlacement(
                appWidgetId = pending.appWidgetId,
                spacePageId = pending.targetSpacePageId,
                providerPackageName = pending.providerPackageName,
                providerClassName = pending.providerClassName,
                x = rect.x,
                y = rect.y,
                width = rect.width,
                height = rect.height
            )
        )
    }

    /**
     * Cancelling a pending add never writes a placement — this function exists so "cancel means
     * no commit" is something a test can assert against the real production path rather than
     * merely "the code doesn't call commit()", which is not directly observable otherwise.
     */
    fun cancel(
        placements: Map<String, List<SpaceWidgetPlacement>>,
        pending: PendingWidgetAdd
    ): Map<String, List<SpaceWidgetPlacement>> {
        return placements
    }

    fun providerMatches(placement: SpaceWidgetPlacement, actualPackageName: String?, actualClassName: String?): Boolean {
        return actualPackageName != null &&
            actualClassName != null &&
            actualPackageName == placement.providerPackageName &&
            actualClassName == placement.providerClassName
    }

    /**
     * Placements whose provider can no longer be resolved, or resolves to a different provider
     * than what was placed (package uninstalled, provider class removed/renamed, or an
     * appWidgetId somehow reused for a different provider). [currentProvider] is a caller-
     * supplied lookup (production: `AppWidgetManager.getAppWidgetInfo`) so this stays pure and
     * testable with a fake lookup.
     */
    fun stalePlacements(
        placements: Map<String, List<SpaceWidgetPlacement>>,
        currentProvider: (appWidgetId: Int) -> Pair<String, String>?
    ): List<SpaceWidgetPlacement> {
        return placements.values.flatten().filter { placement ->
            val actual = currentProvider(placement.appWidgetId)
            !providerMatches(placement, actual?.first, actual?.second)
        }
    }

    /** Host-allocated widget ids with no corresponding valid placement — safe to delete. */
    fun orphanHostIds(hostIds: Set<Int>, placements: Map<String, List<SpaceWidgetPlacement>>): Set<Int> {
        val validIds = placements.values.flatten().map { it.appWidgetId }.toSet()
        return hostIds - validIds
    }
}
