package com.rcmiku.music.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import com.rcmiku.music.ui.components.estimateInitialQueueAnchorRects
import com.rcmiku.music.ui.components.isQueueRectVisibleInViewport
import com.rcmiku.music.ui.components.resolveActiveQueueIndex
import com.rcmiku.music.ui.components.shouldAutoScrollQueueToCurrentIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerQueueAnchorTest {

    @Test
    fun resolveActiveQueueIndex_prefersMatchingCurrentIndexOverEarlierDuplicate() {
        val ids = listOf("a", "b", "a", "c")
        assertEquals(
            2,
            resolveActiveQueueIndex(
                mediaItemCount = ids.size,
                mediaIdAt = { ids[it] },
                currentMediaId = "a",
                currentIndex = 2
            )
        )
    }

    @Test
    fun resolveActiveQueueIndex_fallsBackToFirstMatchingMediaIdWhenIndexMismatchesOrOutOfBounds() {
        val ids = listOf("a", "b", "a", "c")
        assertEquals(
            0,
            resolveActiveQueueIndex(
                mediaItemCount = ids.size,
                mediaIdAt = { ids[it] },
                currentMediaId = "a",
                currentIndex = 1
            )
        )
        assertEquals(
            3,
            resolveActiveQueueIndex(
                mediaItemCount = ids.size,
                mediaIdAt = { ids[it] },
                currentMediaId = "c",
                currentIndex = 99
            )
        )
    }

    @Test
    fun resolveActiveQueueIndex_handlesEmptyListAndMissingTrack() {
        assertEquals(
            -1,
            resolveActiveQueueIndex(
                mediaItemCount = 0,
                mediaIdAt = { error("should not be called") },
                currentMediaId = "a",
                currentIndex = 0
            )
        )
        val ids = listOf("a", "b")
        assertEquals(
            -1,
            resolveActiveQueueIndex(
                mediaItemCount = ids.size,
                mediaIdAt = { ids[it] },
                currentMediaId = "missing",
                currentIndex = -1
            )
        )
        assertEquals(
            1,
            resolveActiveQueueIndex(
                mediaItemCount = ids.size,
                mediaIdAt = { ids[it] },
                currentMediaId = null,
                currentIndex = 1
            )
        )
    }

    @Test
    fun estimateInitialQueueAnchorRects_placesFirstAndSecondRowsBelowTopBar() {
        val density = Density(density = 3f, fontScale = 1f)
        val row0 = estimateInitialQueueAnchorRects(
            containerWidthPx = 1080f,
            topBarHeightPx = 180f,
            rowHeightPx = 192f,
            activeIndex = 0,
            initialFirstVisibleItemIndex = 0,
            density = density
        )
        assertNotNull(row0)
        row0!!
        assertEquals(54f, row0.artwork.left, 1e-3f)
        assertEquals(180f + 30f, row0.artwork.top, 1e-3f)
        assertEquals(132f, row0.artwork.width, 1e-3f)
        assertEquals(132f, row0.artwork.height, 1e-3f)
        assertTrue(row0.title.left > row0.artwork.right)
        assertTrue(row0.title.right <= 1080f - 180f + 1e-3f)
        assertTrue(row0.artist.top >= row0.title.bottom - 1e-3f)

        val row1 = estimateInitialQueueAnchorRects(
            containerWidthPx = 1080f,
            topBarHeightPx = 180f,
            rowHeightPx = 210f,
            activeIndex = 5,
            initialFirstVisibleItemIndex = 4,
            density = density
        )
        assertNotNull(row1)
        row1!!
        assertEquals(180f + 210f + (210f - 132f) * 0.5f, row1.artwork.top, 1e-3f)
    }

    @Test
    fun estimateInitialQueueAnchorRects_returnsNullForInvalidOrScrolledAboveViewport() {
        val density = Density(density = 3f)
        assertNull(estimateInitialQueueAnchorRects(1080f, 180f, 192f, activeIndex = -1, initialFirstVisibleItemIndex = 0, density = density))
        assertNull(estimateInitialQueueAnchorRects(0f, 180f, 192f, activeIndex = 0, initialFirstVisibleItemIndex = 0, density = density))
        assertNull(estimateInitialQueueAnchorRects(1080f, 180f, 0f, activeIndex = 0, initialFirstVisibleItemIndex = 0, density = density))
        assertNull(estimateInitialQueueAnchorRects(1080f, 180f, 192f, activeIndex = 2, initialFirstVisibleItemIndex = 4, density = density))
    }

    @Test
    fun isQueueRectVisibleInViewport_usesArtworkCenterYAndRejectsDegenerateBounds() {
        assertTrue(isQueueRectVisibleInViewport(Rect(50f, 180f, 182f, 312f), viewportTopPx = 180f, viewportBottomPx = 2000f))
        assertTrue(isQueueRectVisibleInViewport(Rect(50f, 120f, 182f, 252f), viewportTopPx = 180f, viewportBottomPx = 2000f))
        assertFalse(isQueueRectVisibleInViewport(Rect(50f, 20f, 182f, 152f), viewportTopPx = 180f, viewportBottomPx = 2000f))
        assertFalse(isQueueRectVisibleInViewport(Rect(50f, 1960f, 182f, 2092f), viewportTopPx = 180f, viewportBottomPx = 2000f))
        assertFalse(isQueueRectVisibleInViewport(Rect(50f, 200f, 50f, 332f), viewportTopPx = 180f, viewportBottomPx = 2000f))
        assertFalse(isQueueRectVisibleInViewport(Rect(50f, 200f, 182f, 332f), viewportTopPx = 2000f, viewportBottomPx = 180f))
    }

    @Test
    fun shouldAutoScrollQueueToCurrentIndex_skipsEmptyInitialLayoutAndRespectsGuards() {
        assertFalse(
            shouldAutoScrollQueueToCurrentIndex(
                currentIndex = 5,
                isScrollInProgress = false,
                elapsedSinceManualScrollMs = 5000L,
                visibleIndices = emptyList()
            )
        )
        assertFalse(
            shouldAutoScrollQueueToCurrentIndex(
                currentIndex = 5,
                isScrollInProgress = false,
                elapsedSinceManualScrollMs = 5000L,
                visibleIndices = listOf(4, 5, 6)
            )
        )
        assertTrue(
            shouldAutoScrollQueueToCurrentIndex(
                currentIndex = 12,
                isScrollInProgress = false,
                elapsedSinceManualScrollMs = 5000L,
                visibleIndices = listOf(4, 5, 6)
            )
        )
        assertFalse(
            shouldAutoScrollQueueToCurrentIndex(
                currentIndex = 12,
                isScrollInProgress = true,
                elapsedSinceManualScrollMs = 5000L,
                visibleIndices = listOf(4, 5, 6)
            )
        )
        assertFalse(
            shouldAutoScrollQueueToCurrentIndex(
                currentIndex = 12,
                isScrollInProgress = false,
                elapsedSinceManualScrollMs = 1000L,
                visibleIndices = listOf(4, 5, 6)
            )
        )
        assertFalse(
            shouldAutoScrollQueueToCurrentIndex(
                currentIndex = null,
                isScrollInProgress = false,
                elapsedSinceManualScrollMs = 5000L,
                visibleIndices = listOf(4, 5, 6)
            )
        )
    }
}
