package com.pure.launcher.ui.home.gesture

import kotlin.math.abs

/**
 * PURE Home Gesture Actions
 */
enum class HomeGestureAction {
    NONE,
    SWIPE_UP,             // Drawer / BROWSE
    SWIPE_DOWN,           // Search / ACT
    HORIZONTAL_RESERVED   // Reserved for Home Pages / SPACE (DO NOTHING in ORDER 06)
}

/**
 * Pure production directional gesture arbitration engine.
 * Isolates horizontal and vertical intent, suppresses casual diagonal or noise movements,
 * and commits strictly to a dominant axis.
 */
object HomeGestureClassifier {

    const val DOMINANT_AXIS_RATIO = 1.25f

    /**
     * ORDER 08: lightweight, velocity-free axis check used DURING an in-progress drag
     * (before the gesture ends) to decide whether the hosting HorizontalPager (horizontal)
     * or CALM's own vertical detector (Drawer/Search) should claim the touch.
     *
     * Distinct from [classifyGesture], which finalizes the committed action once the whole
     * gesture ends and factors in velocity. These two are intentionally pure/displacement-only
     * so a single frame of jitter can't flip the axis lock mid-drag.
     */
    fun isHorizontallyDominant(deltaX: Float, deltaY: Float): Boolean {
        return abs(deltaX) >= abs(deltaY) * DOMINANT_AXIS_RATIO
    }

    fun isVerticallyDominant(deltaX: Float, deltaY: Float): Boolean {
        return abs(deltaY) >= abs(deltaX) * DOMINANT_AXIS_RATIO
    }

    /**
     * Classifies a completed gesture based on displacement, velocity, touch slop, and thresholds.
     */
    fun classifyGesture(
        deltaX: Float,
        deltaY: Float,
        velocityX: Float = 0f,
        velocityY: Float = 0f,
        touchSlop: Float = 40f,
        distanceThreshold: Float = 120f,
        flingThreshold: Float = 800f
    ): HomeGestureAction {
        val absX = abs(deltaX)
        val absY = abs(deltaY)
        val absVelX = abs(velocityX)
        val absVelY = abs(velocityY)

        // 1. Noise / small movement filter
        if (absX < touchSlop && absY < touchSlop && absVelX < flingThreshold && absVelY < flingThreshold) {
            return HomeGestureAction.NONE
        }

        // 2. Compute directional dominance scores
        val horizontalScore = absX + (absVelX / 10f)
        val verticalScore = absY + (absVelY / 10f)

        // Clearly horizontal dominant
        if (horizontalScore >= verticalScore * DOMINANT_AXIS_RATIO) {
            val isIntentional = absX >= distanceThreshold || absVelX >= flingThreshold
            return if (isIntentional) {
                HomeGestureAction.HORIZONTAL_RESERVED
            } else {
                HomeGestureAction.NONE
            }
        }

        // Clearly vertical dominant
        if (verticalScore >= horizontalScore * DOMINANT_AXIS_RATIO) {
            val isIntentional = absY >= distanceThreshold || absVelY >= flingThreshold
            if (!isIntentional) {
                return HomeGestureAction.NONE
            }
            val directionSign = if (absVelY >= flingThreshold) velocityY else deltaY
            return if (directionSign < 0f) {
                HomeGestureAction.SWIPE_UP
            } else {
                HomeGestureAction.SWIPE_DOWN
            }
        }

        // 3. Ambiguous casual diagonal movement: do nothing
        return HomeGestureAction.NONE
    }
}
