package com.fedoratube.org.ui.startup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val SplashBackground = Color(0xFF0F0F0F)
private val SplashBrand = Color(0xFF0072EF)
private val SplashLineTrack = Color(0xFFFFFFFF)

// Choreography, modelled on the YouTube launch splash: the rounded emblem holds at full size, snaps
// down to a smaller badge, the badge dissolves, and the play mark slides left while a thin
// progress line unfolds to the right and fills with brand colour before the app fades in.
private const val BIG_HOLD_END_MS = 1020
private const val SHRINK_END_MS = 1160
private const val SMALL_HOLD_END_MS = 1280
private const val BADGE_FADE_MS = 170
private const val LINE_FADE_IN_MS = 70
private const val MORPH_END_MS = 1760
private const val FILL_START_MS = 1430
private const val FILL_END_MS = 1710
private const val TOTAL_MS = MORPH_END_MS
private const val FADE_OUT_MS = 200
private const val MAX_READY_WAIT_MS = 1_500L
private const val READY_POLL_MS = 40L
private const val LINE_FILL_PORTION = 0.33f

// The platform splash draws `ic_splash_logo` (a 108dp viewport with a 56 x 36 badge, 10dp corner
// radius, 12 x 14 play mark offset 2 units right of centre) inside a 288dp icon view, so the badge
// arrives on screen at 288 / 108 = 2.667x those numbers. The opening badge below reproduces that
// geometry exactly; that is what makes the handover from the system splash invisible.
private const val PLATFORM_ICON_SCALE = 288f / 108f
private val BigWidth = (56f * PLATFORM_ICON_SCALE).dp
private val BigHeight = (36f * PLATFORM_ICON_SCALE).dp
private val BigCorner = (10f * PLATFORM_ICON_SCALE).dp
private val BigPlayWidth = (12f * PLATFORM_ICON_SCALE).dp
private val BigPlayHeight = (14f * PLATFORM_ICON_SCALE).dp
private const val BADGE_PLAY_OFFSET_RATIO = 2f / 56f

// The shrink target keeps the same badge proportions (56 : 36) at 102dp wide.
private val SmallWidth = 102.dp
private val SmallHeight = 102.dp * (36f / 56f)
private val SmallCorner = SmallWidth * (10f / 56f)
private val SmallPlayWidth = SmallWidth * (12f / 56f)
private val SmallPlayHeight = SmallWidth * (14f / 56f)
private val LinePlayWidth = 16.dp
private val LinePlayHeight = 17.dp
private val LineThickness = 5.dp
private val LineGap = 10.dp
private val LineLength = 198.dp

private fun lerp(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction

private fun lerp(start: Dp, stop: Dp, fraction: Float): Dp = Dp(lerp(start.value, stop.value, fraction))

private fun fraction(ms: Float, start: Float, end: Float): Float = ((ms - start) / (end - start)).coerceIn(0f, 1f)

/**
 * Full-screen launch splash drawn over the app while it settles. Its first frame mirrors the
 * platform splash badge, and [onOverlayDrawn] releases the platform splash only after that frame is
 * committed, so the two cross over without a flash or a second, differently sized logo.
 * [isContentReady] lets the finished loader line wait for the first real screen before fading,
 * capped so a stalled start never hides the app for long. [onFinished] fires once the overlay is
 * gone and the app is on screen.
 */
@Composable
fun SplashOverlay(
    isContentReady: () -> Boolean,
    onOverlayDrawn: () -> Unit = {},
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val timeline = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }
    var visible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        // Hold frame 0 (the platform-matching badge) until it is actually on screen, then hand over.
        // Two frames give the first draw a full traversal to commit before the system splash lifts.
        withFrameNanos { }
        withFrameNanos { }
        onOverlayDrawn()
        timeline.animateTo(1f, tween(TOTAL_MS, easing = LinearEasing))
        var waited = 0L
        while (!isContentReady() && waited < MAX_READY_WAIT_MS) {
            delay(READY_POLL_MS)
            waited += READY_POLL_MS
        }
        exit.animateTo(0f, tween(FADE_OUT_MS, easing = FastOutSlowInEasing))
        visible = false
        onFinished()
    }

    if (!visible) return

    val ms = timeline.value * TOTAL_MS

    val shrink = FastOutSlowInEasing.transform(fraction(ms, BIG_HOLD_END_MS.toFloat(), SHRINK_END_MS.toFloat()))
    val badgeWidth = lerp(BigWidth, SmallWidth, shrink)
    val badgeHeight = lerp(BigHeight, SmallHeight, shrink)
    val badgeCorner = lerp(BigCorner, SmallCorner, shrink)
    val badgePlayWidth = lerp(BigPlayWidth, SmallPlayWidth, shrink)
    val badgePlayHeight = lerp(BigPlayHeight, SmallPlayHeight, shrink)
    val badgeAlpha =
        1f - fraction(ms, SMALL_HOLD_END_MS.toFloat(), (SMALL_HOLD_END_MS + BADGE_FADE_MS).toFloat())

    val morph =
        LinearOutSlowInEasing.transform(fraction(ms, SMALL_HOLD_END_MS.toFloat(), MORPH_END_MS.toFloat()))
    val lineWidth = LineLength * morph
    val linePlayWidth = lerp(SmallPlayWidth, LinePlayWidth, morph)
    val linePlayHeight = lerp(SmallPlayHeight, LinePlayHeight, morph)
    val lineGap = LineGap * morph
    val lineAlpha = fraction(ms, SMALL_HOLD_END_MS.toFloat(), (SMALL_HOLD_END_MS + LINE_FADE_IN_MS).toFloat())
    val fillFraction =
        LINE_FILL_PORTION *
            LinearOutSlowInEasing.transform(fraction(ms, FILL_START_MS.toFloat(), FILL_END_MS.toFloat()))

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exit.value }
                .background(SplashBackground),
        contentAlignment = Alignment.Center,
    ) {
        // Collapsed loader: play mark slides left as the centred row widens and the line fills.
        if (ms >= SMALL_HOLD_END_MS) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { alpha = lineAlpha },
            ) {
                PlayMark(width = linePlayWidth, height = linePlayHeight)
                Spacer(modifier = Modifier.width(lineGap))
                if (lineWidth > 0.dp) {
                    Box(
                        modifier =
                            Modifier
                                .width(lineWidth)
                                .height(LineThickness)
                                .clip(RoundedCornerShape(50))
                                .background(SplashLineTrack),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fillFraction)
                                    .clip(RoundedCornerShape(50))
                                    .background(SplashBrand),
                        )
                    }
                }
            }
        }

        // Badge stage, drawn over the loader while it dissolves.
        if (badgeAlpha > 0f) {
            Box(
                modifier =
                    Modifier
                        .graphicsLayer { alpha = badgeAlpha }
                        .size(width = badgeWidth, height = badgeHeight)
                        .clip(RoundedCornerShape(badgeCorner))
                        .background(SplashBrand),
                contentAlignment = Alignment.Center,
            ) {
                PlayMark(
                    width = badgePlayWidth,
                    height = badgePlayHeight,
                    modifier = Modifier.offset(x = badgeWidth * BADGE_PLAY_OFFSET_RATIO),
                )
            }
        }
    }
}

@Composable
private fun PlayMark(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width, height)) {
        val triangle =
            Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(0f, size.height)
                close()
            }
        drawPath(triangle, color = Color.White)
    }
}
