package com.pure.launcher.home

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pure.launcher.designsystem.PureHomeSize
import com.pure.launcher.designsystem.PureHomeSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct production test of PureHomeSize and PureHomeSizes tokens.
 */
class HomeSizeTest {

    @Test
    fun testDefaultHomeSizeIsMedium() {
        assertEquals(PureHomeSize.MEDIUM, PureHomeSize.DEFAULT)
    }

    @Test
    fun testFromStringMapping() {
        assertEquals(PureHomeSize.SMALL, PureHomeSize.fromString("small"))
        assertEquals(PureHomeSize.SMALL, PureHomeSize.fromString("SMALL"))
        assertEquals(PureHomeSize.MEDIUM, PureHomeSize.fromString("medium"))
        assertEquals(PureHomeSize.LARGE, PureHomeSize.fromString("large"))
        assertEquals(PureHomeSize.LARGE, PureHomeSize.fromString("LARGE"))
        assertEquals(PureHomeSize.DEFAULT, PureHomeSize.fromString("unknown"))
        assertEquals(PureHomeSize.DEFAULT, PureHomeSize.fromString(null))
    }

    @Test
    fun testTokenValuesAndRelativeScales() {
        val large = PureHomeSizes.tokensFor(PureHomeSize.LARGE)
        val medium = PureHomeSizes.tokensFor(PureHomeSize.MEDIUM)
        val small = PureHomeSizes.tokensFor(PureHomeSize.SMALL)

        // Large baseline matches ORDER 05
        assertEquals(68.sp, large.timeFontSize)
        assertEquals(48.dp, large.favoriteIconSize)

        // Medium (~70% visual scale) is smaller than Large
        assertTrue(medium.timeFontSize < large.timeFontSize)
        assertTrue(medium.favoriteIconSize < large.favoriteIconSize)
        assertEquals(48.sp, medium.timeFontSize)
        assertEquals(36.dp, medium.favoriteIconSize)

        // Small (~50% visual scale) is smaller than Medium
        assertTrue(small.timeFontSize < medium.timeFontSize)
        assertTrue(small.favoriteIconSize < medium.favoriteIconSize)
        assertEquals(36.sp, small.timeFontSize)
        assertEquals(26.dp, small.favoriteIconSize)
    }

    @Test
    fun testTouchTargetPreservationAcrossAllSizes() {
        // PURE Principle: Visual size shrinks, but interaction targets remain accessibility safe (>= 48dp)
        listOf(PureHomeSize.SMALL, PureHomeSize.MEDIUM, PureHomeSize.LARGE).forEach { size ->
            val tokens = PureHomeSizes.tokensFor(size)
            assertTrue(
                "Touch target for $size must be at least 48dp",
                tokens.favoriteMinTouchTarget >= 48.dp
            )
        }
    }
}
