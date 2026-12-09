package com.rcmiku.music.ui

import com.rcmiku.music.ui.design.SKELETON_BLUR_IN_DURATION_MS
import com.rcmiku.music.ui.design.SKELETON_BLUR_IN_QUANTIZED_LEVELS
import com.rcmiku.music.ui.design.SKELETON_BLUR_IN_RADIUS_DP
import com.rcmiku.music.ui.design.SKELETON_EXIT_CUTOFF
import com.rcmiku.music.ui.design.SkeletonBlurInEasing
import com.rcmiku.music.ui.design.computeBlurInAlpha
import com.rcmiku.music.ui.design.computeBlurInRadiusDp
import com.rcmiku.music.ui.design.computeSkeletonExitAlpha
import com.rcmiku.music.ui.design.quantizedBlurInLevelIndex
import com.rcmiku.music.ui.design.shouldPlaySkeletonBlurIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkeletonBlurInTest {

    @Test
    fun blurInDefaults_matchSpec() {
        assertEquals(700, SKELETON_BLUR_IN_DURATION_MS)
        assertEquals(14f, SKELETON_BLUR_IN_RADIUS_DP, 1e-4f)
        assertEquals(0f, SkeletonBlurInEasing.transform(0f), 1e-4f)
        assertEquals(1f, SkeletonBlurInEasing.transform(1f), 1e-4f)
        assertTrue(SkeletonBlurInEasing.transform(0.25f) > 0.7f)
    }

    @Test
    fun computeBlurInAlpha_andRadius_clampAndFailSafeVisible() {
        assertEquals(0f, computeBlurInAlpha(0f), 1e-4f)
        assertEquals(14f, computeBlurInRadiusDp(0f), 1e-4f)

        assertEquals(0.5f, computeBlurInAlpha(0.5f), 1e-4f)
        assertEquals(7f, computeBlurInRadiusDp(0.5f), 1e-4f)

        assertEquals(1f, computeBlurInAlpha(1f), 1e-4f)
        assertEquals(0f, computeBlurInRadiusDp(1f), 1e-4f)

        assertEquals(0f, computeBlurInAlpha(-0.5f), 1e-4f)
        assertEquals(14f, computeBlurInRadiusDp(-0.5f), 1e-4f)
        assertEquals(1f, computeBlurInAlpha(1.5f), 1e-4f)
        assertEquals(0f, computeBlurInRadiusDp(1.5f), 1e-4f)

        assertEquals(1f, computeBlurInAlpha(Float.NaN), 1e-4f)
        assertEquals(0f, computeBlurInRadiusDp(Float.NaN), 1e-4f)
        assertEquals(1f, computeBlurInAlpha(Float.POSITIVE_INFINITY), 1e-4f)
        assertEquals(0f, computeBlurInRadiusDp(Float.POSITIVE_INFINITY), 1e-4f)
        assertEquals(0f, computeBlurInRadiusDp(0.25f, maxBlurDp = -5f), 1e-4f)
    }

    @Test
    fun quantizedBlurInLevelIndex_decreasesMonotonicallyAndClearsAtEnd() {
        assertEquals(SKELETON_BLUR_IN_QUANTIZED_LEVELS - 1, quantizedBlurInLevelIndex(0f))
        assertEquals(-1, quantizedBlurInLevelIndex(0.995f))
        assertEquals(-1, quantizedBlurInLevelIndex(1f))
        assertEquals(-1, quantizedBlurInLevelIndex(Float.NaN))
        assertEquals(-1, quantizedBlurInLevelIndex(0.5f, levels = 0))

        var previous = SKELETON_BLUR_IN_QUANTIZED_LEVELS
        for (step in 0..994 step 5) {
            val idx = quantizedBlurInLevelIndex(step / 1000f)
            assertTrue("Index $idx must be in 0..${SKELETON_BLUR_IN_QUANTIZED_LEVELS - 1}", idx in 0 until SKELETON_BLUR_IN_QUANTIZED_LEVELS)
            assertTrue("Index must decrease monotonically", idx <= previous)
            previous = idx
        }
    }

    @Test
    fun computeSkeletonExitAlpha_fadesOutBeforeCutoff() {
        assertEquals(1f, computeSkeletonExitAlpha(0f), 1e-4f)
        assertEquals(0f, computeSkeletonExitAlpha(SKELETON_EXIT_CUTOFF), 1e-4f)
        assertEquals(0f, computeSkeletonExitAlpha(1f), 1e-4f)
        assertEquals(0f, computeSkeletonExitAlpha(Float.NaN), 1e-4f)

        var previous = 1f
        for (step in 1..100) {
            val current = computeSkeletonExitAlpha(step / 100f)
            assertTrue("Exit alpha must decrease monotonically", current <= previous + 1e-5f)
            assertTrue("Exit alpha must stay in 0..1", current in 0f..1f)
            previous = current
        }
    }

    @Test
    fun shouldPlaySkeletonBlurIn_respectsInspectionAndArmed() {
        assertFalse(shouldPlaySkeletonBlurIn(armed = false, isInspectionMode = false))
        assertFalse(shouldPlaySkeletonBlurIn(armed = true, isInspectionMode = true))
        assertTrue(shouldPlaySkeletonBlurIn(armed = true, isInspectionMode = false))
    }
}
