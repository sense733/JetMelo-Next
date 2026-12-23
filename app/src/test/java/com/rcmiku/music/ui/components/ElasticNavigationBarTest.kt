package com.rcmiku.music.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ElasticNavigationBarTest {

    @Test
    fun dualSpringStretchesPillAndOvershootsLeadEdgeWhenMovingRight() {
        val pillWidth = 176f
        val startLeft = 100f
        val startRight = startLeft + pillWidth
        val targetLeft = 700f
        val targetRight = targetLeft + pillWidth

        var xL = startLeft
        var vL = 0f
        var xR = startRight
        var vR = 0f
        val dt = 1f / 240f

        var maxWidth = pillWidth
        var maxRight = startRight

        repeat(240) {
            val (nextL, nextVL) = stepSpring(xL, vL, targetLeft, stiffness = 90f, damping = 17f, dt = dt)
            val (nextR, nextVR) = stepSpring(xR, vR, targetRight, stiffness = 300f, damping = 20f, dt = dt)
            xL = nextL
            vL = nextVL
            xR = nextR
            vR = nextVR
            maxWidth = maxOf(maxWidth, xR - xL)
            maxRight = maxOf(maxRight, xR)
        }

        assertTrue("Leading edge should overshoot targetRight", maxRight > targetRight)
        assertTrue("Pill should stretch wider than resting width", maxWidth > pillWidth * 1.25f)
        assertEquals(targetLeft, xL, 1.0f)
        assertEquals(targetRight, xR, 1.0f)
    }

    @Test
    fun dualSpringStretchesPillAndOvershootsLeadEdgeWhenMovingLeft() {
        val pillWidth = 176f
        val startLeft = 700f
        val startRight = startLeft + pillWidth
        val targetLeft = 100f
        val targetRight = targetLeft + pillWidth

        var xL = startLeft
        var vL = 0f
        var xR = startRight
        var vR = 0f
        val dt = 1f / 240f

        var maxWidth = pillWidth
        var minLeft = startLeft

        repeat(240) {
            val (nextL, nextVL) = stepSpring(xL, vL, targetLeft, stiffness = 300f, damping = 20f, dt = dt)
            val (nextR, nextVR) = stepSpring(xR, vR, targetRight, stiffness = 90f, damping = 17f, dt = dt)
            xL = nextL
            vL = nextVL
            xR = nextR
            vR = nextVR
            maxWidth = maxOf(maxWidth, xR - xL)
            minLeft = minOf(minLeft, xL)
        }

        assertTrue("Leading left edge should overshoot targetLeft", minLeft < targetLeft)
        assertTrue("Pill should stretch wider than resting width", maxWidth > pillWidth * 1.25f)
        assertEquals(targetLeft, xL, 1.0f)
        assertEquals(targetRight, xR, 1.0f)
    }

    @Test
    fun interpolateTabIndexHandlesInteriorAndOvershootPositions() {
        val centers = listOf(180f, 540f, 900f)

        assertEquals(0f, interpolateTabIndex(180f, centers), 0.0001f)
        assertEquals(0.5f, interpolateTabIndex(360f, centers), 0.0001f)
        assertEquals(1f, interpolateTabIndex(540f, centers), 0.0001f)
        assertEquals(1.5f, interpolateTabIndex(720f, centers), 0.0001f)
        assertEquals(2f, interpolateTabIndex(900f, centers), 0.0001f)

        assertTrue(interpolateTabIndex(90f, centers) < 0f)
        assertTrue(interpolateTabIndex(990f, centers) > 2f)
        assertTrue(abs(interpolateTabIndex(90f, centers) - (-0.25f)) < 0.0001f)
    }

    @Test
    fun pillDepthMetricsStayFlatAtRestAndSquashDuringMotion() {
        val restingWidth = 176f

        val atRest = computePillDepthMetrics(
            widthPx = restingWidth,
            restingWidthPx = restingWidth,
            velLeftPxPerSec = 0f,
            velRightPxPerSec = 0f
        )
        assertEquals(1f, atRest.heightScale, 0.0001f)
        assertEquals(0f, atRest.motionActivity, 0.0001f)

        val stretchedAndFast = computePillDepthMetrics(
            widthPx = restingWidth * 1.6f,
            restingWidthPx = restingWidth,
            velLeftPxPerSec = 600f,
            velRightPxPerSec = 1800f
        )
        assertTrue(stretchedAndFast.heightScale < 1f)
        assertTrue(stretchedAndFast.heightScale >= 0.88f)
        assertTrue(stretchedAndFast.motionActivity > 0.5f)
        assertTrue(stretchedAndFast.motionActivity <= 1f)
    }
}
