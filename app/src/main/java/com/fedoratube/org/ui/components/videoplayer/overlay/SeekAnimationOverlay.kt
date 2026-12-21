package com.fedoratube.org.ui.components.videoplayer.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.fedoratube.org.data.local.DoubleTapSeekZone
import com.fedoratube.org.ui.theme.PlayerScrimContent

private const val SEEK_WASH_PEAK_ALPHA = 0.18f
private const val SEEK_WASH_SETTLED_ALPHA = 0.10f

/**
 * Feedback for a double-tap seek.
 *
 * The zone wash is the only reaction: a soft circle expands into the tapped zone and settles
 * while the seek is active. There is no chasing chevron and no "+10s" label under it—the old
 * version read as jitter; the wash reads as "this side reacted".
 */
@Composable
internal fun SeekAnimationOverlay(
    showSeekBack: Boolean,
    showSeekForward: Boolean,
    seekSeconds: Int = 10,
    zoneFraction: Float = DoubleTapSeekZone.NORMAL.sideFraction,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        SeekZoneWash(
            visible = showSeekBack,
            forward = false,
            pulseKey = seekSeconds,
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(zoneFraction),
        )

        SeekZoneWash(
            visible = showSeekForward,
            forward = true,
            pulseKey = seekSeconds,
            modifier =
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(zoneFraction),
        )
    }
}

/**
 * The tinted zone that flashes behind a double-tap seek.
 *
 * The alpha rises, settles, and holds while the indicator is visible. A repeated tap retriggers
 * the pulse through [pulseKey], so the wash restarts instead of continuing the old animation.
 */
@Composable
private fun SeekZoneWash(
    visible: Boolean,
    forward: Boolean,
    pulseKey: Int,
    modifier: Modifier = Modifier,
) {
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(visible, pulseKey) {
        if (visible) {
            alpha.snapTo(0f)
            alpha.animateTo(SEEK_WASH_PEAK_ALPHA, tween(140, easing = FastOutSlowInEasing))
            alpha.animateTo(SEEK_WASH_SETTLED_ALPHA, tween(260, easing = FastOutSlowInEasing))
        } else {
            alpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
        }
    }

    Canvas(modifier = modifier.graphicsLayer { this.alpha = alpha.value }) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val radius = w / 2f + (h * h) / (8f * w)
        val centerX = if (forward) radius else w - radius

        clipRect(left = 0f, top = 0f, right = w, bottom = h) {
            drawCircle(
                color = PlayerScrimContent,
                radius = radius,
                center = Offset(centerX, h / 2f),
            )
        }
    }
}
