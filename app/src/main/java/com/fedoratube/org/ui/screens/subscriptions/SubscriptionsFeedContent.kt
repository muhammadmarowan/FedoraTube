package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.animation.core.tween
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
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            pullRefreshState.animateToHidden()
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

            LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(1),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = FeedTopPadding, bottom = flowBottomContentPadding()),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                item(key = "quick_access_header", span = { GridItemSpan(maxLineSpan) }) {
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
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        )
                    }
                }

                if (feedRows.isEmpty() && state.selectedChannelId != null) {
                    item(key = "empty_channel_videos", span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = tween(durationMillis = 200),
                                        fadeOutSpec = tween(durationMillis = 140),
                                        placementSpec = null,
                                    )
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
                        key = { "${state.selectedChannelId ?: "all"}_${it.key}" },
                        contentType = { it::class.java.simpleName },
                        span = { GridItemSpan(1) },
                    ) { row ->
                        Box(
                            modifier =
                                Modifier.animateItem(
                                    fadeInSpec = tween(durationMillis = 200),
                                    fadeOutSpec = tween(durationMillis = 140),
                                    placementSpec = null,
                                ),
                        ) {
                            when (row) {
                                is SubscriptionsFeedRow.VideoRow -> {
                                    MediaVideoCard(
                                        video = row.video,
                                        onClick = {
                                            onVideoClick(row.video)
                                        },
                                        useInternalPadding = false,
                                        enableFeedPlayback = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
