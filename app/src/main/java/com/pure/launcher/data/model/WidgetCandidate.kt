package com.pure.launcher.data.model

/**
 * A single addable widget, as shown in PURE's widget picker (ORDER 09B).
 *
 * Platform identity ([providerPackageName]/[providerClassName], mirroring
 * [SpaceWidgetPlacement]'s own plain-string convention) is kept strictly separate from display
 * text ([appLabel]/[widgetLabel]): grouping, search, and de-duplication must all key off the
 * provider's `ComponentName`, never off a label a differently-configured device could localize
 * differently. Zero Android framework dependency, so grouping/search/sort logic in
 * [com.pure.launcher.data.widget.WidgetPickerLogic] is plain-JVM unit-testable.
 */
data class WidgetCandidate(
    val providerPackageName: String,
    val providerClassName: String,
    val appLabel: String,
    val widgetLabel: String
)

/**
 * All widgets offered by one app, for the picker's first-level (app-grouped) view.
 */
data class WidgetAppGroup(
    val packageName: String,
    val appLabel: String,
    val widgets: List<WidgetCandidate>
)
