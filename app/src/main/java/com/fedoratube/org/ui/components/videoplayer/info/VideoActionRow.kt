package com.fedoratube.org.ui.components.videoplayer.info

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.data.model.VideoCollaborator
import com.fedoratube.org.ui.components.shared.ChannelAvatarStack
import com.fedoratube.org.ui.components.shared.FlowSubscribeButton
import com.fedoratube.org.ui.components.shared.FlowSubscribeButtonSize
import com.fedoratube.org.utils.formatViewCount

private val ActionSpacing = 8.dp
private val ActionIconSize = 20.dp
private val ActionContentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)

/**
 * The action buttons under a video.
 *
 * Each one is a real Material 3 button rather than a tinted `Surface`, so it carries the shape
 * morph on press and the checked shape on a state it owns. The like/dislike pair is one connected
 * group: the two belong to a single choice, and the group draws the seam the hand-rolled divider
 * used to stand in for.
 */
@Composable
internal fun VideoActionRow(
    likeState: String,
    likeCount: Long? = null,
    dislikeCount: Long?,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onSaveClick: () -> Unit,
    onWatchLaterClick: () -> Unit = {},
    isWatchLater: Boolean = false,
    onCopyLinkClick: () -> Unit = {},
    onCopyLinkAtTimeClick: () -> Unit = {},
    isSaved: Boolean = false,
    isDownloaded: Boolean = false,
    onNoteClick: (() -> Unit)? = null,
    hasNote: Boolean = false,
    isDeviceFile: Boolean = false,
    avatarUrls: List<String> = emptyList(),
    channelName: String = "",
    onChannelClick: () -> Unit = {},
    isSubscribed: Boolean = false,
    isNotificationsEnabled: Boolean = false,
    onSubscribeClick: () -> Unit = {},
    onUnsubscribeClick: () -> Unit = {},
    onNotificationChange: (Boolean) -> Unit = {},
    collaborators: List<VideoCollaborator> = emptyList(),
    subscribedCollaboratorIds: Set<String> = emptySet(),
    onCollaboratorsClick: () -> Unit = {},
    isFocusMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(ActionSpacing),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (!isDeviceFile) {
            item(key = "channel_bar_merged") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = !isDeviceFile) { onChannelClick() },
                    ) {
                        com.fedoratube.org.ui.components.shared.ChannelAvatarStack(
                            urls = avatarUrls,
                            contentDescription = channelName,
                            avatarSize = 36.dp,
                        )
                    }
                    if (collaborators.size > 1) {
                        com.fedoratube.org.ui.components.shared.FlowSubscribeButton(
                            size = com.fedoratube.org.ui.components.shared.FlowSubscribeButtonSize.Compact,
                            isSubscribed = collaborators.any { it.channelId in subscribedCollaboratorIds },
                            onSubscribeClick = onCollaboratorsClick,
                            onSubscribedClick = onCollaboratorsClick,
                            showSubscribedLabel = false,
                            showSubscribeLabel = true,
                        )
                    } else {
                        com.fedoratube.org.ui.components.shared.FlowSubscribeButton(
                            size = com.fedoratube.org.ui.components.shared.FlowSubscribeButtonSize.Compact,
                            isSubscribed = isSubscribed,
                            isNotificationsEnabled = isNotificationsEnabled,
                            onSubscribeClick = onSubscribeClick,
                            onUnsubscribeClick = onUnsubscribeClick,
                            onNotificationChange = onNotificationChange,
                            showSubscribedLabel = false,
                            showSubscribeLabel = true,
                        )
                    }
                }
            }
        }

        if (isDeviceFile) {
            deviceFileActions(onShareClick)
            return@LazyRow
        }

        item(key = "action_watch_later") {
            ActionToggle(
                icon =
                    if (isWatchLater) {
                        com.fedoratube.org.ui.components.icons.IosIcons.ClockFill
                    } else {
                        com.fedoratube.org.ui.components.icons.IosIcons.Clock
                    },
                label = stringResource(R.string.watch_later),
                checked = isWatchLater,
                onCheckedChange = onWatchLaterClick,
            )
        }

        item(key = "action_download") {
            ActionToggle(
                icon =
                    if (isDownloaded) {
                        com.fedoratube.org.ui.components.icons.IosIcons.CheckmarkCircleFill
                    } else {
                        com.fedoratube.org.ui.components.icons.IosIcons.ArrowDownCircle
                    },
                label = if (isDownloaded) stringResource(R.string.downloaded) else stringResource(R.string.download),
                checked = isDownloaded,
                enabled = !isDownloaded,
                onCheckedChange = {
                    if (!isDownloaded) {
                        onDownloadClick()
                    }
                },
            )
        }

        item(key = "action_share") {
            ActionButton(
                icon = com.fedoratube.org.ui.components.icons.IosIcons.ShareIos,
                label = stringResource(R.string.share),
                onClick = onShareClick,
            )
        }

        item(key = "action_save") {
            ActionToggle(
                icon =
                    if (isSaved) {
                        com.fedoratube.org.ui.components.icons.IosIcons.BookmarkFill
                    } else {
                        com.fedoratube.org.ui.components.icons.IosIcons.Bookmark
                    },
                label = if (isSaved) stringResource(R.string.saved) else stringResource(R.string.save),
                checked = isSaved,
                onCheckedChange = onSaveClick,
            )
        }

        if (onNoteClick != null) {
            item(key = "action_note") {
                ActionToggle(
                    icon = if (hasNote) Icons.Filled.StickyNote2 else Icons.Outlined.StickyNote2,
                    label = stringResource(if (hasNote) R.string.note_title else R.string.note_add),
                    checked = hasNote,
                    onCheckedChange = onNoteClick,
                )
            }
        }
    }
}

