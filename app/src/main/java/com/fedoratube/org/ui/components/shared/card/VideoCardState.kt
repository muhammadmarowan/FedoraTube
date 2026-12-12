package com.fedoratube.org.ui.components.shared.card

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.local.ThumbnailQuality
import com.fedoratube.org.data.local.ViewHistory
import com.fedoratube.org.data.local.dao.WatchProgress
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.model.VideoCollaborator
import com.fedoratube.org.data.repository.OriginalTitleRepository
import com.fedoratube.org.ui.components.layout.navigation.MediaNavigator
import com.fedoratube.org.ui.components.rememberDeArrowResult
import com.fedoratube.org.ui.components.shared.LocalThumbnailQuality
import com.fedoratube.org.ui.components.shared.quickactions.QuickActionsViewModel
import com.fedoratube.org.ui.components.shared.quickactions.sharedQuickActionsViewModel
import com.fedoratube.org.ui.utils.rememberIsOnWifi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Card settings that are identical for every card on screen.
 *
 * Each of these used to be collected per card, so a feed showing ten cards ran fifty DataStore
 * collectors and re-mapped the same preference file in each of them on every write. They are
 * collected once at the composition root instead and read through [LocalVideoCardPreferences].
 */
@Immutable
data class VideoCardPreferences(
    val deArrowEnabled: Boolean = false,
    val deArrowBadgeEnabled: Boolean = false,
    val actionsEnabled: Boolean = false,
    val markWatchedEnabled: Boolean = false,
    val upcomingReminderIds: Set<String> = emptySet(),
    val showWatchProgress: Boolean = true,
    val originalTitlesEnabled: Boolean = false,
)

/**
 * Static because these change only when the user edits a setting: reads cost nothing, and the
 * rare write invalidates the subtree wholesale instead of being tracked per reader.
 */
val LocalVideoCardPreferences = staticCompositionLocalOf { VideoCardPreferences() }

/**
 * Watch progress for every video in history, backed by one Room observer.
 *
 * Cards used to open a `getVideoHistory(id)` query each. Handing them the map directly would
 * trade that for the opposite problem — one progress write recomposing every visible card — so
 * lookups go through [rememberWatchProgress], which derives per-id state.
 */
@Stable
class VideoWatchProgressStore internal constructor(
    private val entries: State<Map<String, Float>>,
) {
    internal fun progressFor(videoId: String): Float? = entries.value[videoId]

    internal companion object {
        val Empty = VideoWatchProgressStore(mutableStateOf(emptyMap()))
    }
}

val LocalVideoWatchProgress = staticCompositionLocalOf { VideoWatchProgressStore.Empty }

/**
 * Watch progress for [videoId] as a card renders it, or null when there is nothing to show.
 *
 * `derivedStateOf` is what keeps the shared map from becoming a global invalidation: a card is
 * recomposed only when its own entry changes, not when any video's progress is written.
 */
@Composable
fun rememberWatchProgress(videoId: String): Float? {
    val store = LocalVideoWatchProgress.current
    val progress = remember(store, videoId) { derivedStateOf { store.progressFor(videoId) } }
    return progress.value
}

internal const val WATCHED_PROGRESS_THRESHOLD = 0.90f

/**
 * Whether a card should read as watched. Marking a video watched writes a history entry at its full
 * length, so the progress store is the one answer for every screen.
 */
internal fun isWatchedProgress(watchProgress: Float?): Boolean = (watchProgress ?: 0f) >= WATCHED_PROGRESS_THRESHOLD

/** The feedback a card sends without opening its sheet. */
@Stable
class VideoCardActions(
    val onInterested: (Video) -> Unit,
    val onNotInterested: (Video) -> Unit,
    val onWatched: (Video) -> Unit,
) {
    internal companion object {
        val None = VideoCardActions({}, {}, {})
    }
}

val LocalVideoCardActions = staticCompositionLocalOf { VideoCardActions.None }

/**
 * Installs the shared card state. Must wrap any tree that renders video cards; without it cards
 * fall back to defaults (settings off, no progress bars, actions that do nothing). Installed once at
 * the activity root, so [quickActions] is the activity's instance and no card looks one up itself.
 */
