package com.rcmiku.music.ui

import com.rcmiku.music.ui.design.SKELETON_SHIMMER_DURATION_MS
import com.rcmiku.music.ui.design.SKELETON_SHINE_SLANT_TAN
import com.rcmiku.music.ui.design.SKELETON_SHINE_WIDTH_FRACTION
import com.rcmiku.music.ui.design.computeSkeletonShineLayerWidthPx
import com.rcmiku.music.ui.design.computeSkeletonShineTranslationX
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkeletonShimmerTest {

    @Test
    fun shimmerDefaults_matchSpec() {
        assertEquals(1500, SKELETON_SHIMMER_DURATION_MS)
        assertEquals(0.40f, SKELETON_SHINE_WIDTH_FRACTION, 1e-4f)
        assertTrue(SKELETON_SHINE_SLANT_TAN > 0f)
    }

    @Test
    fun computeSkeletonShineTranslationX_sweepsSlantedLayerFromOffLeftToOffRight() {
        val containerWidth = 1000f
        val containerHeight = 400f
        val layerWidth = computeSkeletonShineLayerWidthPx(containerWidth, containerHeight)
        val expectedLayerWidth = 1000f * 0.40f + 400f * SKELETON_SHINE_SLANT_TAN

        assertEquals(expectedLayerWidth, layerWidth, 1e-4f)
        assertEquals(-layerWidth, computeSkeletonShineTranslationX(containerWidth, layerWidth, 0f), 1e-4f)
        assertEquals(
            (containerWidth - layerWidth) * 0.5f,
            computeSkeletonShineTranslationX(containerWidth, layerWidth, 0.5f),
            1e-4f
        )
        assertEquals(containerWidth, computeSkeletonShineTranslationX(containerWidth, layerWidth, 1f), 1e-4f)

        assertEquals(-layerWidth, computeSkeletonShineTranslationX(containerWidth, layerWidth, -0.5f), 1e-4f)
        assertEquals(containerWidth, computeSkeletonShineTranslationX(containerWidth, layerWidth, 1.5f), 1e-4f)
        assertEquals(0f, computeSkeletonShineLayerWidthPx(0f, containerHeight), 1e-4f)
        assertEquals(0f, computeSkeletonShineTranslationX(0f, layerWidth, 0.5f), 1e-4f)
    }
}
