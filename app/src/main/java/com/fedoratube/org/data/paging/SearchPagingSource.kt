package com.fedoratube.org.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.fedoratube.org.data.local.SearchFilter
import com.fedoratube.org.data.local.WatchState
import com.fedoratube.org.data.model.DistinctKeyTracker
import com.fedoratube.org.data.recommendation.FeedExclusions
import com.fedoratube.org.innertube.YouTube
import com.fedoratube.org.innertube.pages.renderer.FeedItem
import com.fedoratube.org.innertube.pages.renderer.FeedShelf
import com.fedoratube.org.innertube.pages.renderer.FeedShelfStyle
import com.fedoratube.org.innertube.pages.renderer.videoOrNull
import com.fedoratube.org.innertube.pages.search.SearchHeader
import com.fedoratube.org.innertube.pages.search.SearchResultsPage
import com.fedoratube.org.innertube.pages.search.SearchSection

/**
 * One InnerTube request per page, and nothing after it.
 *
 * Every filter and sort is a `params` token the server applies, so a page arrives already narrowed
 * and already ordered; the avatars, badges and verification the old path fetched per video are read
 * out of the same response. The watched filter is the exception: it is applied here, so a page it
 * thins out reads on, up to [MAX_REQUESTS_PER_LOAD] requests, rather than reaching the grid nearly empty.
 * Paging asks again while the list is short, so after [MAX_EMPTY_LOADS] loads in a row that kept
 * nothing the search ends there instead of walking every page YouTube has.
 */
class SearchPagingSource(
    private val query: String,
    private val filter: SearchFilter = SearchFilter.DEFAULT,
    private val shortsEnabled: Boolean = true,
    private val onHeader: (SearchHeader) -> Unit = {},
    private val loadPage: SearchPageLoader = DefaultSearchPageLoader,
    private val watchedVideos: WatchedVideoLookup = WatchedVideoLookup { emptySet() },
    private val exclusions: suspend () -> FeedExclusions = { FeedExclusions.NONE },
) : PagingSource<String, SearchResultItem>() {
    override fun getRefreshKey(state: PagingState<String, SearchResultItem>): String? = null

    private val loadedItemKeys = DistinctKeyTracker()
    private var emptyLoadsInARow = 0

    private val watchState =
        filter.watchState.takeIf { filter.contentType.supportsVideoFilters() } ?: WatchState.ANY

    override suspend fun load(params: LoadParams<String>): LoadResult<String, SearchResultItem> =
        try {
            val hidden = exclusions()
            val results = mutableListOf<SearchResultItem>()
            var continuation = params.key
            var requests = 0
            do {
                val page = loadPage(query, filter.toSearchParams(), continuation)
                if (params.key == null && requests == 0) onHeader(page.header)
                requests++
                val items = page.toResultItems(shortsEnabled).withoutHidden(hidden)
                results +=
                    loadedItemKeys.filter(items.watchFiltered()) { it.identityKey() }
                continuation = page.continuation
            } while (watchState != WatchState.ANY &&
                results.size < MIN_FILTERED_PAGE &&
                continuation != null &&
                requests < MAX_REQUESTS_PER_LOAD
            )
            emptyLoadsInARow = if (results.isEmpty()) emptyLoadsInARow + 1 else 0
            val exhausted = watchState != WatchState.ANY && emptyLoadsInARow >= MAX_EMPTY_LOADS
            LoadResult.Page(data = results, prevKey = null, nextKey = continuation.takeUnless { exhausted })
        } catch (e: Exception) {
            LoadResult.Error(e)
        }

    private suspend fun List<SearchResultItem>.watchFiltered(): List<SearchResultItem> {
        if (watchState == WatchState.ANY) return this
        return withWatchState(watchState, watchedVideos(videos()))
    }

    private companion object {
        const val MIN_FILTERED_PAGE = 6
        const val MAX_REQUESTS_PER_LOAD = 3
        const val MAX_EMPTY_LOADS = 2
    }
}

fun interface SearchPageLoader {
    suspend operator fun invoke(
        query: String,
        params: String?,
        continuation: String?,
    ): SearchResultsPage
}

private val DefaultSearchPageLoader =
    SearchPageLoader { query, params, continuation ->
        YouTube.videoSearch(query, params, continuation).getOrThrow()
    }

/**
 * YouTube returns the creator's "Latest from" strip as its own shelf directly after the channel
 * card and renders the two as one block, so they are folded together here rather than reaching the
 * grid as two rows that have to find each other again.
 */
