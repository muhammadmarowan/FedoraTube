package com.fedoratube.org.ui.components.videoplayer.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.shared.FlowLoadingIndicator
import com.fedoratube.org.ui.components.shared.LiquidGlassDefaults
import com.fedoratube.org.ui.components.shared.pressScale
import com.fedoratube.org.ui.theme.PlayerScrimAffordance
import com.fedoratube.org.ui.theme.PlayerScrimContent
import com.fedoratube.org.ui.theme.PlayerScrimContentDisabled

private enum class TransportIcon { Buffering, Replay, Pause, Play }

private val PlayPauseButtonSize = 62.dp
private val PlayPauseIconSize = 34.dp
private val BufferingIndicatorSlot = 42.dp
private val SkipButtonSize = 46.dp
private val SkipIconSize = 26.dp

/** Breathing room kept at each end, so the outer button never touches the player edge. */
private val TransportEdgeInset = 8.dp

/**
 * Previous / play-pause / next.
 *
 * [showSkipButtons] is false when the setting hides them, and during the initial load, when the
 * queue is not yet known well enough for skipping to mean anything. The play button always stays,
 * so the loading spinner has a home.
 *
 * [isLayerVisible] gates the buffering indicator: the controls stay composed behind the video while
 * hidden, and a morphing indicator nobody can see still costs a frame every frame.
 */
@Composable
internal fun PlayerTransportControls(
    isPlaying: Boolean,
    hasEnded: Boolean,
    showBufferingSpinner: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    showSkipButtons: Boolean,
    showFrameStep: Boolean,
    actions: PlayerControlActions,
    modifier: Modifier = Modifier,
    isLayerVisible: () -> Boolean = { true },
) {
    val showIndicator by remember(showBufferingSpinner, isLayerVisible) {
        derivedStateOf { showBufferingSpinner && isLayerVisible() }
    }
    val haptics = LocalHapticFeedback.current
    val iconSwapSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val buttonCount = 1 + (if (showSkipButtons) 2 else 0) + (if (showFrameStep) 2 else 0)
        val rowLayout =
            transportRowLayout(
                availableWidth = maxWidth - TransportEdgeInset * 2,
                contentWidth = PlayPauseButtonSize + SkipButtonSize * (buttonCount - 1),
                gaps = buttonCount - 1,
            )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(rowLayout.spacing),
            modifier =
                Modifier.graphicsLayer {
                    scaleX = rowLayout.scale
                    scaleY = rowLayout.scale
                },
        ) {
            if (showSkipButtons) {
                SkipButton(
                    onClick = actions.onPrevious,
                    enabled = hasPrevious,
                    icon = IosIcons.BackwardEndFill,
                    contentDescription = stringResource(R.string.previous_video),
                )
            }

            if (showFrameStep) {
                SkipButton(
                    onClick = { actions.onStepFrame(false) },
                    enabled = true,
                    icon = IosIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.previous_frame),
                )
            }

            val playPauseInteractionSource = remember { MutableInteractionSource() }
            Box(
                modifier =
                    Modifier
                        .size(PlayPauseButtonSize)
                        .pressScale(playPauseInteractionSource, pressedScale = 0.88f)
                        .clip(CircleShape)
                        .background(LiquidGlassDefaults.mediaOverlayColor(alpha = 0.60f))
                        .background(
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        Color.White.copy(alpha = 0.16f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.16f),
                                    ),
                            ),
                        )
                        .border(LiquidGlassDefaults.mediaOverlayBorder(width = 0.9.dp), CircleShape)
                        .clickable(
                            interactionSource = playPauseInteractionSource,
                            indication = ripple(bounded = true, color = Color.White),
                            role = Role.Button,
                            onClick = {
                                haptics.performHapticFeedback(
                                    if (isPlaying) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                                )
                                actions.onPlayPause()
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                val transportIcon =
                    when {
                        showIndicator -> TransportIcon.Buffering
                        hasEnded -> TransportIcon.Replay
                        isPlaying -> TransportIcon.Pause
                        else -> TransportIcon.Play
                    }
                AnimatedContent(
                    targetState = transportIcon,
                    transitionSpec = {
                        (scaleIn(iconSwapSpec, initialScale = 0.7f) + fadeIn(iconSwapSpec)) togetherWith
                            (scaleOut(iconSwapSpec, targetScale = 0.7f) + fadeOut(iconSwapSpec))
                    },
                    label = "transportIcon",
                ) { icon ->
                    if (icon == TransportIcon.Buffering) {
                        FlowLoadingIndicator(modifier = Modifier.size(BufferingIndicatorSlot))
                    } else {
                        Icon(
                            imageVector =
                                when (icon) {
                                    TransportIcon.Replay -> IosIcons.ArrowCounterClockwise
                                    TransportIcon.Pause -> IosIcons.PauseFill
                                    else -> IosIcons.PlayFill
                                },
                            contentDescription =
                                when (icon) {
                                    TransportIcon.Replay -> stringResource(R.string.player_replay)
                                    TransportIcon.Pause -> stringResource(R.string.pause)
                                    else -> stringResource(R.string.play)
                                },
                            tint = PlayerScrimContent,
                            modifier = Modifier.size(PlayPauseIconSize),
                        )
                    }
                }
            }

            if (showFrameStep) {
                SkipButton(
                    onClick = { actions.onStepFrame(true) },
                    enabled = true,
                    icon = IosIcons.ChevronRight,
                    contentDescription = stringResource(R.string.next_frame),
                )
            }

            if (showSkipButtons) {
                SkipButton(
                    onClick = actions.onNext,
                    enabled = hasNext,
                    icon = IosIcons.ForwardEndFill,
                    contentDescription = stringResource(R.string.next_video),
                )
            }
        }
    }
}

@Composable
private fun SkipButton(
    onClick: () -> Unit,
    enabled: Boolean,
    icon: ImageVector,
    contentDescription: String,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        modifier =
            Modifier
                .size(SkipButtonSize)
                .pressScale(interactionSource, pressedScale = 0.82f),
        interactionSource = interactionSource,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) PlayerScrimContent else PlayerScrimContentDisabled,
            modifier = Modifier.size(SkipIconSize),
        )
    }
}
