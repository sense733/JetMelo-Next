package com.rcmiku.music.ui

import com.rcmiku.music.ui.navigation.ExpandingSearchEasing
import com.rcmiku.music.ui.navigation.SEARCH_SPRING_DAMPING
import com.rcmiku.music.ui.navigation.SEARCH_SPRING_STIFFNESS
import com.rcmiku.music.ui.navigation.shouldHandleSearchEscape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandingSearchBarTest {

    @Test
    fun shouldHandleSearchEscape_preservesActiveImeComposition() {
        assertFalse(shouldHandleSearchEscape(isComposing = true))
        assertTrue(shouldHandleSearchEscape(isComposing = false))
    }

    @Test
    fun expandingSearchEasing_matchesDeceleratingCurve() {
        assertEquals(0f, ExpandingSearchEasing.transform(0f), 1e-4f)
        assertEquals(1f, ExpandingSearchEasing.transform(1f), 1e-4f)
        assertTrue(ExpandingSearchEasing.transform(0.3f) > 0.6f)
    }

    @Test
    fun searchSpringParams_areUnderdampedAndPositive() {
        assertTrue(SEARCH_SPRING_DAMPING in 0.5f..0.95f)
        assertTrue(SEARCH_SPRING_STIFFNESS > 0f)
    }
}