internal fun SearchResultsPage.toResultItems(shortsEnabled: Boolean): List<SearchResultItem> {
    val items = mutableListOf<SearchResultItem>()
    var index = 0
    while (index < sections.size) {
        when (val section = sections[index]) {
            is SearchSection.Result -> {
                val item = section.item.toResultItem(shortsEnabled)
                val latest = (item as? SearchResultItem.ChannelResult)?.let { sections.latestStripAfter(index) }
                if (latest != null) {
                    items +=
                        (item as SearchResultItem.ChannelResult).copy(
                            latestTitle = latest.title,
                            latestVideos = latest.videos,
                        )
                    index += 2
                    continue
                }
                item?.let(items::add)
            }
            is SearchSection.Strip -> {
                // Flatten shelf videos directly without showing shelf category headers ("Messi song", "Messi edit", etc.)
                if (section.shelf.style != FeedShelfStyle.Grid) {
                    section.shelf.items.mapNotNull { it.videoOrNull() }.forEach { items += SearchResultItem.VideoResult(it) }
                }
            }
        }
        index++
    }
    return items
}

/**
 * Drops everything a blocked creator put in the results, the way the home feed already drops them
 * before ranking: their own card, their videos, and their videos inside a strip. A video marked not
 * interested goes too. A strip left with nothing goes, rather than staying as a heading over a gap.
 *
 * Only what the viewer hid outright applies: a search is an explicit ask, so the engine's inferred
 * suppressions and blocked topics do not filter it.
 */
internal fun List<SearchResultItem>.withoutHidden(exclusions: FeedExclusions): List<SearchResultItem> {
    if (exclusions.isEmpty) return this

    return mapNotNull { item ->
        when (item) {
            is SearchResultItem.VideoResult -> {
                item.takeUnless { exclusions.hides(it.video) }
            }

            is SearchResultItem.ChannelResult -> {
                val handle = item.channel.url.substringAfterLast("/", "").removePrefix("@")
                if (exclusions.hidesChannel(item.channel.id, item.channel.name) ||
                    (handle.isNotBlank() && exclusions.hidesChannel(handle, handle))
                ) {
                    null
                } else {
                    val filteredLatest = item.latestVideos.filterNot { exclusions.hides(it) }
                    if (filteredLatest.size == item.latestVideos.size) item else item.copy(latestVideos = filteredLatest)
                }
            }

            is SearchResultItem.PlaylistResult -> {
                val p = item.playlist
                val hiddenByDesc = exclusions.hidesPlaylistDescription(p.description)
                val hiddenByVideo = p.videos.isNotEmpty() && p.videos.any { exclusions.hides(it) }
                item.takeUnless { hiddenByDesc || hiddenByVideo }
            }

            is SearchResultItem.ShelfResult -> {
                val videos = item.videos.filterNot { exclusions.hides(it) }
                videos.takeIf { it.isNotEmpty() }?.let { item.copy(videos = it) }
            }
        }
    }
}

/** The videos strip that immediately follows [index], if that is what the next section holds. */
private fun List<SearchSection>.latestStripAfter(index: Int): SearchResultItem.ShelfResult? =
    (getOrNull(index + 1) as? SearchSection.Strip)
        ?.shelf
        ?.toShelfItem(shortsEnabled = true)
        ?.let { it as? SearchResultItem.ShelfResult }
        ?.takeIf { it.kind == SearchShelfKind.VIDEOS }

private fun FeedItem.toResultItem(shortsEnabled: Boolean): SearchResultItem? =
    when (this) {
        is FeedItem.VideoItem -> SearchResultItem.VideoResult(video)
        is FeedItem.ShortItem -> null
        is FeedItem.PlaylistItem -> SearchResultItem.PlaylistResult(playlist)
        is FeedItem.RelatedChannelItem -> SearchResultItem.ChannelResult(channel)
    }

private fun FeedShelf.toShelfItem(shortsEnabled: Boolean): SearchResultItem? {
    // Shorts shelves are removed app-wide.
    if (style == FeedShelfStyle.Grid) return null
    val videos = items.mapNotNull { it.videoOrNull() }
    if (videos.isEmpty()) return null
    val kind = SearchShelfKind.VIDEOS
    return SearchResultItem.ShelfResult(
        id = id,
        title = title,
        kind = kind,
        videos = videos,
        collapsedItemCount = collapsedItemCount,
    )
}

private fun SearchResultItem.identityKey(): String =
    when (this) {
        is SearchResultItem.VideoResult -> video.id.prefixed("video")
        is SearchResultItem.ChannelResult -> channel.id.prefixed("channel")
        is SearchResultItem.PlaylistResult -> playlist.id.prefixed("playlist")
        is SearchResultItem.ShelfResult -> "shelf:$id"
    }

private fun String.prefixed(type: String): String = takeIf(String::isNotBlank)?.let { "$type:$it" }.orEmpty()
