package com.fedoratube.org.ui.components.videoplayer.info

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fedoratube.org.R
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.model.VideoCollaborator
import com.fedoratube.org.ui.components.shared.ChannelAvatarStack
import com.fedoratube.org.ui.components.shared.CollaboratorsBottomSheet
import com.fedoratube.org.ui.components.shared.FlowSubscribeButton
import com.fedoratube.org.ui.components.shared.FlowSubscribeButtonSize
import com.fedoratube.org.ui.components.shared.card.rememberCollaboratorChannelDisplayName
import com.fedoratube.org.ui.components.shared.rememberDateDisplaySettings
import com.fedoratube.org.ui.theme.extendedColors
import com.fedoratube.org.utils.DateContext
import com.fedoratube.org.utils.avatarImageIdentityKey
import com.fedoratube.org.utils.formatSubscriberCount
import com.fedoratube.org.utils.formatViewCount
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VideoInfoSection(
    video: Video,
    title: String,
    viewCount: Long,
    uploadDate: String?,
    description: String?,
    isUpcoming: Boolean = false,
    channelName: String,
    channelAvatarUrl: String,
    channelAvatarUrls: List<String> = emptyList(),
    collaborators: List<VideoCollaborator> = emptyList(),
    subscribedCollaboratorIds: Set<String> = emptySet(),
    subscriberCount: Long?,
    isSubscribed: Boolean,
    isNotificationsEnabled: Boolean = false,
    likeState: String,
    likeCount: Long? = null,
    dislikeCount: Long?,
    onSubscribeClick: () -> Unit,
    onUnsubscribeClick: () -> Unit = {},
    onNotificationChange: (Boolean) -> Unit = {},
    onChannelClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCopyLinkClick: () -> Unit = {},
    onCopyLinkAtTimeClick: () -> Unit = {},
    onDescriptionClick: () -> Unit,
    isSaved: Boolean = false,
    isDownloaded: Boolean = false,
    onNoteClick: (() -> Unit)? = null,
    hasNote: Boolean = false,
    isWatchLater: Boolean = false,
    onWatchLaterClick: () -> Unit = {},
    isDeviceFile: Boolean = false,
    isFocusMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showCollaborators by remember { mutableStateOf(false) }
    val displayChannelName = rememberCollaboratorChannelDisplayName(channelName, collaborators)
    val avatarUrls =
        remember(channelAvatarUrl, channelAvatarUrls, collaborators, video.channelThumbnailUrl) {
            val sources =
                if (collaborators.size > 1) {
                    collaborators.map { it.thumbnailUrl }
                } else {
                    listOf(channelAvatarUrl, video.channelThumbnailUrl) + channelAvatarUrls
                }
            sources
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.avatarImageIdentityKey() }
                .take(if (collaborators.size > 1) 3 else 1)
        }
    val openChannelOrCollaborators = {
        if (collaborators.size > 1) {
            showCollaborators = true
        } else {
            onChannelClick()
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    ) {
        // ============ TITLE SECTION ============
        val context = LocalContext.current
        val prefs = remember { PlayerPreferences(context) }
        val titleMaxLinesPref by prefs.videoTitleMaxLines.collectAsState(initial = 2)
        val titleMaxLines = if (titleMaxLinesPref <= 0) Int.MAX_VALUE else titleMaxLinesPref
        val dateSettings = rememberDateDisplaySettings()
        // Title, counts and "…more" are one target: tapping any of them opens the description,
        // which is what the "…more" affordance was already promising.
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onDescriptionClick),
        ) {
            Text(
                text = title,
                style =
                    MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                    ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = titleMaxLines,
                overflow = if (titleMaxLinesPref <= 0) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier =
                    Modifier.combinedClickable(
                        onClick = onDescriptionClick,
                        onLongClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(context.getString(R.string.title_label), title),
                            )
                            Toast.makeText(context, context.getString(R.string.title_copied), Toast.LENGTH_SHORT).show()
                        },
                    ),
            )

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        when {
                            isUpcoming && viewCount > 0L -> stringResource(R.string.upcoming_waiting_count, formatViewCount(viewCount))
                            isUpcoming -> stringResource(R.string.upcoming_label)
                            else -> stringResource(R.string.views_count_short_template, formatViewCount(viewCount))
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isUpcoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (likeCount != null && likeCount > 0L) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.likes_count_short_template, formatViewCount(likeCount)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!isUpcoming && !uploadDate.isNullOrBlank()) {
                    val formattedDate = dateSettings.format(uploadDate, DateContext.WATCH, video.timestamp, video.timestampIsExact)
                    val rawLower = uploadDate.lowercase(Locale.US)
                    val isLegitRecent = rawLower.contains("just now") || rawLower.contains("sec") || rawLower.contains("min")
                    if (formattedDate.isNotBlank() && (isLegitRecent || (!formattedDate.equals("now", ignoreCase = true) && !formattedDate.equals("just now", ignoreCase = true)))) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = stringResource(R.string.desc_more),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // ============ CHANNEL SECTION (PINNED, NOT SCROLLABLE) ============
        // ============ YOUTUBE-STYLE ACTION & WATCH LATER BAR ============
        VideoActionRow(
            likeState = likeState,
            likeCount = likeCount,
            dislikeCount = dislikeCount,
            onLikeClick = onLikeClick,
            onDislikeClick = onDislikeClick,
            onShareClick = onShareClick,
            onDownloadClick = onDownloadClick,
            onSaveClick = onSaveClick,
            onWatchLaterClick = onWatchLaterClick,
            isWatchLater = isWatchLater,
            onCopyLinkClick = onCopyLinkClick,
            onCopyLinkAtTimeClick = onCopyLinkAtTimeClick,
            isSaved = isSaved,
            isDownloaded = isDownloaded,
            onNoteClick = onNoteClick,
            hasNote = hasNote,
            isDeviceFile = isDeviceFile,
            avatarUrls = avatarUrls,
            channelName = displayChannelName,
            onChannelClick = openChannelOrCollaborators,
            isSubscribed = isSubscribed,
            isNotificationsEnabled = isNotificationsEnabled,
            onSubscribeClick = onSubscribeClick,
            onUnsubscribeClick = onUnsubscribeClick,
            onNotificationChange = onNotificationChange,
            collaborators = collaborators,
            subscribedCollaboratorIds = subscribedCollaboratorIds,
            onCollaboratorsClick = { showCollaborators = true },
            isFocusMode = isFocusMode,
            modifier = Modifier.layout { measurable, constraints ->
                val extraPx = 32.dp.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = (constraints.minWidth + extraPx).coerceAtLeast(0),
                        maxWidth = if (constraints.maxWidth == Constraints.Infinity) Constraints.Infinity else constraints.maxWidth + extraPx,
                    ),
                )
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // ============ CHANNEL ROW ============
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .weight(1f)
                        .clickable(enabled = !isDeviceFile) { openChannelOrCollaborators() },
            ) {
                ChannelAvatarStack(
                    urls = avatarUrls,
                    contentDescription = displayChannelName,
                    avatarSize = 38.dp,
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = displayChannelName,
                        style =
                            MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    val subText = subscriberCount?.let { formatSubscriberCount(it) } ?: ""
                    if (subText.isNotEmpty()) {
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.extendedColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (!isDeviceFile && collaborators.size > 1) {
                FlowSubscribeButton(
                    size = FlowSubscribeButtonSize.Compact,
                    isSubscribed = collaborators.any { it.channelId in subscribedCollaboratorIds },
                    onSubscribeClick = { showCollaborators = true },
                    onSubscribedClick = { showCollaborators = true },
                    showSubscribedLabel = false,
                    showSubscribeLabel = true,
                )
            } else if (!isDeviceFile) {
                FlowSubscribeButton(
                    size = FlowSubscribeButtonSize.Compact,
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

    if (showCollaborators) {
        CollaboratorsBottomSheet(
            collaborators = collaborators,
            onDismiss = { showCollaborators = false },
        )
    }
}
