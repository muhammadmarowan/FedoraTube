package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.data.model.Channel

private val RowHorizontalPadding = 12.dp
private val AvatarSpacing = 6.dp
private val AvatarRowTopPadding = 2.dp

@Composable
internal fun SubscriptionsQuickAccessRow(
    channels: List<Channel>,
    selectedChannelId: String? = null,
    onChannelClick: (Channel) -> Unit,
    onChannelLongClick: ((Channel) -> Unit)? = null,
    onViewAllClick: () -> Unit,
    onMusicClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val hasSelection = selectedChannelId != null
    val selectedChannel = remember(channels, selectedChannelId) { channels.firstOrNull { it.id == selectedChannelId } }

    val allButtonInteraction = remember { MutableInteractionSource() }
    val isAllPressed by allButtonInteraction.collectIsPressedAsState()
    val allScale by animateFloatAsState(
        targetValue = if (isAllPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "allBtnScale",
    )

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding =
                    PaddingValues(
                        start = RowHorizontalPadding,
                        end = 8.dp,
                        top = AvatarRowTopPadding,
                    ),
                horizontalArrangement = Arrangement.spacedBy(AvatarSpacing),
            ) {
                items(channels, key = { it.id }) { channel ->
                    ChannelAvatarItem(
                        channel = channel,
                        selected = channel.id == selectedChannelId,
                        hasSelection = hasSelection,
                        onClick = { onChannelClick(channel) },
                        onLongClick = onChannelLongClick?.let { { it(channel) } },
                    )
                }
            }

            // Authentic YouTube pinned "All" text button on the right
            Box(
                modifier =
                    Modifier
                        .padding(top = AvatarRowTopPadding + 18.dp, end = 12.dp, start = 4.dp)
                        .graphicsLayer {
                            scaleX = allScale
                            scaleY = allScale
                        }
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = allButtonInteraction,
                            indication = ripple(bounded = false, radius = 24.dp),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onViewAllClick()
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.view_all_button_label),
                    style =
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.5.sp,
                            color = Color(0xFF3EA6FF),
                        ),
                )
            }
        }

        // Authentic YouTube "Visit channel" action pill that smoothly expands when a channel avatar is active
        AnimatedVisibility(
            visible = selectedChannel != null && onChannelLongClick != null,
            enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(200)),
            exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140)),
        ) {
            selectedChannel?.let { channel ->
                val visitInteraction = remember { MutableInteractionSource() }
                val isVisitPressed by visitInteraction.collectIsPressedAsState()
                val visitScale by animateFloatAsState(
                    targetValue = if (isVisitPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "visitChannelScale",
                )

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = RowHorizontalPadding, end = RowHorizontalPadding, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .graphicsLayer {
                                    scaleX = visitScale
                                    scaleY = visitScale
                                }
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF272727))
                                .clickable(
                                    interactionSource = visitInteraction,
                                    indication = ripple(bounded = true, color = Color.White),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onChannelLongClick?.invoke(channel)
                                    },
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.visit_channel),
                            style =
                                MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = Color.White,
                                ),
                        )
                    }
                }
            }
        }
    }
}
