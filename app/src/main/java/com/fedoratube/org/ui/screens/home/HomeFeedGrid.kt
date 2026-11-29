package com.fedoratube.org.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.local.VideoHistoryEntry
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.player.MiniPlayerExpansionState
import com.fedoratube.org.player.feed.FeedPlaybackManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.ui.components.FeedGridLayout
import com.fedoratube.org.ui.components.layout.flowBottomContentPadding
import com.fedoratube.org.ui.components.shared.FlowFeedProgress
import com.fedoratube.org.ui.components.shared.card.MediaVideoCard
import com.fedoratube.org.ui.components.shared.card.VideoCardLayout
import kotlinx.coroutines.delay

private const val FEED_FOOTER_MIN_VIDEOS = 100
private val FeedTopPadding = 4.dp

@Composable
internal fun HomeFeedGrid(
    uiState: HomeUiState,
    feedLayout: FeedGridLayout,
    isListView: Boolean,
    gridState: LazyGridState,
    onVideoClick: (Video, Long?) -> Unit,
    onEnrichChannelMetadata: (Video) -> Unit,
    onContinueWatchingClick: (VideoHistoryEntry) -> Unit,
    onContinueWatchingRemove: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryLoadMore: () -> Unit = {},
    footerMinVideos: Int = FEED_FOOTER_MIN_VIDEOS,
) {
    val context = LocalContext.current
    val preferences = remember(context) { PlayerPreferences(context) }
    val isFeedPlaybackEnabled by preferences.feedPlaybackEnabled.collectAsState(initial = true)
    val videos = uiState.videos
    val channelMemoryReason = stringResource(R.string.home_reason_channel_memory)
    val rows =
        remember(videos) {
            homeFeedRows(
                videos = videos,
                columns = 1,
                showContinueWatching = false,
                showShorts = false,
            )
        }

    // Stop feed playback only when the currently playing video card is scrolled mostly out of view
    LaunchedEffect(gridState, rows) {
        androidx.compose.runtime.snapshotFlow {
            val activeId = FeedPlaybackManager.activeVideoId.value ?: return@snapshotFlow true
            val layout = gridState.layoutInfo
            val item = layout.visibleItemsInfo.firstOrNull { info ->
                info.index in rows.indices && (rows[info.index] as? HomeFeedRow.VideoCard)?.video?.id == activeId
            }
            if (item == null) {
                false
            } else {
                val itemTop = item.offset.y
                val itemBottom = itemTop + item.size.height
                val visibleTop = maxOf(itemTop, layout.viewportStartOffset)
                val visibleBottom = minOf(itemBottom, layout.viewportEndOffset)
                val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)
                visibleHeight >= 120
            }
        }.collect { isVisibleEnough ->
            if (!isVisibleEnough && FeedPlaybackManager.activeVideoId.value != null) {
                FeedPlaybackManager.stop()
            }
        }
    }

    val globalCurrentVideo by GlobalPlayerState.currentVideo.collectAsStateWithLifecycle()
    val miniPlayerExpansionState by GlobalPlayerState.miniPlayerExpansionState.collectAsStateWithLifecycle()
    val isMainPlayerOpen = globalCurrentVideo != null && miniPlayerExpansionState != MiniPlayerExpansionState.HIDDEN

    val isScrollInProgress = gridState.isScrollInProgress
    LaunchedEffect(isScrollInProgress, isFeedPlaybackEnabled, rows, isMainPlayerOpen) {
        if (!isFeedPlaybackEnabled || isMainPlayerOpen) {
            FeedPlaybackManager.stop()
            return@LaunchedEffect
        }

        if (!isScrollInProgress) {
            delay(600)
            val layoutInfo = gridState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            val viewportTop = layoutInfo.viewportStartOffset
            val viewportBottom = layoutInfo.viewportEndOffset
            val viewportCenter = (viewportTop + viewportBottom) / 2

            val candidateVideoRows = visibleItems.filter { item ->
                item.index in rows.indices && rows[item.index] is HomeFeedRow.VideoCard
            }

            val bestVideoRow = if (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 350) {
                // When at or near the top of the feed on app launch, always play the first video
                candidateVideoRows.firstOrNull()
            } else {
                candidateVideoRows.maxByOrNull { item ->
                    val itemTop = item.offset.y
                    val itemBottom = itemTop + item.size.height
                    val visibleTop = maxOf(itemTop, viewportTop)
                    val visibleBottom = minOf(itemBottom, viewportBottom)
                    val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)
                    val itemCenter = (itemTop + itemBottom) / 2
                    val distToCenter = kotlin.math.abs(itemCenter - viewportCenter)
                    visibleHeight - distToCenter * 0.4f
                }
            }

            if (bestVideoRow != null) {
                val itemTop = bestVideoRow.offset.y
                val itemBottom = itemTop + bestVideoRow.size.height
                val visibleTop = maxOf(itemTop, viewportTop)
                val visibleBottom = minOf(itemBottom, viewportBottom)
                val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)

                val minRequiredHeight = if (bestVideoRow.index == 0) 80 else 140
                if (visibleHeight > minRequiredHeight) {
                    val videoCard = rows[bestVideoRow.index] as HomeFeedRow.VideoCard
                    if (FeedPlaybackManager.activeVideoId.value != videoCard.video.id) {
                        FeedPlaybackManager.play(videoCard.video, context)
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            FeedPlaybackManager.stop()
        }
    }

    LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(1),
        modifier =
            modifier
                .fillMaxSize()
                .testTag("home_feed"),
        state = gridState,
        contentPadding =
            PaddingValues(
                top = FeedTopPadding,
                bottom = flowBottomContentPadding(),
            ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        itemsIndexed(
            items = rows,
            key = { _, row -> row.key },
            contentType = { _, row -> row::class },
            span = { _, _ -> GridItemSpan(1) },
        ) { _, row ->
            when (row) {
                is HomeFeedRow.VideoCard -> {
                    LaunchedEffect(row.video.id, row.video.channelId, row.video.channelThumbnailUrl) {
                        onEnrichChannelMetadata(row.video)
                    }
                    MediaVideoCard(
                        video = row.video,
                        layout = VideoCardLayout.Stacked,
                        onClick = {
                            val resumePos = FeedPlaybackManager.stopAndGetPosition(row.video.id)
                            onVideoClick(row.video, resumePos)
                        },
                        useInternalPadding = false,
                        reason = channelMemoryReason.takeIf { uiState.origins[row.video.id]?.kind == HomeCardOrigin.Kind.CHANNEL_MEMORY },
                        whyShown = uiState.origins[row.video.id]?.label(),
                        enableFeedPlayback = true,
                        modifier = Modifier.testTag("home_video_card"),
                    )
                }

                HomeFeedRow.ContinueWatching -> {
                    // Continue watching shelf disabled
                }
            }
        }

        if (uiState.isLoadingMore) {
            item(
                key = "loading_indicator",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                FlowFeedProgress()
            }
        }

        if (uiState.loadMoreFailed && !uiState.isLoadingMore) {
            item(
                key = "load_more_failed",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                HomeLoadMoreFailed(onRetry = onRetryLoadMore)
            }
        }

        if (!uiState.hasMorePages && videos.size > footerMinVideos && !uiState.isLoadingMore) {
            item(
                key = "feed_footer",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                FlowFeedFooter(
                    videoCount = videos.size,
                    onRefresh = onRefresh,
                )
            }
        }
    }
}
