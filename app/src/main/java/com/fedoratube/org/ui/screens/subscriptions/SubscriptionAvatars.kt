package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (selected) 2.5.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarBorderWidth",
    )
    val animatedPadding by animateDpAsState(
        targetValue = if (selected) 3.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarPadding",
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (selected) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "avatarScale",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .width(AvatarItemWidth)
                .clickable(
                    onClick = onClick,
                ),
    ) {
        Box(
            modifier =
                Modifier
                    .size(AvatarSize)
                    .then(
                        if (animatedBorderWidth > 0.dp) {
                            Modifier
                                .border(
                                    width = animatedBorderWidth,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = shape,
                                )
                                .padding(animatedPadding)
                        } else {
                            Modifier
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            ChannelAvatarImage(
                url = channel.thumbnailUrl,
                contentDescription = channel.name,
                modifier =
                    Modifier
                        .size(AvatarSize)
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                        }
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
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
                        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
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