/** A file on the device has no likes, link or download; it can be shared. */
private fun LazyListScope.deviceFileActions(
    onShareClick: () -> Unit,
) {
    item {
        ActionButton(
            icon = com.fedoratube.org.ui.components.icons.IosIcons.ShareIos,
            label = stringResource(R.string.share),
            onClick = onShareClick,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SegmentedLikeDislikeButton(
    likeState: String,
    likeCount: Long? = null,
    dislikeCount: Long?,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isLiked = likeState == LIKED
    val isDisliked = likeState == DISLIKED

    androidx.compose.foundation.layout.Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        ToggleButton(
            checked = isLiked,
            onCheckedChange = {
                haptics.performHapticFeedback(if (isLiked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onLikeClick()
            },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            colors = actionToggleColors(),
            contentPadding = ActionContentPadding,
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = stringResource(R.string.like),
                modifier = Modifier.size(ActionIconSize),
            )
        }

        ToggleButton(
            checked = isDisliked,
            onCheckedChange = {
                haptics.performHapticFeedback(if (isDisliked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onDislikeClick()
            },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            colors = actionToggleColors(),
            contentPadding = ActionContentPadding,
        ) {
            Icon(
                imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                contentDescription = stringResource(R.string.player_action_dislike),
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

/** An action that turns something on and stays on, like Saved or Downloaded. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActionToggle(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isDark = com.fedoratube.org.ui.components.shared.LiquidGlassDefaults.isDarkSurface()
    val border =
        if (checked) {
            androidx.compose.foundation.BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            com.fedoratube.org.ui.components.shared.LiquidGlassDefaults.borderStroke(isDark = isDark, width = 0.75.dp)
        }
    ToggleButton(
        checked = checked,
        enabled = enabled,
        onCheckedChange = {
            if (enabled) {
                haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.Confirm)
                onCheckedChange()
            }
        },
        shapes = actionToggleShapes(),
        colors = actionToggleColors(),
        border = border,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = Modifier.size(38.dp),
    ) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(ActionIconSize))
    }
}

/** An action that happens once and holds no state. */
@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    haptic: HapticFeedbackType = HapticFeedbackType.Confirm,
) {
    val haptics = LocalHapticFeedback.current
    val isDark = com.fedoratube.org.ui.components.shared.LiquidGlassDefaults.isDarkSurface()
    com.fedoratube.org.ui.components.shared.LiquidGlassCircleButton(
        onClick = {
            haptics.performHapticFeedback(haptic)
            onClick()
        },
        size = 38.dp,
        containerColor = com.fedoratube.org.ui.components.shared.LiquidGlassDefaults.cardColor(isDark),
        border = com.fedoratube.org.ui.components.shared.LiquidGlassDefaults.borderStroke(isDark = isDark, width = 0.75.dp),
        rippleColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(ActionIconSize),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Unchanged wrapper so the Shorts action column keeps its current chip look. */
@Composable
internal fun ActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) = ActionButton(icon = icon, label = label, onClick = onClick)

/**
 * The tonal palette an action button carries, and the corner morph it runs on press and while
 * checked, taken from the theme rather than the expressive colour helpers so both flavours build.
 */
@Composable
private fun actionToggleColors() =
    ToggleButtonDefaults.toggleButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        checkedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        checkedContentColor = MaterialTheme.colorScheme.primary,
        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        disabledContentColor = MaterialTheme.colorScheme.primary,
    )

@Composable
private fun actionToggleShapes() =
    ToggleButtonShapes(
        shape = CircleShape,
        pressedShape = MaterialTheme.shapes.medium,
        checkedShape = CircleShape,
    )

private const val LIKED = "LIKED"
private const val DISLIKED = "DISLIKED"
