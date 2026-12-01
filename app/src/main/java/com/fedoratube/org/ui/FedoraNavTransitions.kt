package com.fedoratube.org.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.navigation.NavBackStackEntry

internal object FlowNavTransitions {
    private val tabOrder = listOf("home", "subscriptions", "music", "downloads", "library")

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabForward(): Boolean? {
        val fromRoute = initialState.destination.route
        val toRoute = targetState.destination.route
        val fromIndex = tabOrder.indexOf(fromRoute)
        val toIndex = tabOrder.indexOf(toRoute)
        return if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) fromIndex < toIndex else null
    }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean {
        val fromRoute = initialState.destination.route
        val toRoute = targetState.destination.route
        return fromRoute in tabOrder && toRoute in tabOrder && fromRoute != toRoute
    }

    // YouTube-style subtle upward rise on tab switch; smooth fade for pushed screens
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (isTabSwitch()) {
            slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { (it * 0.04f).toInt() } +
                fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
        } else {
            fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (isTabSwitch()) {
            fadeOut(animationSpec = tween(120, easing = FastOutLinearInEasing))
        } else {
            fadeOut(animationSpec = tween(140, easing = FastOutLinearInEasing))
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (isTabSwitch()) {
            slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { (it * 0.04f).toInt() } +
                fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
        } else {
            fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing))
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (isTabSwitch()) {
            fadeOut(animationSpec = tween(120, easing = FastOutLinearInEasing))
        } else {
            fadeOut(animationSpec = tween(140, easing = FastOutLinearInEasing))
        }
    }

    // A back gesture seeks these by its progress, so every part shares one linear duration.
    val predictivePopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = {
        fadeIn(animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
    }
    val predictivePopExit: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition = {
        fadeOut(animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
    }
}

internal typealias FedoraNavTransitions = FlowNavTransitions

private const val PREDICTIVE_BACK_DURATION_MS = 300
