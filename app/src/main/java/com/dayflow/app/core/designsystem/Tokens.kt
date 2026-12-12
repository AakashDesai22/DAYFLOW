package com.dayflow.app.core.designsystem

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

object DayflowRadius {
    val xs = 10.dp
    val sm = 14.dp
    val md = 18.dp
    val lg = 22.dp
    val xl = 28.dp
    val pill = 999.dp
}

object DayflowSpacing {
    val xxs = 4.dp
    val xs = 6.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val bottomBarClearance = 168.dp
}

object DayflowElevation {
    val subtle = 4.dp
    val card = 6.dp
    val elevated = 10.dp
    val floatingNav = 14.dp
    val dialog = 18.dp
}

object DayflowMotion {
    const val navTransitionMs = 220
    const val pressScaleCard = 0.985f
    const val pressScaleButton = 0.97f
    const val pressScaleIcon = 0.92f

    val standardSpring: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val bouncySpring: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val standardTween: AnimationSpec<Float> = tween(
        durationMillis = 220,
        easing = FastOutSlowInEasing
    )
}
