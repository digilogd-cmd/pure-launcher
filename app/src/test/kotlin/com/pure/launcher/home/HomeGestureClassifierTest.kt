package com.pure.launcher.home

import com.pure.launcher.ui.home.gesture.HomeGestureAction
import com.pure.launcher.ui.home.gesture.HomeGestureClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Direct production test of HomeGestureClassifier.
 * Verifies directional gesture arbitration, noise filtering, and dominant-axis locking.
 */
class HomeGestureClassifierTest {

    private val touchSlop = 40f
    private val distanceThreshold = 120f
    private val flingThreshold = 800f

    @Test
    fun testClearSwipeUp_TriggersDrawer() {
        val action = HomeGestureClassifier.classifyGesture(
            deltaX = 10f,
            deltaY = -200f,
            velocityX = 0f,
            velocityY = -1000f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.SWIPE_UP, action)
    }

    @Test
    fun testClearSwipeDown_TriggersSearch() {
        val action = HomeGestureClassifier.classifyGesture(
            deltaX = -5f,
            deltaY = 220f,
            velocityX = 0f,
            velocityY = 1200f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.SWIPE_DOWN, action)
    }

    @Test
    fun testClearHorizontalSwipe_IsReserved() {
        // Swipe Right
        val rightAction = HomeGestureClassifier.classifyGesture(
            deltaX = 250f,
            deltaY = 15f,
            velocityX = 1000f,
            velocityY = 0f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.HORIZONTAL_RESERVED, rightAction)

        // Swipe Left
        val leftAction = HomeGestureClassifier.classifyGesture(
            deltaX = -250f,
            deltaY = -10f,
            velocityX = -900f,
            velocityY = 0f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.HORIZONTAL_RESERVED, leftAction)
    }

    @Test
    fun testSmallNoiseMovement_DoesNothing() {
        // Small finger wiggle below touch slop
        val noiseAction = HomeGestureClassifier.classifyGesture(
            deltaX = 12f,
            deltaY = -15f,
            velocityX = 50f,
            velocityY = -80f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.NONE, noiseAction)
    }

    @Test
    fun testDiagonalGesture_DominantAxisLock() {
        // Vertical dominant diagonal (e.g. deltaY = -240, deltaX = 80) -> ratio = 3.0 > 1.25 -> SWIPE_UP
        val verticalDominant = HomeGestureClassifier.classifyGesture(
            deltaX = 80f,
            deltaY = -240f,
            velocityX = 200f,
            velocityY = -900f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.SWIPE_UP, verticalDominant)

        // Horizontal dominant diagonal (e.g. deltaX = 260, deltaY = 90) -> ratio = 2.88 > 1.25 -> HORIZONTAL_RESERVED
        val horizontalDominant = HomeGestureClassifier.classifyGesture(
            deltaX = 260f,
            deltaY = 90f,
            velocityX = 950f,
            velocityY = 250f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.HORIZONTAL_RESERVED, horizontalDominant)

        // Ambiguous 45-degree casual diagonal (e.g. deltaX = 150, deltaY = 140) -> ratio ~ 1.07 < 1.25 -> NONE
        val ambiguousDiagonal = HomeGestureClassifier.classifyGesture(
            deltaX = 150f,
            deltaY = 140f,
            velocityX = 500f,
            velocityY = 500f,
            touchSlop = touchSlop,
            distanceThreshold = distanceThreshold,
            flingThreshold = flingThreshold
        )
        assertEquals(HomeGestureAction.NONE, ambiguousDiagonal)
    }
}
