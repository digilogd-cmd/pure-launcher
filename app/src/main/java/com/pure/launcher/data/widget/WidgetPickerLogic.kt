package com.pure.launcher.data.widget

import com.pure.launcher.data.model.WidgetAppGroup
import com.pure.launcher.data.model.WidgetCandidate
import com.pure.launcher.search.SearchNormalizer
import java.text.Collator
import java.util.Locale

/**
 * Either the app-grouped first-level view (empty query) or a flat list of matching widgets
 * (non-empty query) — see ORDER 09B Section 6: once the user has typed something, PURE flattens
 * straight to widget results instead of forcing an extra app-group tap.
 */
sealed class WidgetPickerResults {
    data class Grouped(val groups: List<WidgetAppGroup>) : WidgetPickerResults()
    data class Flat(val widgets: List<WidgetCandidate>) : WidgetPickerResults()
}

/**
 * Pure, platform-free widget picker grouping/search/sort logic (ORDER 09B Section 13/20).
 *
 * Zero Android framework dependency — every decision here (what counts as a duplicate, how
 * groups/results are ordered, what a query matches) is a plain function over [WidgetCandidate],
 * independently unit-testable without Robolectric. [SpaceWidgetViewModel]/`WidgetPickerScreen`
 * only resolve real [android.appwidget.AppWidgetProviderInfo]s into [WidgetCandidate]s and call
 * into this object — mirrors the existing [SpaceWidgetReconciler] split (platform calls in the
 * ViewModel, decisions here).
 */
object WidgetPickerLogic {

    /**
     * Single entry point: empty/blank query -> app-grouped view, non-blank query -> flat search
     * results. Keeping this decision here (rather than in the Composable) makes it directly
     * unit-testable (ORDER 09B Section 20 items J/K).
     */
    fun resultsFor(
        candidates: List<WidgetCandidate>,
        query: String,
        locale: Locale = Locale.getDefault()
    ): WidgetPickerResults {
        return if (query.isBlank()) {
            WidgetPickerResults.Grouped(group(candidates, locale))
        } else {
            WidgetPickerResults.Flat(search(candidates, query, locale))
        }
    }

    /**
     * Groups by provider package, sorted by localized app label; each group's widgets sorted by
     * localized widget label (ORDER 09B Section 8). De-duplicates by provider `ComponentName`
     * first (Section 9/20-L) so a platform-level duplicate entry can never produce two rows for
     * the same widget.
     */
    fun group(candidates: List<WidgetCandidate>, locale: Locale = Locale.getDefault()): List<WidgetAppGroup> {
        val collator = Collator.getInstance(locale)
        return dedupe(candidates)
            .groupBy { it.providerPackageName }
            .map { (packageName, widgets) ->
                WidgetAppGroup(
                    packageName = packageName,
                    appLabel = widgets.first().appLabel,
                    widgets = widgets.sortedWith { a, b -> collator.compare(a.widgetLabel, b.widgetLabel) }
                )
            }
            .sortedWith { a, b -> collator.compare(a.appLabel, b.appLabel) }
    }

    /**
     * Matches [query] against both the owning app's label and the widget's own label (ORDER 09B
     * Section 5), ranking exact match above prefix match above substring match (Section 8),
     * with a deterministic label-based tie-break. Locale-aware case-insensitive normalization
     * (including Unicode NFC, so Korean labels compare correctly) is delegated to the existing
     * [SearchNormalizer] rather than building a second normalization scheme.
     */
    fun search(
        candidates: List<WidgetCandidate>,
        query: String,
        locale: Locale = Locale.getDefault()
    ): List<WidgetCandidate> {
        val normalizedQuery = SearchNormalizer.normalize(query)
        if (normalizedQuery.isEmpty()) return emptyList()

        val collator = Collator.getInstance(locale)
        return dedupe(candidates)
            .mapNotNull { candidate -> rank(candidate, normalizedQuery)?.let { candidate to it } }
            .sortedWith(
                compareBy<Pair<WidgetCandidate, Int>> { it.second }
                    .thenComparator { a, b -> collator.compare(a.first.appLabel, b.first.appLabel) }
                    .thenComparator { a, b -> collator.compare(a.first.widgetLabel, b.first.widgetLabel) }
            )
            .map { it.first }
    }

    /** De-duplicates by provider identity (package + class), keeping first occurrence. */
    fun dedupe(candidates: List<WidgetCandidate>): List<WidgetCandidate> {
        val seen = LinkedHashSet<Pair<String, String>>()
        val result = mutableListOf<WidgetCandidate>()
        for (candidate in candidates) {
            if (seen.add(candidate.providerPackageName to candidate.providerClassName)) {
                result.add(candidate)
            }
        }
        return result
    }

    /** Best (lowest) rank across app label and widget label, or null if neither matches. */
    private fun rank(candidate: WidgetCandidate, normalizedQuery: String): Int? {
        val appRank = labelRank(candidate.appLabel, normalizedQuery)
        val widgetRank = labelRank(candidate.widgetLabel, normalizedQuery)
        return listOfNotNull(appRank, widgetRank).minOrNull()
    }

    /** 0 = exact, 1 = prefix, 2 = substring, null = no match. */
    private fun labelRank(label: String, normalizedQuery: String): Int? {
        val normalizedLabel = SearchNormalizer.normalize(label)
        return when {
            normalizedLabel == normalizedQuery -> 0
            normalizedLabel.startsWith(normalizedQuery) -> 1
            normalizedLabel.contains(normalizedQuery) -> 2
            else -> null
        }
    }
}
