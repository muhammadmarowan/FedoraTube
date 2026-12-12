package com.fedoratube.org.ui.components.shared.card

import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.player.MiniPlayerExpansionState
import com.fedoratube.org.player.feed.FeedPlaybackManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Stacked video cards place their 16:9 poster in roughly the top 68% of the item height; measuring
 * visibility against the poster bounds ensures playback stops the moment the poster itself is
 * scrolled halfway past the top edge rather than waiting for the title/channel metadata below it.
 */
private const val POSTER_HEIGHT_FRACTION = 0.68f
private const val MIN_VISIBLE_POSTER_FRACTION = 0.50f
private const val ACTIVE_SCROLL_SWITCH_DEBOUNCE_MS = 85L
private const val SETTLED_SWITCH_DELAY_MS = 35L

private data class FeedViewportSelection(
    val activeStillVisible: Boolean,
    val bestCandidate: Video?,
    val prefetchTargets: List<Video>,
    val isScrolling: Boolean,
)

/**
 * Shared YouTube-grade inline Feed Play controller for Home, Search, and Subscriptions grids:
 * - Stops the currently playing video immediately (0ms) once its poster is scrolled halfway (>=50%)
 *   out of view.
 * - Immediately hands off playback to the next visible video below with minimal settle debounce.
 * - Proactively prefetches streams for the current and next 2 visible cards so transitions are
 *   smooth and near-instant instead of stalling 3-4s on stream extraction.
 */
@Composable
internal fun FeedAutoplayEffect(
    gridState: LazyGridState,
    enabled: Boolean,
    contentKey: Any?,
    videoForItem: (LazyGridItemInfo) -> Video?,
    upcomingVideosAfter: (bestItem: LazyGridItemInfo, bestVideo: Video) -> List<Video>,
) {
    val context = LocalContext.current
    val currentVideoForItem by rememberUpdatedState(videoForItem)
    val currentUpcomingAfter by rememberUpdatedState(upcomingVideosAfter)

    val globalCurrentVideo by GlobalPlayerState.currentVideo.collectAsStateWithLifecycle()
    val miniPlayerExpansionState by GlobalPlayerState.miniPlayerExpansionState.collectAsStateWithLifecycle()
    val isMainPlayerOpen = globalCurrentVideo != null && miniPlayerExpansionState != MiniPlayerExpansionState.HIDDEN

    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            FeedPlaybackManager.stop()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            FeedPlaybackManager.stop()
        }
    }

    LaunchedEffect(gridState, enabled, isMainPlayerOpen, contentKey) {
        if (!enabled || isMainPlayerOpen) {
            FeedPlaybackManager.stop()
            return@LaunchedEffect
        }

        snapshotFlow {
            val layout = gridState.layoutInfo
            val visibleItems = layout.visibleItemsInfo
            val viewportTop = layout.viewportStartOffset
            val viewportBottom = layout.viewportEndOffset
            val activeId = FeedPlaybackManager.activeVideoId.value

            var activePosterVisible = false
            var bestCandidate: Video? = null
            var bestItem: LazyGridItemInfo? = null
            var bestFrac = 0f

            for (item in visibleItems) {
                val video = currentVideoForItem(item) ?: continue
                if (video.isShort || video.isUpcoming) continue

                val itemTop = item.offset.y
                val posterHeight = (item.size.height * POSTER_HEIGHT_FRACTION).toInt().coerceAtLeast(1)
                val posterBottom = itemTop + posterHeight
                val visTop = maxOf(itemTop, viewportTop)
                val visBottom = minOf(posterBottom, viewportBottom)
                val visHeight = (visBottom - visTop).coerceAtLeast(0)
                val posterFrac = visHeight.toFloat() / posterHeight.toFloat()

                if (video.id == activeId && posterFrac >= MIN_VISIBLE_POSTER_FRACTION) {
                    activePosterVisible = true
                }

                if (posterFrac >= MIN_VISIBLE_POSTER_FRACTION) {
                    // Prefer the topmost card whose poster is clearly visible (>=85%), otherwise
                    // the card with the highest visible poster fraction.
                    val takeThis =
                        when {
                            bestCandidate == null -> true
                            bestFrac >= 0.85f && posterFrac >= 0.85f -> false
                            else -> posterFrac > bestFrac + 0.08f
                        }
                    if (takeThis) {
                        bestCandidate = video
                        bestItem = item
                        bestFrac = posterFrac
                    }
                }
            }

            val prefetchTargets = buildList {
                if (bestCandidate != null) add(bestCandidate)
                if (bestItem != null && bestCandidate != null) {
                    currentUpcomingAfter(bestItem, bestCandidate)
                        .asSequence()
                        .filter { !it.isShort && !it.isUpcoming && it.id != bestCandidate.id }
                        .take(2)
                        .forEach(::add)
                }
            }

            FeedViewportSelection(
                activeStillVisible = activePosterVisible,
                bestCandidate = bestCandidate,
                prefetchTargets = prefetchTargets,
                isScrolling = gridState.isScrollInProgress,
            )
        }
            .distinctUntilChanged { old, new ->
                old.activeStillVisible == new.activeStillVisible &&
                    old.bestCandidate?.id == new.bestCandidate?.id &&
                    old.isScrolling == new.isScrolling &&
                    old.prefetchTargets.map { it.id } == new.prefetchTargets.map { it.id }
            }
            .collectLatest { selection ->
                if (selection.prefetchTargets.isNotEmpty()) {
                    FeedPlaybackManager.prefetch(selection.prefetchTargets)
                }

                val activeId = FeedPlaybackManager.activeVideoId.value

                // 1. Instant stop (0ms delay) the moment the playing poster is scrolled halfway off-screen
                if (activeId != null && !selection.activeStillVisible) {
                    FeedPlaybackManager.stop()
                }

                val target = selection.bestCandidate
                if (target == null) {
                    if (FeedPlaybackManager.activeVideoId.value != null) {
                        FeedPlaybackManager.stop()
                    }
                    return@collectLatest
                }

                // Already playing this exact card — keep going seamlessly
                if (FeedPlaybackManager.activeVideoId.value == target.id) {
                    return@collectLatest
                }

                // 2. Smooth immediate handover to the next visible video below:
                //    brief 85ms debounce while actively scrolling fast so flings don't churn,
                //    35ms when settled (and stream is already prefetched!).
                delay(if (selection.isScrolling) ACTIVE_SCROLL_SWITCH_DEBOUNCE_MS else SETTLED_SWITCH_DELAY_MS)

                if (FeedPlaybackManager.activeVideoId.value != target.id) {
                    FeedPlaybackManager.play(target, context)
                }
            }
    }
}
