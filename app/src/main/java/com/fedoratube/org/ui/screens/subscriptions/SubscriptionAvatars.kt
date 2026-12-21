package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.data.model.Channel
import com.fedoratube.org.ui.components.shared.ChannelAvatarImage
import com.fedoratube.org.ui.components.shared.ChannelGroupBadge
import com.fedoratube.org.ui.components.shared.flowArtistShape
import com.fedoratube.org.ui.components.shared.titleMarquee

private val AvatarItemWidth = 68.dp
private val AvatarSize = 56.dp
private val BadgeOffset = 2.dp
private val BadgeIconSize = 12.dp
private val BadgePadding = 4.dp
private val LabelSpacing = 4.dp

/**
 * Music subscriptions wear the artist shape used across the music surfaces; video channels stay
 * circular, so the two kinds stay distinguishable before the label is read.
 */
@Composable
internal fun subscriptionAvatarShape(isMusic: Boolean): Shape = CircleShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChannelAvatarItem(
    channel: Channel,
    selected: Boolean = false,
    hasSelection: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    val cardShape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "avatarPressScale",
    )
    val itemAlpha by animateFloatAsState(
        targetValue = if (hasSelection && !selected) 0.42f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "avatarDimAlpha",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 180),
        label = "avatarLabelColor",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .width(AvatarItemWidth)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    alpha = itemAlpha
                }
                .clip(cardShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                    onLongClick = onLongClick?.let { longClick ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            longClick()
                        }
                    },
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier.size(AvatarSize),
            contentAlignment = Alignment.Center,
        ) {
            ChannelAvatarImage(
                url = channel.thumbnailUrl,
                contentDescription = channel.name,
                modifier =
                    Modifier
                        .size(AvatarSize)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .then(
                            if (selected) {
                                Modifier.border(2.5.dp, Color.White, shape)
                            } else {
                                Modifier
                            },
                        ),
            )
            ChannelGroupBadge(channelId = channel.id)
            if (channel.isMusic) {
                ChannelTypeBadge(
                    icon = Icons.Default.MusicNote,
                    contentDescription = stringResource(R.string.subscriptions_music_badge_cd),
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = BadgeOffset, y = BadgeOffset),
                )
            }
        }
        Spacer(modifier = Modifier.height(LabelSpacing))
        Box(
            modifier =
                Modifier
                    .width(AvatarItemWidth)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush =
                                Brush.horizontalGradient(
                                    0.78f to Color.Black,
                                    1.0f to Color.Transparent,
                                ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = channel.name,
                style =
                    if (selected) {
                        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                color = labelColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun AllSubscriptionsAvatarItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(AvatarItemWidth),
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(AvatarSize),
            shape = CircleShape,
            color = Color(0xFF222222),
            contentColor = Color(0xFF3EA6FF),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.view_all_button_label),
                    style =
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = Color(0xFF3EA6FF),
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ChannelTypeBadge(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        tonalElevation = BadgeOffset,
    ) {
        Box(
            modifier = Modifier.padding(BadgePadding),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(BadgeIconSize),
            )
        }
    }
}
