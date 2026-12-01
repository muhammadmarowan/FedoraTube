package com.fedoratube.org.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fedoratube.org.ui.components.shared.FlowLogo

private const val HERO_ICON_SHARE = 0.48f
private const val LOGO_SHARE = 0.52f
private const val ENTRY_SCALE_FROM = 0.85f

/**
 * Modern squircle badge representing the current setup step with subtle glass border and accent glow.
 */
@Composable
internal fun OnboardingHero(
    step: OnboardingStep,
    fromStep: OnboardingStep,
    size: Dp,
    modifier: Modifier = Modifier,
    petals: Float = 0f,
) {
    val entry = remember(step) { Animatable(if (step == fromStep) 1f else 0f) }
    LaunchedEffect(step) {
        if (step != fromStep) {
            entry.animateTo(1f, animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val cornerRadius = (size * 0.28f)

    Box(
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    val scale = ENTRY_SCALE_FROM + (1f - ENTRY_SCALE_FROM) * entry.value
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.5f + 0.5f * entry.value
                },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(size),
            shape = RoundedCornerShape(cornerRadius),
            color = Color.Transparent,
            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        ) {
            Box(
                modifier =
                    Modifier
                        .background(
                            Brush.linearGradient(
                                colors =
                                    listOf(
                                        primary.copy(alpha = 0.22f),
                                        primary.copy(alpha = 0.08f),
                                    ),
                            ),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                HeroMark(step = step, tint = primary)
            }
        }
    }
}

@Composable
private fun HeroMark(
    step: OnboardingStep,
    tint: Color,
) {
    val icon =
        when (step) {
            OnboardingStep.WELCOME -> null
            OnboardingStep.INTERESTS -> Icons.Outlined.Interests
            OnboardingStep.ALERTS -> Icons.Outlined.NotificationsActive
            OnboardingStep.READY -> Icons.Rounded.Check
        }
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.fillMaxWidth(HERO_ICON_SHARE).aspectRatio(1f),
        )
    } else {
        FlowLogo(Modifier.fillMaxWidth(LOGO_SHARE))
    }
}

/**
 * Clean ambient radial glow backdrop for onboarding screens, replacing legacy polygon shapes.
 */
internal fun Modifier.onboardingBackdrop(
    fromStep: OnboardingStep,
    step: OnboardingStep,
    color: Color,
    progress: () -> Float,
): Modifier =
    drawWithCache {
        val topGlow =
            Brush.radialGradient(
                colors =
                    listOf(
                        color.copy(alpha = 0.14f),
                        color.copy(alpha = 0.04f),
                        Color.Transparent,
                    ),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.maxDimension * 0.72f,
            )
        val bottomGlow =
            Brush.radialGradient(
                colors =
                    listOf(
                        color.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                center = Offset(size.width * 0.15f, size.height * 0.92f),
                radius = size.maxDimension * 0.55f,
            )
        onDrawBehind {
            drawRect(brush = topGlow)
            drawRect(brush = bottomGlow)
        }
    }

internal val HeroSmall: Dp = 52.dp
internal val HeroLarge: Dp = 180.dp
internal val HeroReady: Dp = 84.dp
internal val HeroSide: Dp = 96.dp