@Composable
fun ProvideVideoCardState(
    originalTitles: OriginalTitleRepository?,
    quickActions: QuickActionsViewModel = sharedQuickActionsViewModel(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val actions =
        remember(quickActions) {
            VideoCardActions(
                onInterested = quickActions::markAsInteresting,
                onNotInterested = quickActions::markNotInterested,
                onWatched = quickActions::markAsWatched,
            )
        }

    val playerPreferences = remember(context) { PlayerPreferences(context) }
    val preferencesFlow =
        remember(playerPreferences) {
            combine(
                playerPreferences.deArrowEnabled,
                playerPreferences.deArrowBadgeEnabled,
                playerPreferences.videoCardActionsEnabled,
                playerPreferences.videoCardMarkWatchedEnabled,
                playerPreferences.upcomingVideoReminderIds,
            ) { deArrow, deArrowBadge, actions, markWatched, reminders ->
                VideoCardPreferences(deArrow, deArrowBadge, actions, markWatched, reminders)
            }.combine(playerPreferences.showWatchProgress) { cardPreferences, showWatchProgress ->
                cardPreferences.copy(showWatchProgress = showWatchProgress)
            }.combine(playerPreferences.originalTitles) { cardPreferences, originalTitles ->
                cardPreferences.copy(originalTitlesEnabled = originalTitles)
            }.distinctUntilChanged()
        }
    val preferences by preferencesFlow.collectAsStateWithLifecycle(VideoCardPreferences())

    val thumbnailQualitiesFlow =
        remember(playerPreferences) {
            playerPreferences.thumbnailQualityWifi
                .combine(playerPreferences.thumbnailQualityCellular, ::Pair)
                .distinctUntilChanged()
        }
    val thumbnailQualities by thumbnailQualitiesFlow.collectAsStateWithLifecycle(null)
    val isWifi = rememberIsOnWifi()
    val thumbnailQuality = thumbnailQualities?.let { (wifi, cellular) -> ThumbnailQuality.effective(isWifi, wifi, cellular) }

    val progressFlow =
        remember(context) {
            ViewHistory
                .getInstance(context)
                .getAllWatchProgress()
                .map { entries -> entries.toWatchProgressMap() }
                .distinctUntilChanged()
        }
    val progressEntries = progressFlow.collectAsStateWithLifecycle(emptyMap())
    val progressStore = remember(progressEntries) { VideoWatchProgressStore(progressEntries) }

    CompositionLocalProvider(
        LocalVideoCardPreferences provides preferences,
        LocalVideoWatchProgress provides progressStore,
        LocalVideoCardActions provides actions,
        LocalThumbnailQuality provides thumbnailQuality,
        LocalOriginalTitles provides originalTitles,
        content = content,
    )
}

/**
 * Any video in watch history with at least 1 second watched shows its blue progress bar right at
 * the saved position (minimum 2% visibility for very long videos, full bar at 92%+).
 */
internal fun List<WatchProgress>.toWatchProgressMap(): Map<String, Float> =
    buildMap {
        this@toWatchProgressMap.forEach { entry ->
            if (entry.duration <= 0 || entry.position < 1_000L) return@forEach
            val fraction = (entry.position.toFloat() / entry.duration.toFloat()).coerceIn(0f, 1f)
            val displayFraction = if (fraction >= 0.92f) 1f else fraction.coerceAtLeast(0.02f)
            put(entry.videoId, displayFraction)
        }
    }

/** Which of a card's sheets is open. Kept apart from [VideoCardState] so a new title or progress value never closes one. */
@Stable
internal class VideoCardSheetState {
    var showQuickActions by mutableStateOf(false)
    var showCollaborators by mutableStateOf(false)
}

/** Everything a card shows about [video], resolved once for every card layout. */
@Stable
internal class VideoCardState(
    val video: Video,
    val title: String,
    val thumbnailUrl: String,
    val showDeArrowBadge: Boolean,
    val channelName: String,
    val collaborators: List<VideoCollaborator>,
    val watchProgress: Float?,
    val showReminderBadge: Boolean,
    val sheets: VideoCardSheetState,
) {
    val avatarUrls: List<String> get() = video.channelAvatarUrls(collaborators)

    val isWatched: Boolean get() = isWatchedProgress(watchProgress)

    /** A collaboration opens the list of its channels; a single channel opens directly. */
    fun openChannel(navigator: MediaNavigator) {
        if (collaborators.size > 1) {
            sheets.showCollaborators = true
        } else {
            navigator.openChannel(video.channelId)
        }
    }
}

@Composable
internal fun rememberVideoCardState(video: Video): VideoCardState {
    val preferences = LocalVideoCardPreferences.current
    val deArrow = rememberDeArrowResult(video.id, preferences.deArrowEnabled)
    val originalTitle = rememberOriginalTitle(video.id, preferences.originalTitlesEnabled && deArrow?.title == null)
    val collaborators = rememberCollaboratorItems(video)
    val channelName = rememberCollaboratorChannelDisplayName(video.channelName, collaborators)
    val watchProgress = rememberWatchProgress(video.id)
    val sheets = remember { VideoCardSheetState() }
    return VideoCardState(
        video = video,
        title = deArrow?.title ?: originalTitle ?: video.title,
        thumbnailUrl = deArrow?.thumbnailUrl ?: video.thumbnailUrl,
        showDeArrowBadge = deArrow != null && preferences.deArrowBadgeEnabled,
        channelName = channelName,
        collaborators = collaborators,
        watchProgress = watchProgress,
        showReminderBadge = video.isUpcoming && video.id in preferences.upcomingReminderIds,
        sheets = sheets,
    )
}
