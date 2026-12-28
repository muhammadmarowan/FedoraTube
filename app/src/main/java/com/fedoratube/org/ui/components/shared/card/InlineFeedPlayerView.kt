package com.fedoratube.org.ui.components.shared.card

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import com.fedoratube.org.player.feed.FeedPlaybackManager
import com.fedoratube.org.ui.components.icons.IosIcons
import kotlin.math.roundToInt

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

/**
 * Inline video player overlay for home feed cards (YouTube style) with interactive timeline scrubber.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun InlineFeedPlayerView(
    thumbnailUrl: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isMuted by FeedPlaybackManager.isMuted.collectAsState()
    val isPlaying by FeedPlaybackManager.isPlaying.collectAsState()
    val isFirstFrameRendered by FeedPlaybackManager.isFirstFrameRendered.collectAsState()
    val isReadyToPlay by FeedPlaybackManager.isReadyToPlay.collectAsState()
    val isLive by FeedPlaybackManager.isLive.collectAsState()
    val currentPositionMs by FeedPlaybackManager.currentPositionMs.collectAsState()
    val durationMs by FeedPlaybackManager.durationMs.collectAsState()

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val naturalFraction = if (isLive) {
        1f
    } else if (durationMs > 0) {
        (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val effectiveFraction = if (isScrubbing) scrubFraction else naturalFraction
    val scrubPositionMs = (effectiveFraction * durationMs).toLong()

    val videoAlpha by animateFloatAsState(
        targetValue = if (isReadyToPlay) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "feedVideoFadeIn",
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (isReadyToPlay) {
            val ambientTransition = rememberInfiniteTransition(label = "feedAmbientPulse")
            val ambientAlpha by ambientTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 0.82f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3200, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "ambientAlpha",
            )
            // Drawn in drawBehind so animation never triggers Compose recomposition at 120Hz
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1E2633).copy(alpha = ambientAlpha),
                                    Color(0xFF0E1218).copy(alpha = ambientAlpha * 0.9f),
                                    Color(0xFF050608),
                                ),
                            ),
                        )
                    },
            )
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    player = FeedPlaybackManager.getPlayer(ctx)
                    keepScreenOn = true
                }
            },
            update = { view ->
                val player = FeedPlaybackManager.getPlayer(context)
                if (view.player != player) {
                    view.player = player
                }
                view.keepScreenOn = isPlaying || isReadyToPlay
            },
            modifier = Modifier.fillMaxSize().clipToBounds().graphicsLayer { alpha = videoAlpha },
        )

        if (isReadyToPlay) {
            val doubleTapSeekSeconds by remember(context) {
                com.fedoratube.org.data.local.PlayerPreferences(context).doubleTapSeekSeconds
            }.collectAsStateWithLifecycle(initialValue = 10)
            var seekOverlaySeq by remember { mutableStateOf(0) }
            var showSeekOverlay by remember { mutableStateOf(false) }

            androidx.compose.runtime.LaunchedEffect(seekOverlaySeq) {
                if (seekOverlaySeq > 0) {
                    showSeekOverlay = true
                    kotlinx.coroutines.delay(550)
                    showSeekOverlay = false
                }
            }

            // Seek-forward feedback overlay animation (like inside player)
            androidx.compose.animation.AnimatedVisibility(
                visible = showSeekOverlay,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.85f),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 1.08f),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = IosIcons.ForwardFill,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "+${doubleTapSeekSeconds}s",
                        color = Color.White,
                        style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Top right Android-style controls: Mute + Fast-forward
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FeedOverlayGlassButton(
                    icon = if (isMuted) IosIcons.SpeakerSlashFill else IosIcons.SpeakerWaveFill,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    onClick = { FeedPlaybackManager.toggleMute() },
                )

                if (!isLive && durationMs > 0) {
                    FeedOverlayGlassButton(
                        icon = IosIcons.ForwardFill,
                        contentDescription = "Fast forward",
                        onClick = {
                            val target = (currentPositionMs + doubleTapSeekSeconds * 1000L).coerceAtMost(durationMs)
                            FeedPlaybackManager.seekTo(target)
                            seekOverlaySeq += 1
                        },
                    )
                }
            }

            // Bottom interactive timeline / scrubber
            if (isLive || durationMs > 0) {
                val gestureModifier = if (!isLive && durationMs > 0) {
                    Modifier
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (size.width > 0 && durationMs > 0) {
                                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                                    val target = (frac * durationMs).toLong()
                                    FeedPlaybackManager.seekTo(target)
                                }
                            }
                        }
                        .pointerInput(durationMs) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isScrubbing = true
                                    if (size.width > 0) {
                                        scrubFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                    }
                                },
                                onDragEnd = {
                                    if (durationMs > 0) {
                                        val target = (scrubFraction * durationMs).toLong()
                                        FeedPlaybackManager.seekTo(target)
                                    }
                                    isScrubbing = false
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    if (size.width > 0) {
                                        scrubFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                    }
                                },
                            )
                        }
                } else Modifier

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .height(36.dp)
                        .then(gestureModifier),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val trackWidthPx = constraints.maxWidth.toFloat()
                    val trackHeight = if (isScrubbing) 4.dp else 3.dp
                    val liveRed = Color(0xFFFF0033)
                    val themeBlue = Color(0xFF00A3FF)
                    val activeTrackColor = if (isLive) liveRed else themeBlue

                    // Floating timestamp badge while scrubbing: "01:23 / 05:40"
                    if (isScrubbing) {
                        val bubbleOffsetXPx = with(density) {
                            (scrubFraction * trackWidthPx - 50.dp.toPx()).coerceIn(
                                8.dp.toPx(),
                                (trackWidthPx - 108.dp.toPx()).coerceAtLeast(8.dp.toPx()),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(bubbleOffsetXPx.roundToInt(), with(density) { -38.dp.roundToPx() }) }
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.85f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${formatTime(scrubPositionMs)} / ${formatTime(durationMs)}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    // Background track flush at the absolute bottom edge with 0 gap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackHeight)
                            .align(Alignment.BottomStart)
                            .background(Color.White.copy(alpha = 0.35f)),
                    )

                    // Played / Scrubbed track flush at the bottom edge in Theme Blue
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = effectiveFraction.coerceIn(0f, 1f))
                            .height(trackHeight)
                            .align(Alignment.BottomStart)
                            .background(activeTrackColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedOverlayGlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.60f))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = Color.White),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
    }
}
