package com.rcmiku.music.ui.navigation

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Rect
import com.rcmiku.music.constants.EmphasizedDecelerateEasing
import com.rcmiku.music.constants.NAV_TRANSITION_DURATION

const val SHARED_SEARCH_BAR_KEY = "shared_search_bar"
const val SEARCH_SPRING_DAMPING = 0.74f
const val SEARCH_SPRING_STIFFNESS = 380f
val ExpandingSearchEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

internal fun shouldHandleSearchEscape(isComposing: Boolean): Boolean = !isComposing

@OptIn(ExperimentalSharedTransitionApi::class)
val JetMeloBoundsTransform = BoundsTransform { _, _ ->
    tween(
        durationMillis = NAV_TRANSITION_DURATION,
        easing = EmphasizedDecelerateEasing
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
val SearchBarBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = SEARCH_SPRING_DAMPING,
        stiffness = SEARCH_SPRING_STIFFNESS,
        visibilityThreshold = Rect.VisibilityThreshold
    )
}
