package com.pure.launcher.weather

import com.pure.launcher.designsystem.AmbientSize
import com.pure.launcher.designsystem.PureAmbientSizes
import com.pure.launcher.designsystem.PureTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ORDER 09C.2 Part A — direct production test of AmbientSize/PureAmbientSizes.
 */
class AmbientSizeTest {

    @Test
    fun testFromStringParsesKnownValues() {
        assertEquals(AmbientSize.SMALL, AmbientSize.fromString("SMALL"))
        assertEquals(AmbientSize.MEDIUM, AmbientSize.fromString("MEDIUM"))
        assertEquals(AmbientSize.LARGE, AmbientSize.fromString("LARGE"))
    }

    @Test
    fun testFromStringFallsBackToDefaultOnMalformedValue() {
        assertEquals(AmbientSize.DEFAULT, AmbientSize.fromString("NONSENSE"))
        assertEquals(AmbientSize.DEFAULT, AmbientSize.fromString(null))
        assertEquals(AmbientSize.DEFAULT, AmbientSize.fromString(""))
    }

    @Test
    fun testFromStringIsCaseInsensitive() {
        assertEquals(AmbientSize.LARGE, AmbientSize.fromString("large"))
        assertEquals(AmbientSize.SMALL, AmbientSize.fromString("Small"))
    }

    @Test
    fun testTokensForReturnsMatchingSize() {
        assertEquals(AmbientSize.SMALL, PureAmbientSizes.tokensFor(AmbientSize.SMALL).size)
        assertEquals(AmbientSize.MEDIUM, PureAmbientSizes.tokensFor(AmbientSize.MEDIUM).size)
        assertEquals(AmbientSize.LARGE, PureAmbientSizes.tokensFor(AmbientSize.LARGE).size)
    }

    @Test
    fun testSizesAreMonotonicallyIncreasing() {
        val small = PureAmbientSizes.Small
        val medium = PureAmbientSizes.Medium
        val large = PureAmbientSizes.Large

        assertTrue(small.weatherFontSize.value < medium.weatherFontSize.value)
        assertTrue(medium.weatherFontSize.value < large.weatherFontSize.value)
        assertTrue(small.locationFontSize.value < medium.locationFontSize.value)
        assertTrue(medium.locationFontSize.value < large.locationFontSize.value)
        assertTrue(small.airQualityFontSize.value < medium.airQualityFontSize.value)
        assertTrue(medium.airQualityFontSize.value < large.airQualityFontSize.value)
        assertTrue(small.lineSpacing.value < medium.lineSpacing.value)
        assertTrue(medium.lineSpacing.value < large.lineSpacing.value)
    }

    // ORDER 09C.2 Section 3 (visual rule): even LARGE Ambient must stay subordinate to the
    // clock/date typography, not merely "look smaller in practice" by convention.
    @Test
    fun testEvenLargeAmbientStaysBelowTitleAndDisplayTypography() {
        val typography = PureTypography()
        val large = PureAmbientSizes.Large

        assertTrue(large.weatherFontSize.value < typography.title.fontSize.value)
        assertTrue(large.weatherFontSize.value < typography.display.fontSize.value)
        assertTrue(large.locationFontSize.value < typography.title.fontSize.value)
        assertTrue(large.airQualityFontSize.value < typography.title.fontSize.value)
    }

    // Migration safety: MEDIUM (the default) must render identically to PURE's original
    // hardcoded Ambient typography (Section on upgrade-safety, same pattern as
    // SpaceWidgetSize's FULL default) — existing users see zero visual change.
    @Test
    fun testMediumMatchesOriginalHardcodedAmbientTypography() {
        val typography = PureTypography()
        val medium = PureAmbientSizes.Medium

        assertEquals(typography.micro.fontSize.value, medium.locationFontSize.value)
        assertEquals(typography.micro.lineHeight.value, medium.locationLineHeight.value)
        assertEquals(typography.body.fontSize.value, medium.weatherFontSize.value)
        assertEquals(typography.body.lineHeight.value, medium.weatherLineHeight.value)
        assertEquals(typography.caption.fontSize.value, medium.airQualityFontSize.value)
        assertEquals(typography.caption.lineHeight.value, medium.airQualityLineHeight.value)
    }
}
