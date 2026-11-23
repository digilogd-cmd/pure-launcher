package com.pure.launcher.widget

import com.pure.launcher.data.model.WidgetCandidate
import com.pure.launcher.data.widget.WidgetPickerLogic
import com.pure.launcher.data.widget.WidgetPickerResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Direct production test of WidgetPickerLogic (ORDER 09B Section 20).
 *
 * All tests pin Locale.US so app-label/widget-label sort order is deterministic regardless of
 * the machine's default locale.
 */
class WidgetPickerLogicTest {

    private val calendarMonth = WidgetCandidate("com.google.android.calendar", "MonthWidget", "Calendar", "Month")
    private val calendarSchedule = WidgetCandidate("com.google.android.calendar", "ScheduleWidget", "Calendar", "Schedule")
    private val clockDigital = WidgetCandidate("com.google.android.deskclock", "DigitalWidget", "Clock", "Digital")
    private val clockAnalog = WidgetCandidate("com.google.android.deskclock", "AnalogWidget", "Clock", "Analog")

    // A. multiple widgets from same package -> one app group
    @Test
    fun testMultipleWidgetsFromSamePackageFormOneGroup() {
        val groups = WidgetPickerLogic.group(listOf(calendarMonth, calendarSchedule, clockDigital), Locale.US)
        assertEquals(2, groups.size)
        val calendarGroup = groups.first { it.packageName == "com.google.android.calendar" }
        assertEquals(2, calendarGroup.widgets.size)
    }

    // B. different provider ComponentNames remain distinct, even with the same widget label
    @Test
    fun testDifferentComponentNamesRemainDistinct() {
        val monthV2 = WidgetCandidate("com.google.android.calendar", "MonthWidgetV2", "Calendar", "Month")
        val groups = WidgetPickerLogic.group(listOf(calendarMonth, monthV2), Locale.US)
        val calendarGroup = groups.first { it.packageName == "com.google.android.calendar" }
        assertEquals(2, calendarGroup.widgets.size)
        assertTrue(calendarGroup.widgets.any { it.providerClassName == "MonthWidget" })
        assertTrue(calendarGroup.widgets.any { it.providerClassName == "MonthWidgetV2" })
    }

    // C. groups sorted by localized app label
    @Test
    fun testGroupsSortedByLocalizedAppLabel() {
        val zebra = WidgetCandidate("com.example.zebra", "W", "Zebra App", "Widget")
        val apple = WidgetCandidate("com.example.apple", "W", "Apple App", "Widget")
        val mango = WidgetCandidate("com.example.mango", "W", "Mango App", "Widget")

        val groups = WidgetPickerLogic.group(listOf(zebra, apple, mango), Locale.US)
        assertEquals(listOf("Apple App", "Mango App", "Zebra App"), groups.map { it.appLabel })
    }

    // D. widgets sorted by widget label within a group
    @Test
    fun testWidgetsSortedByWidgetLabelWithinGroup() {
        // Inserted out of order (Schedule before Month) to prove sorting actually happens.
        val groups = WidgetPickerLogic.group(listOf(calendarSchedule, calendarMonth), Locale.US)
        val calendarGroup = groups.first { it.packageName == "com.google.android.calendar" }
        assertEquals(listOf("Month", "Schedule"), calendarGroup.widgets.map { it.widgetLabel })
    }

    // E. search matches app label
    @Test
    fun testSearchMatchesAppLabel() {
        val results = WidgetPickerLogic.search(listOf(calendarMonth, calendarSchedule, clockDigital), "calendar", Locale.US)
        assertEquals(2, results.size)
        assertTrue(results.all { it.appLabel == "Calendar" })
    }

    // F. search matches widget label
    @Test
    fun testSearchMatchesWidgetLabel() {
        val results = WidgetPickerLogic.search(listOf(calendarMonth, calendarSchedule), "schedule", Locale.US)
        assertEquals(1, results.size)
        assertEquals("Schedule", results.first().widgetLabel)
    }

    // G. case-insensitive search
    @Test
    fun testSearchIsCaseInsensitive() {
        val lower = WidgetPickerLogic.search(listOf(calendarMonth), "calendar", Locale.US)
        val upper = WidgetPickerLogic.search(listOf(calendarMonth), "CALENDAR", Locale.US)
        val mixed = WidgetPickerLogic.search(listOf(calendarMonth), "CaLeNdAr", Locale.US)
        assertEquals(lower, upper)
        assertEquals(lower, mixed)
        assertEquals(1, lower.size)
    }

    // H. whitespace normalization
    @Test
    fun testSearchNormalizesSurroundingWhitespace() {
        val results = WidgetPickerLogic.search(listOf(calendarMonth), "   calendar   ", Locale.US)
        assertEquals(1, results.size)
    }

    // I. exact / prefix / substring ranking
    @Test
    fun testSearchRanksExactBeforePrefixBeforeSubstring() {
        val exact = WidgetCandidate("com.example.a", "A", "XApp", "Cal")
        val prefix = WidgetCandidate("com.example.b", "B", "XApp", "Calendar")
        val substring = WidgetCandidate("com.example.c", "C", "XApp", "Local Cal")

        // Deliberately inserted out of rank order.
        val results = WidgetPickerLogic.search(listOf(substring, prefix, exact), "cal", Locale.US)
        assertEquals(listOf(exact, prefix, substring), results)
    }

    // J. empty (and blank) query -> grouped mode
    @Test
    fun testEmptyQueryProducesGroupedResults() {
        val candidates = listOf(calendarMonth, clockDigital)
        assertTrue(WidgetPickerLogic.resultsFor(candidates, "", Locale.US) is WidgetPickerResults.Grouped)
        assertTrue(WidgetPickerLogic.resultsFor(candidates, "   ", Locale.US) is WidgetPickerResults.Grouped)
    }

    // K. non-empty query -> flat matching widget results
    @Test
    fun testNonEmptyQueryProducesFlatResults() {
        val candidates = listOf(calendarMonth, calendarSchedule, clockDigital, clockAnalog)
        val result = WidgetPickerLogic.resultsFor(candidates, "clock", Locale.US)
        assertTrue(result is WidgetPickerResults.Flat)
        val flat = result as WidgetPickerResults.Flat
        assertEquals(2, flat.widgets.size)
        assertTrue(flat.widgets.all { it.appLabel == "Clock" })
    }

    // L. duplicate provider does not duplicate the UI candidate
    @Test
    fun testDuplicateProviderIsNotDuplicatedInUi() {
        val duplicate = calendarMonth.copy() // same providerPackageName/providerClassName
        val deduped = WidgetPickerLogic.dedupe(listOf(calendarMonth, duplicate, calendarSchedule))
        assertEquals(2, deduped.size)

        val groups = WidgetPickerLogic.group(listOf(calendarMonth, duplicate), Locale.US)
        assertEquals(1, groups.single().widgets.size)

        val searchResults = WidgetPickerLogic.search(listOf(calendarMonth, duplicate), "calendar", Locale.US)
        assertEquals(1, searchResults.size)
    }

    // No results for a query that matches nothing.
    @Test
    fun testSearchWithNoMatchesReturnsEmpty() {
        val results = WidgetPickerLogic.search(listOf(calendarMonth, clockDigital), "nonexistentquery", Locale.US)
        assertTrue(results.isEmpty())
    }
}
