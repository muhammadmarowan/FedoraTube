package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fedoratube.org.R
import com.fedoratube.org.data.local.HomeFeedColumns
import com.fedoratube.org.data.model.Channel
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.ui.components.layout.flowBottomContentPadding
import com.fedoratube.org.ui.components.shared.FlowPullToRefreshBox
import com.fedoratube.org.ui.components.shared.card.MediaVideoCard
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.player.MiniPlayerExpansionState
import com.fedoratube.org.player.feed.FeedPlaybackManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay

sealed interface SubscriptionsFeedRow {
    val key: String

    data class VideoRow(val video: Video) : SubscriptionsFeedRow {
        override val key: String get() = "v_${video.id}"
    }
}

private val HeaderTopPadding = 2.dp
private val HeaderBottomPadding = 12.dp
private val FeedTopPadding = 4.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubscriptionsFeedContent(
    state: SubscriptionsUiState,
    videos: List<Video>,
    topChannels: List<Channel>,
    gridState: LazyGridState,
    columnPreference: HomeFeedColumns,
    onRefresh: () -> Unit,
    onVideoClick: (Video) -> Unit,
    onChannelClick: (Channel) -> Unit,
    onChannelLongClick: ((Channel) -> Unit)? = null,
    onViewAllClick: () -> Unit,
    onMusicSubscriptionsClick: () -> Unit = {},
    onRetryFailedChannels: () -> Unit = {},
    onDismissFailedChannels: () -> Unit = {},
    onGroupSelected: (String?) -> Unit = {},
    onManageGroups: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isFeedPlaybackEnabled by PlayerPreferences(context).feedPlaybackEnabled.collectAsStateWithLifecycle(initialValue = true)
    val globalCurrentVideo by GlobalPlayerState.currentVideo.collectAsStateWithLifecycle()
    val miniPlayerExpansionState by GlobalPlayerState.miniPlayerExpansionState.collectAsStateWithLifecycle()
    val isMainPlayerOpen = globalCurrentVideo != null && miniPlayerExpansionState != MiniPlayerExpansionState.HIDDEN

    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            pullRefreshState.animateToHidden()
        }
    }

    val isScrollInProgress = gridState.isScrollInProgress
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.isScrollInProgress }
            .collect { scrolling ->
                if (scrolling) {
                    FeedPlaybackManager.stop()
                }
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            FeedPlaybackManager.stop()
        }
    }

    FlowPullToRefreshBox(
        isRefreshing = state.isLoading,
        onRefresh = onRefresh,
        state = pullRefreshState,
        modifier = modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val nonShortVideos = remember(videos) { videos.filter { !it.isShort } }
            val feedRows = remember(nonShortVideos) { nonShortVideos.map { SubscriptionsFeedRow.VideoRow(it) } }

            LaunchedEffect(isScrollInProgress, isFeedPlaybackEnabled, feedRows, isMainPlayerOpen) {
                if (!isFeedPlaybackEnabled || isMainPlayerOpen) {
                    FeedPlaybackManager.stop()
                    return@LaunchedEffect
                }

                if (isScrollInProgress) {
                    FeedPlaybackManager.stop()
                } else {
                    delay(800)
                    if (isMainPlayerOpen) return@LaunchedEffect
                    val layoutInfo = gridState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    val viewportTop = layoutInfo.viewportStartOffset
                    val viewportBottom = layoutInfo.viewportEndOffset
                    val viewportCenter = (viewportTop + viewportBottom) / 2

                    val candidateVideoRows = visibleItems.filter { item ->
                        item.index in feedRows.indices && feedRows[item.index] is SubscriptionsFeedRow.VideoRow
                    }

                    val bestVideoRow = candidateVideoRows.maxByOrNull { item ->
                        val itemTop = item.offset.y
                        val itemBottom = itemTop + item.size.height
                        val visibleTop = maxOf(itemTop, viewportTop)
                        val visibleBottom = minOf(itemBottom, viewportBottom)
                        val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)
                        val itemCenter = (itemTop + itemBottom) / 2
                        val distToCenter = kotlin.math.abs(itemCenter - viewportCenter)
                        visibleHeight - distToCenter * 0.4f
                    }

                    if (bestVideoRow != null) {
                        val itemTop = bestVideoRow.offset.y
                        val itemBottom = itemTop + bestVideoRow.size.height
                        val visibleTop = maxOf(itemTop, viewportTop)
                        val visibleBottom = minOf(itemBottom, viewportBottom)
                        val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)

                        if (visibleHeight > 160) {
                            val videoRow = feedRows[bestVideoRow.index] as SubscriptionsFeedRow.VideoRow
                            FeedPlaybackManager.play(videoRow.video, context)
                        }
                    }
                }
            }
            LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(1),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = FeedTopPadding, bottom = flowBottomContentPadding()),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        SubscriptionsQuickAccessRow(
                            channels = topChannels,
                            selectedChannelId = state.selectedChannelId,
                            onChannelClick = onChannelClick,
                            onChannelLongClick = onChannelLongClick,
                            onViewAllClick = onViewAllClick,
                            onMusicClick = onMusicSubscriptionsClick,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = HeaderTopPadding, bottom = HeaderBottomPadding),
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }

                if (feedRows.isEmpty() && state.selectedChannelId != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.no_videos_found),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(
                        items = feedRows,
                        key = { it.key },
                        contentType = { it::class.java.simpleName },
                        span = { GridItemSpan(1) },
                    ) { row ->
                        when (row) {
                            is SubscriptionsFeedRow.VideoRow -> {
                                MediaVideoCard(
                                    video = row.video,
                                    onClick = {
                                        FeedPlaybackManager.stop()
                                        onVideoClick(row.video)
                                    },
                                    useInternalPadding = false,
                                    enableFeedPlayback = isFeedPlaybackEnabled,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
