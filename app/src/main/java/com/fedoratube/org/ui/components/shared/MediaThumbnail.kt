package com.fedoratube.org.ui.components.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import com.fedoratube.org.player.feed.FeedPlaybackManager
import com.fedoratube.org.ui.components.shared.card.InlineFeedPlayerView

object MediaThumbnailDefaults {
    val VideoWidth: Dp = 152.dp
    val ArtworkSize: Dp = 56.dp
    val CollectionWidth: Dp = 88.dp
    val VideoAspectRatio: Float = 16f / 9f
    val BadgePadding: Dp = 8.dp
    val PlaceholderSize: Dp = 24.dp
    const val PLACEHOLDER_ALPHA = 0.4f
}

@Composable
fun MediaThumbnail(
    videoId: String,
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    width: Dp = MediaThumbnailDefaults.VideoWidth,
    shape: Shape = MaterialTheme.shapes.small,
    durationSeconds: Int? = null,
    showWatchProgress: Boolean = false,
    placeholder: ImageVector? = null,
    enableFeedPlayback: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val openOrigin = rememberMediaOpenOrigin(videoId, shape)
    val reportImageKey: ((MemoryCache.Key?) -> Unit)? =
        remember(openOrigin) { openOrigin?.let { registration -> { key -> registration.imageKey = key } } }
    Box(
        modifier =
            modifier
                .width(width)
                .aspectRatio(MediaThumbnailDefaults.VideoAspectRatio)
                .mediaOpenOrigin(openOrigin)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (placeholder != null) {
            Icon(
                imageVector = placeholder,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant
                        .copy(alpha = MediaThumbnailDefaults.PLACEHOLDER_ALPHA),
                modifier = Modifier.size(MediaThumbnailDefaults.PlaceholderSize),
            )
        }

        VideoThumbnailImage(
            videoId = videoId,
            model = thumbnailUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().clip(shape).thumbnailGradientOverlay(alpha = 0.28f, startFraction = 0.65f),
            contentScale = ContentScale.Crop,
            onImageKey = reportImageKey,
        )

        val activeFeedVideoId by FeedPlaybackManager.activeVideoId.collectAsState()
        val isFeedReady by FeedPlaybackManager.isReadyToPlay.collectAsState()
        val isFeedPlayingThis = enableFeedPlayback && activeFeedVideoId == videoId
        if (isFeedPlayingThis) {
            InlineFeedPlayerView(thumbnailUrl = thumbnailUrl, modifier = Modifier.fillMaxSize())
        }

        if (durationSeconds != null && durationSeconds > 0) {
            val currentPosMs by FeedPlaybackManager.currentPositionMs.collectAsState()
            val effectiveSeconds = if (isFeedPlayingThis && currentPosMs > 0L) {
                val remainingSec = ((durationSeconds * 1000L - currentPosMs + 999L) / 1000L).coerceAtLeast(0L)
                remainingSec.toInt()
            } else {
                durationSeconds
            }
            DurationBadge(
                seconds = effectiveSeconds,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = MediaThumbnailDefaults.BadgePadding,
                            bottom = if (isFeedPlayingThis) 8.dp else MediaThumbnailDefaults.BadgePadding,
                        ),
            )
        }

        if (showWatchProgress && !(isFeedPlayingThis && isFeedReady)) {
            ThumbnailWatchProgress(
                videoId = videoId,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        overlay()
    }
}

@Composable
fun ArtworkThumbnail(
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = MediaThumbnailDefaults.ArtworkSize,
    shape: Shape = MaterialTheme.shapes.small,
    placeholder: ImageVector? = null,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (placeholder != null) {
            Icon(
                imageVector = placeholder,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant
                        .copy(alpha = MediaThumbnailDefaults.PLACEHOLDER_ALPHA),
                modifier = Modifier.size(MediaThumbnailDefaults.PlaceholderSize),
            )
        }

        if (thumbnailUrl != null) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
fun CollectionThumbnail(
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    width: Dp = MediaThumbnailDefaults.CollectionWidth,
    shape: Shape = MaterialTheme.shapes.small,
    placeholder: ImageVector? = null,
) {
    Box(
        modifier =
            modifier
                .width(width)
                .aspectRatio(MediaThumbnailDefaults.VideoAspectRatio)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (placeholder != null) {
            Icon(
                imageVector = placeholder,
                contentDescription = null,
                tint =
                    MaterialTheme.colorScheme.onSurfaceVariant
                        .copy(alpha = MediaThumbnailDefaults.PLACEHOLDER_ALPHA),
                modifier = Modifier.size(MediaThumbnailDefaults.PlaceholderSize),
            )
        }

        thumbnailUrlOrNull(thumbnailUrl)?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
