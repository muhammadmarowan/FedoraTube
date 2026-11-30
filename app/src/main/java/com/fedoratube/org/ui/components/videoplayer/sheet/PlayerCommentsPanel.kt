package com.fedoratube.org.ui.components.videoplayer.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.R
import com.fedoratube.org.data.model.Comment
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.ui.components.shared.CommentSortChips
import com.fedoratube.org.ui.components.shared.CommentSortFilter
import com.fedoratube.org.ui.components.shared.FlowCommentsList
import com.fedoratube.org.ui.components.shared.rememberCommentSortChipsVisible
import com.fedoratube.org.ui.components.shared.rememberMediaArtworkTint

/**
 * Comments rendered as an inline panel rather than a modal sheet, so the video stays visible.
 * Shared by the fullscreen side drawer and the tablet landscape split layout.
 */
@Composable
fun PlayerCommentsPanel(
    comments: List<Comment>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    selectedFilter: CommentSortFilter,
    onFilterChanged: (CommentSortFilter) -> Unit,
    onSeekMs: (Long) -> Unit,
    onLoadReplies: (Comment) -> Unit,
    onLoadMoreReplies: (Comment) -> Unit,
    onAuthorClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    totalText: String? = null,
    artworkUrl: String? = null,
    timedOnly: Boolean = false,
    onTimedChange: ((Boolean) -> Unit)? = null,
    showCloseButton: Boolean = true,
) {
    val listState = rememberLazyListState()
    val tint = rememberMediaArtworkTint(artworkUrl)
    val liveAmbientFrame by GlobalPlayerState.ambientFrame.collectAsStateWithLifecycle()
    LaunchedEffect(selectedFilter) {
        listState.scrollToItem(0)
    }

    Box(modifier.fillMaxSize()) {
        val currentFrame = liveAmbientFrame
        if (currentFrame != null) {
            val pulseFactor by rememberInfiniteTransition(label = "panelAmbientPulse").animateFloat(
                initialValue = 0.95f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2800, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "pulse",
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp),
            ) {
                Image(
                    bitmap = currentFrame,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier =
                        Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = (0.32f * pulseFactor).coerceIn(0f, 0.45f) },
                )
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.45f to MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
                                    1.0f to MaterialTheme.colorScheme.surface,
                                ),
                            ),
                )
            }
        }

        Column(Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.comments),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!totalText.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = totalText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (showCloseButton) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                CommentSortChips(
                    selected = selectedFilter,
                    onSelect = onFilterChanged,
                    timedOnly = timedOnly,
                    onTimedChange = onTimedChange,
                    modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
                )
            }
            if (showCloseButton) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
            }
            FlowCommentsList(
                comments = comments,
                isLoading = isLoading,
                listState = listState,
                selectedFilter = selectedFilter,
                onSeekMs = onSeekMs,
                onLoadReplies = onLoadReplies,
                onLoadMoreReplies = onLoadMoreReplies,
                onAuthorClick = onAuthorClick,
                onAvatarClick = {},
                isLoadingMore = isLoadingMore,
                onLoadMore = onLoadMore,
                hasMore = hasMore,
                emptyMessageRes = if (timedOnly) R.string.no_timed_comments else R.string.no_comments_yet,
                tint = tint,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}
