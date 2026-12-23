package com.rcmiku.music.ui

import com.rcmiku.music.ui.components.QUEUE_SWIPE_ANIMATION_DURATION_MS
import com.rcmiku.music.ui.components.QUEUE_SWIPE_DISMISS_THRESHOLD_FRACTION
import com.rcmiku.music.ui.components.QUEUE_SWIPE_MAX_ALPHA_REDUCTION
import com.rcmiku.music.ui.components.QueueSwipeDismissEasing
import com.rcmiku.music.ui.components.calculateQueueSwipeAlpha
import com.rcmiku.music.ui.components.calculateQueueSwipeDragFraction
import com.rcmiku.music.ui.components.calculateQueueSwipeFlyoutOffsetPx
import com.rcmiku.music.ui.components.shouldDismissQueueItemOnRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerQueueSwipeDismissTest {

    @Test
    fun swipeSpecConstants_matchExpectedParameters() {
        assertEquals(0.40f, QUEUE_SWIPE_DISMISS_THRESHOLD_FRACTION, 1e-6f)
        assertEquals(0.60f, QUEUE_SWIPE_MAX_ALPHA_REDUCTION, 1e-6f)
        assertEquals(260, QUEUE_SWIPE_ANIMATION_DURATION_MS)
        assertEquals(0f, QueueSwipeDismissEasing.transform(0f), 1e-5f)
        assertEquals(1f, QueueSwipeDismissEasing.transform(1f), 1e-5f)
        assertTrue(QueueSwipeDismissEasing.transform(0.5f) > 0.5f)
    }

    @Test
    fun calculateQueueSwipeDragFraction_handlesZeroRightAndClampedBounds() {
        assertEquals(0f, calculateQueueSwipeDragFraction(offsetX = 0f, itemWidthPx = 1000f), 1e-5f)
        assertEquals(0f, calculateQueueSwipeDragFraction(offsetX = 120f, itemWidthPx = 1000f), 1e-5f)
        assertEquals(0.4f, calculateQueueSwipeDragFraction(offsetX = -400f, itemWidthPx = 1000f), 1e-5f)
        assertEquals(1f, calculateQueueSwipeDragFraction(offsetX = -1000f, itemWidthPx = 1000f), 1e-5f)
        assertEquals(1f, calculateQueueSwipeDragFraction(offsetX = -1400f, itemWidthPx = 1000f), 1e-5f)
        assertEquals(0f, calculateQueueSwipeDragFraction(offsetX = -300f, itemWidthPx = 0f), 1e-5f)
    }

    @Test
    fun calculateQueueSwipeAlpha_scalesDownToPointFourAtFullWidth() {
        assertEquals(1f, calculateQueueSwipeAlpha(0f), 1e-5f)
        assertEquals(0.76f, calculateQueueSwipeAlpha(0.4f), 1e-5f)
        assertEquals(0.7f, calculateQueueSwipeAlpha(0.5f), 1e-5f)
        assertEquals(0.4f, calculateQueueSwipeAlpha(1f), 1e-5f)
        assertEquals(0.4f, calculateQueueSwipeAlpha(1.5f), 1e-5f)
        assertEquals(1f, calculateQueueSwipeAlpha(-0.2f), 1e-5f)
    }

    @Test
    fun shouldDismissQueueItemOnRelease_enforcesThresholdFlingAndDiagonalGuard() {
        val width = 1000f
        val flingThreshold = 1800f
        val fallbackDistance = 420f

        assertTrue(
            shouldDismissQueueItemOnRelease(
                offsetX = -400f,
                velocityXPxPerSec = 0f,
                itemWidthPx = width,
                flingVelocityThresholdPxPerSec = flingThreshold,
                fallbackDistancePx = fallbackDistance
            )
        )
        assertFalse(
            shouldDismissQueueItemOnRelease(
                offsetX = -390f,
                velocityXPxPerSec = -500f,
                itemWidthPx = width,
                flingVelocityThresholdPxPerSec = flingThreshold,
                fallbackDistancePx = fallbackDistance
            )
        )
        assertFalse(
            shouldDismissQueueItemOnRelease(
                offsetX = -160f,
                velocityXPxPerSec = -2000f,
                itemWidthPx = width,
                flingVelocityThresholdPxPerSec = flingThreshold,
                fallbackDistancePx = fallbackDistance
            )
        )
        assertFalse(
            shouldDismissQueueItemOnRelease(
                offsetX = -100f,
                velocityXPxPerSec = -2500f,
                itemWidthPx = width,
                flingVelocityThresholdPxPerSec = flingThreshold,
                fallbackDistancePx = fallbackDistance
            )
        )
        assertFalse(
            shouldDismissQueueItemOnRelease(
                offsetX = -250f,
                velocityXPxPerSec = 2000f,
                itemWidthPx = width,
                flingVelocityThresholdPxPerSec = flingThreshold,
                fallbackDistancePx = fallbackDistance
            )
        )
        assertTrue(
            shouldDismissQueueItemOnRelease(
                offsetX = -420f,
                velocityXPxPerSec = 0f,
                itemWidthPx = 0f,
                flingVelocityThresholdPxPerSec = flingThreshold,
                fallbackDistancePx = fallbackDistance
            )
        )
    }

    @Test
    fun calculateQueueSwipeFlyoutOffsetPx_addsExtraMarginBeyondItemWidth() {
        assertEquals(
            -1120f,
            calculateQueueSwipeFlyoutOffsetPx(itemWidthPx = 1000f, extraPx = 120f),
            1e-5f
        )
        assertEquals(
            -1500f,
            calculateQueueSwipeFlyoutOffsetPx(itemWidthPx = 0f, extraPx = 120f),
            1e-5f
        )
    }
}
