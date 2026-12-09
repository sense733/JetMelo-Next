package com.rcmiku.music.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.geometry.Offset
import com.rcmiku.music.ui.theme.REVEAL_MASK_COLOR
import com.rcmiku.music.ui.theme.THEME_REVEAL_DURATION_MS
import com.rcmiku.music.ui.theme.ThemeMode
import com.rcmiku.music.ui.theme.ThemeRevealDirection
import com.rcmiku.music.ui.theme.ThemeRevealEasing
import com.rcmiku.music.ui.theme.clampRevealOrigin
import com.rcmiku.music.ui.theme.computeMaxRevealRadius
import com.rcmiku.music.ui.theme.computeRevealCircleRadius
import com.rcmiku.music.ui.theme.resolveDarkTheme
import com.rcmiku.music.ui.theme.resolveThemeRevealDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class ThemeCircleRevealTest {

    @Test
    fun constants_matchSpecification() {
        assertEquals(600, THEME_REVEAL_DURATION_MS)
        assertEquals(1f, REVEAL_MASK_COLOR.alpha, 0f)
        val expectedEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
        for (i in 0..10) {
            val fraction = i / 10f
            assertEquals(expectedEasing.transform(fraction), ThemeRevealEasing.transform(fraction), 1e-5f)
        }
    }

    @Test
    fun resolveDarkTheme_handlesAllModesAndSystemStates() {
        assertFalse(resolveDarkTheme(ThemeMode.LIGHT, isSystemDark = false))
        assertFalse(resolveDarkTheme(ThemeMode.LIGHT, isSystemDark = true))
        assertTrue(resolveDarkTheme(ThemeMode.DARK, isSystemDark = false))
        assertTrue(resolveDarkTheme(ThemeMode.DARK, isSystemDark = true))
        assertFalse(resolveDarkTheme(ThemeMode.SYSTEM, isSystemDark = false))
        assertTrue(resolveDarkTheme(ThemeMode.SYSTEM, isSystemDark = true))
    }

    @Test
    fun resolveThemeRevealDirection_distinguishesExpandContractAndNoOp() {
        assertEquals(
            ThemeRevealDirection.EXPAND_NEW,
            resolveThemeRevealDirection(ThemeMode.LIGHT, ThemeMode.DARK, isSystemDark = false)
        )
        assertEquals(
            ThemeRevealDirection.CONTRACT_OLD,
            resolveThemeRevealDirection(ThemeMode.DARK, ThemeMode.LIGHT, isSystemDark = true)
        )
        assertEquals(
            ThemeRevealDirection.EXPAND_NEW,
            resolveThemeRevealDirection(ThemeMode.SYSTEM, ThemeMode.DARK, isSystemDark = false)
        )
        assertEquals(
            ThemeRevealDirection.CONTRACT_OLD,
            resolveThemeRevealDirection(ThemeMode.SYSTEM, ThemeMode.LIGHT, isSystemDark = true)
        )
        assertEquals(
            ThemeRevealDirection.EXPAND_NEW,
            resolveThemeRevealDirection(ThemeMode.LIGHT, ThemeMode.SYSTEM, isSystemDark = true)
        )
        assertEquals(
            ThemeRevealDirection.CONTRACT_OLD,
            resolveThemeRevealDirection(ThemeMode.DARK, ThemeMode.SYSTEM, isSystemDark = false)
        )

        assertNull(resolveThemeRevealDirection(ThemeMode.SYSTEM, ThemeMode.DARK, isSystemDark = true))
        assertNull(resolveThemeRevealDirection(ThemeMode.SYSTEM, ThemeMode.LIGHT, isSystemDark = false))
        assertNull(resolveThemeRevealDirection(ThemeMode.DARK, ThemeMode.DARK, isSystemDark = false))
        assertNull(resolveThemeRevealDirection(ThemeMode.LIGHT, ThemeMode.LIGHT, isSystemDark = true))
    }

    @Test
    fun clampRevealOrigin_handlesNullInvalidOutOfBoundsAndZeroContainer() {
        assertEquals(Offset(540f, 1200f), clampRevealOrigin(null, 1080f, 2400f))
        assertEquals(Offset(540f, 1200f), clampRevealOrigin(Offset.Unspecified, 1080f, 2400f))
        assertEquals(Offset(540f, 1200f), clampRevealOrigin(Offset(Float.NaN, 100f), 1080f, 2400f))
        assertEquals(Offset(540f, 1200f), clampRevealOrigin(Offset(100f, Float.POSITIVE_INFINITY), 1080f, 2400f))

        assertEquals(Offset(0f, 2400f), clampRevealOrigin(Offset(-50f, 2600f), 1080f, 2400f))
        assertEquals(Offset(1080f, 0f), clampRevealOrigin(Offset(1200f, -10f), 1080f, 2400f))
        assertEquals(Offset(320f, 840f), clampRevealOrigin(Offset(320f, 840f), 1080f, 2400f))

        assertEquals(Offset.Zero, clampRevealOrigin(Offset(100f, 200f), 0f, 2400f))
        assertEquals(Offset.Zero, clampRevealOrigin(Offset(100f, 200f), 1080f, -1f))
    }

    @Test
    fun computeMaxRevealRadius_reachesFarthestCorner() {
        val width = 1000f
        val height = 2000f
        val expectedDiagonal = hypot(width, height)

        assertEquals(expectedDiagonal, computeMaxRevealRadius(Offset(0f, 0f), width, height), 1e-3f)
        assertEquals(expectedDiagonal, computeMaxRevealRadius(Offset(width, height), width, height), 1e-3f)
        assertEquals(hypot(500f, 1000f), computeMaxRevealRadius(Offset(500f, 1000f), width, height), 1e-3f)
        assertEquals(hypot(800f, 1700f), computeMaxRevealRadius(Offset(200f, 300f), width, height), 1e-3f)
        assertEquals(0f, computeMaxRevealRadius(Offset(100f, 100f), 0f, height), 1e-3f)
    }

    @Test
    fun computeRevealCircleRadius_matchesDirectionAndMonotonicity() {
        val maxRadius = 1500f

        assertEquals(0f, computeRevealCircleRadius(maxRadius, -0.5f, ThemeRevealDirection.EXPAND_NEW), 1e-3f)
        assertEquals(0f, computeRevealCircleRadius(maxRadius, 0f, ThemeRevealDirection.EXPAND_NEW), 1e-3f)
        assertEquals(750f, computeRevealCircleRadius(maxRadius, 0.5f, ThemeRevealDirection.EXPAND_NEW), 1e-3f)
        assertEquals(1500f, computeRevealCircleRadius(maxRadius, 1f, ThemeRevealDirection.EXPAND_NEW), 1e-3f)
        assertEquals(1500f, computeRevealCircleRadius(maxRadius, 1.5f, ThemeRevealDirection.EXPAND_NEW), 1e-3f)

        assertEquals(1500f, computeRevealCircleRadius(maxRadius, -0.2f, ThemeRevealDirection.CONTRACT_OLD), 1e-3f)
        assertEquals(1500f, computeRevealCircleRadius(maxRadius, 0f, ThemeRevealDirection.CONTRACT_OLD), 1e-3f)
        assertEquals(750f, computeRevealCircleRadius(maxRadius, 0.5f, ThemeRevealDirection.CONTRACT_OLD), 1e-3f)
        assertEquals(0f, computeRevealCircleRadius(maxRadius, 1f, ThemeRevealDirection.CONTRACT_OLD), 1e-3f)
        assertEquals(0f, computeRevealCircleRadius(maxRadius, 1.5f, ThemeRevealDirection.CONTRACT_OLD), 1e-3f)
        assertEquals(0f, computeRevealCircleRadius(0f, 0.5f, ThemeRevealDirection.EXPAND_NEW), 1e-3f)
    }
}
