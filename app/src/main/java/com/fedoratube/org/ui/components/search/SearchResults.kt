package com.fedoratube.org.ui.components.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.fedoratube.org.data.model.Channel
import com.fedoratube.org.data.model.Playlist
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.paging.SearchResultItem
import com.fedoratube.org.data.paging.SearchShelfKind
import com.fedoratube.org.ui.components.FeedGridLayout
import com.fedoratube.org.ui.components.PlaylistCard
import com.fedoratube.org.ui.components.PlaylistCardLayout
import com.fedoratube.org.ui.components.layout.flowBottomContentPadding
import com.fedoratube.org.ui.components.shared.FeedGridTopPadding
import com.fedoratube.org.ui.components.shared.FeedPagingFooter
import com.fedoratube.org.ui.components.shared.card.MediaVideoCard
import com.fedoratube.org.ui.components.shared.card.VideoCardDefaults
import com.fedoratube.org.ui.components.shared.card.VideoCardLayout
import com.fedoratube.org.ui.components.shared.dismissKeyboardOnPress
import com.fedoratube.org.ui.components.shared.rememberFeedGridPlan

/** Every callback the result surfaces need, threaded through one object rather than nine parameters. */
data class SearchResultActions(
    val onVideoClick: (Video) -> Unit,
    val onChannelClick: (Channel) -> Unit,
    val onPlaylistClick: (Playlist) -> Unit,
    val dismissKeyboard: () -> Unit,
    val isSubscribed: (String) -> Boolean = { false },
    val onSubscribeToggle: (Channel) -> Unit = {},
)

@Composable
fun SearchResults(
    pagingItems: LazyPagingItems<SearchResultItem>,
    gridState: LazyGridState,
    feedLayout: FeedGridLayout,
    isGridMode: Boolean,
    actions: SearchResultActions,
    modifier: Modifier = Modifier,
    // Focus mode hides the subscribe system on search results too.
    showSubscribe: Boolean = true,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = androidx.compose.runtime.remember(context) { com.fedoratube.org.data.local.PlayerPreferences(context) }
    val isFeedPlaybackEnabled by preferences.feedPlaybackEnabled.collectAsState(initial = true)

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            com.fedoratube.org.player.feed.FeedPlaybackManager.stop()
        }
    }

    androidx.compose.runtime.LaunchedEffect(gridState, pagingItems.itemSnapshotList, isFeedPlaybackEnabled) {
        if (!isFeedPlaybackEnabled) {
            com.fedoratube.org.player.feed.FeedPlaybackManager.stop()
            return@LaunchedEffect
        }
        androidx.compose.runtime.snapshotFlow {
            val info = gridState.layoutInfo
            val visible = info.visibleItemsInfo
            val vStart = info.viewportStartOffset
            val vEnd = info.viewportEndOffset
            var bestVideo: com.fedoratube.org.data.model.Video? = null
            var bestFrac = 0f
            val count = pagingItems.itemCount
            for (item in visible) {
                if (item.index < 0 || item.index >= count) continue
                val entry = runCatching { pagingItems.peek(item.index) }.getOrNull() as? SearchResultItem.VideoResult ?: continue
                val top = item.offset.y
                val bottom = top + item.size.height
                val vis = (minOf(bottom, vEnd) - maxOf(top, vStart)).coerceAtLeast(0)
                val frac = if (item.size.height > 0) vis.toFloat() / item.size.height else 0f
                if (frac >= 0.50f && frac > bestFrac) {
                    bestFrac = frac
                    bestVideo = entry.video
                }
            }
            bestVideo
        }.collect { video ->
            kotlinx.coroutines.delay(500L)
            if (video != null) {
                if (com.fedoratube.org.player.feed.FeedPlaybackManager.activeVideoId.value != video.id) {
                    com.fedoratube.org.player.feed.FeedPlaybackManager.play(video, context)
                }
            } else {
                com.fedoratube.org.player.feed.FeedPlaybackManager.stop()
            }
        }
    }

    // The toggle's stored flag is named for its icon: set means the thumbnail-left rows, which are a
    // single full-width column at every size.
    val plan =
        rememberFeedGridPlan(
            layout = feedLayout,
            listMode = isGridMode,
            itemCount = pagingItems.itemCount,
            spansOwnRow = { index -> pagingItems.peek(index).spansRow() },
            includeLastRun = pagingItems.loadState.append.endOfPaginationReached,
            itemsKey = pagingItems.itemSnapshotList,
        )

    LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(1),
        state = gridState,
        modifier = modifier.fillMaxSize().dismissKeyboardOnPress(actions.dismissKeyboard),
        contentPadding = plan.contentPadding(top = FeedGridTopPadding, bottom = flowBottomContentPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(
            count = pagingItems.itemCount,
            key = { index ->
                if (index in 0 until pagingItems.itemCount) {
                    runCatching { pagingItems.peek(index).itemKey(index) }.getOrElse { "search_item_$index" }
                } else {
                    "search_item_$index"
                }
            },
            contentType = { index ->
                if (index in 0 until pagingItems.itemCount) {
                    runCatching { pagingItems.peek(index).contentType() }.getOrElse { "unknown" }
                } else {
                    "unknown"
                }
            },
            span = { _ -> GridItemSpan(1) },
        ) { index ->
            if (index !in 0 until pagingItems.itemCount) return@items
            when (val item = runCatching { pagingItems[index] }.getOrNull()) {
                is SearchResultItem.VideoResult -> {
                    MediaVideoCard(
                        video = item.video,
                        layout = VideoCardLayout.Stacked,
                        onClick = { actions.onVideoClick(item.video) },
                        useInternalPadding = false,
                        enableFeedPlayback = true,
                    )
                }

                is SearchResultItem.ChannelResult -> {
                    SearchChannelHeroCard(
                        channel = item.channel,
                        isSubscribed = actions.isSubscribed(item.channel.id),
                        onSubscribeToggle = { actions.onSubscribeToggle(item.channel) },
                        onClick = { actions.onChannelClick(item.channel) },
                        latestTitle = item.latestTitle,
                        latestVideos = item.latestVideos,
                        onVideoClick = actions.onVideoClick,
                        showSubscribe = showSubscribe,
                    )
                }

                is SearchResultItem.PlaylistResult -> {
                    PlaylistCard(
                        playlist = item.playlist,
                        onClick = { actions.onPlaylistClick(item.playlist) },
                        layout = if (plan.isListCard(index)) PlaylistCardLayout.LIST else PlaylistCardLayout.SHELF,
                        modifier = if (plan.isListCard(index)) Modifier else Modifier.padding(horizontal = VideoCardDefaults.Inset),
                    )
                }

                is SearchResultItem.ShelfResult -> {
                    SearchShelf(
                        shelf = item,
                        asThumbnailRows = isGridMode || !feedLayout.isCompact,
                        thumbnailWidth = plan.listThumbnailWidth,
                        onVideoClick = actions.onVideoClick,
                        onChannelClick = { actions.onChannelClick(Channel(it, "", "", 0)) },
                    )
                }

                null -> {
                    Unit
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            FeedPagingFooter(
                appendState = pagingItems.loadState.append,
                itemCount = pagingItems.itemCount,
                onRetry = pagingItems::retry,
            )
        }
    }
}

/** The hero card and every strip own their row; only results share one. */
private fun SearchResultItem?.spansRow(): Boolean =
    when (this) {
        is SearchResultItem.ShelfResult, is SearchResultItem.ChannelResult -> true
        is SearchResultItem.VideoResult, is SearchResultItem.PlaylistResult, null -> false
    }

private fun SearchResultItem?.itemKey(index: Int): Any =
    when (this) {
        is SearchResultItem.VideoResult -> "video:${video.id}"
        is SearchResultItem.ChannelResult -> "channel:${channel.id}"
        is SearchResultItem.PlaylistResult -> "playlist:${playlist.id}"
        is SearchResultItem.ShelfResult -> "shelf:$id"
        null -> "placeholder:$index"
    }

/** Lets the grid reuse a composition when a slot is filled by another item of the same kind. */
private fun SearchResultItem?.contentType(): Any =
    when (this) {
        is SearchResultItem.VideoResult -> "video"
        is SearchResultItem.ChannelResult -> "channel"
        is SearchResultItem.PlaylistResult -> "playlist"
        is SearchResultItem.ShelfResult -> "shelf:${kind.name}"
        null -> "placeholder"
    }
