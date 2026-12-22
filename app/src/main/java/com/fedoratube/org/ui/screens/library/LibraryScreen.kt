package com.fedoratube.org.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.fedoratube.org.R
import com.fedoratube.org.data.local.entity.DownloadWithItems
import com.fedoratube.org.data.model.PlaylistInfo
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.music.DownloadedTrack
import com.fedoratube.org.data.music.model.MusicTrack
import com.fedoratube.org.data.video.DownloadProgressUpdate
import com.fedoratube.org.data.video.DownloadedVideo
import com.fedoratube.org.ui.OnTabReselected
import com.fedoratube.org.ui.components.PlaylistCard
import com.fedoratube.org.ui.components.PlaylistCardLayout
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.layout.flowBottomContentPadding
import com.fedoratube.org.ui.components.layout.navigation.FlowTab
import com.fedoratube.org.ui.components.layout.topbar.FlowGlobalActionsMode
import com.fedoratube.org.ui.components.layout.topbar.FlowTopBar
import com.fedoratube.org.ui.components.layout.topbar.LocalFlowGlobalActions
import com.fedoratube.org.ui.components.library.ActiveDownloadActions
import com.fedoratube.org.ui.components.library.ActiveDownloadRow
import com.fedoratube.org.ui.components.library.LibrarySection
import com.fedoratube.org.ui.components.library.MusicDownloadRow
import com.fedoratube.org.ui.components.library.CircularSelectBadge
import com.fedoratube.org.ui.components.library.PlaylistCreationTarget
import com.fedoratube.org.ui.components.library.PlaylistVideoRow
import com.fedoratube.org.ui.components.library.VideoDownloadItem
import com.fedoratube.org.ui.components.shared.CollectionEditDialog
import com.fedoratube.org.ui.components.shared.ExplicitBadge
import com.fedoratube.org.ui.components.shared.FlowAlertDialog
import com.fedoratube.org.ui.components.shared.FlowEmptyState
import com.fedoratube.org.ui.components.shared.FlowSectionHeader
import com.fedoratube.org.ui.components.shared.FlowSelectionAction
import com.fedoratube.org.ui.components.shared.FlowSelectionToolbar
import com.fedoratube.org.ui.components.shared.MediaKind
import com.fedoratube.org.ui.utils.smoothScrollFrameRate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val TabRowHeight = 42.dp
private val IndicatorHeight = 2.5.dp
private val IndicatorWidth = 28.dp

@Composable
fun LibraryScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToPlaylists: (MediaKind?) -> Unit,
    onNavigateToLikedVideos: () -> Unit,
    onNavigateToLikedMusic: () -> Unit,
    onNavigateToWatchLater: () -> Unit,
    onNavigateToLocalMedia: () -> Unit = {},
    onNavigateToNotes: () -> Unit,
    onNavigateToDownloads: () -> Unit = {},
    onManageData: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onVideoClick: (Video) -> Unit,
    onMusicClick: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onPlaylistClick: (String) -> Unit = {},
    onMusicPlaylistClick: (String) -> Unit = {},
    onDownloadedVideoClick: (List<DownloadedVideo>, Int) -> Unit = { _, _ -> },
    onDownloadedMusicClick: (List<DownloadedTrack>, Int) -> Unit = { _, _ -> },
    topCategoryTabs: List<FlowTab> = emptyList(),
    onCategorySelected: (FlowTab) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0) { 3 }
    val downloadedVideos by viewModel.fullDownloadedVideos.collectAsStateWithLifecycle()
    val incompleteDownloads by viewModel.incompleteVideoDownloads.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val mergingVideoIds by viewModel.mergingVideoIds.collectAsStateWithLifecycle()
    val watchLaterVideos by viewModel.fullWatchLaterVideos.collectAsStateWithLifecycle()
    val playlists by viewModel.combinedPlaylists.collectAsStateWithLifecycle()

    var pendingCancelDownload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmRemoveAllIncomplete by remember { mutableStateOf(false) }

    var downloadSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedDownloadVideoIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    var watchLaterSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedWatchLaterVideoIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    var playlistSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedPlaylistIds by rememberSaveable { mutableStateOf(setOf<String>()) }

    val currentTabItemCount = when (pagerState.currentPage) {
        0 -> (downloadedVideos?.size ?: 0) + incompleteDownloads.size
        1 -> watchLaterVideos?.size ?: 0
        2 -> playlists?.size ?: 0
        else -> 0
    }

    var historyShelfHeightPx by remember { mutableFloatStateOf(0f) }
    var scrollOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pagerState.currentPage, currentTabItemCount) {
        if (currentTabItemCount < 4) {
            scrollOffsetPx = 0f
        }
    }

    val isAnySelectionMode = when (pagerState.currentPage) {
        0 -> downloadSelectionMode
        1 -> watchLaterSelectionMode
        2 -> playlistSelectionMode
        else -> false
    }
    BackHandler(enabled = isAnySelectionMode) {
        when (pagerState.currentPage) {
            0 -> {
                downloadSelectionMode = false
                selectedDownloadVideoIds = emptySet()
            }
            1 -> {
                watchLaterSelectionMode = false
                selectedWatchLaterVideoIds = emptySet()
            }
            2 -> {
                playlistSelectionMode = false
                selectedPlaylistIds = emptySet()
            }
        }
    }

    OnTabReselected(FlowTab.Library.route) {
        coroutineScope.launch {
            scrollOffsetPx = 0f
            pagerState.scrollToPage(0)
        }
    }

    val nestedScrollConnection = remember(historyShelfHeightPx, currentTabItemCount) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (currentTabItemCount < 4) return Offset.Zero
                val delta = available.y
                if (delta < 0 && historyShelfHeightPx > 0f) {
                    val oldOffset = scrollOffsetPx
                    val newOffset = (scrollOffsetPx + delta).coerceIn(-historyShelfHeightPx, 0f)
                    val consumed = newOffset - oldOffset
                    scrollOffsetPx = newOffset
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (currentTabItemCount < 4) return Offset.Zero
                val delta = available.y
                if (delta > 0 && historyShelfHeightPx > 0f) {
                    val oldOffset = scrollOffsetPx
                    val newOffset = (scrollOffsetPx + delta).coerceIn(-historyShelfHeightPx, 0f)
                    val consumed = newOffset - oldOffset
                    scrollOffsetPx = newOffset
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            FlowTopBar(
                title = stringResource(R.string.library),
                globalActions = FlowGlobalActionsMode.None,
                actions = {
                    val globalActions = LocalFlowGlobalActions.current
                    if (globalActions != null) {
                        IconButton(onClick = globalActions.onOpenSettings) {
                            Icon(
                                imageVector = IosIcons.Gearshape,
                                contentDescription = stringResource(R.string.settings),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        BoxWithConstraints(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
                    .nestedScroll(nestedScrollConnection),
        ) {
            val totalHeight = maxHeight
            val historyShelfHeightDp = with(LocalDensity.current) { historyShelfHeightPx.toDp() }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(totalHeight + historyShelfHeightDp)
                        .offset { IntOffset(0, scrollOffsetPx.roundToInt()) },
            ) {
                // 1. Watch History Carousel Shelf
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                historyShelfHeightPx = size.height.toFloat()
                            },
                ) {
                    LibraryMediaShelfRoute(
                        section = LibrarySection.HISTORY,
                        itemsFlow = viewModel.history,
                        onTitleClick = onNavigateToHistory,
                        onVideoClick = onVideoClick,
                        onMusicClick = onMusicClick,
                        onDownloadedVideoClick = onDownloadedVideoClick,
                        onDownloadedMusicClick = onDownloadedMusicClick,
                    )
                }

                // 2. Sliding Category Tabs Row: Downloads, Watch later, Playlists, Notes
                LibraryCategoryTabsRow(
                    pagerState = pagerState,
                    onTabSelected = { page ->
                        coroutineScope.launch { pagerState.animateScrollToPage(page) }
                    },
                )

                // 3. Category Feeds (Horizontal Pager)
                HorizontalPager(
                    state = pagerState,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .smoothScrollFrameRate(pagerState.isScrollInProgress),
                ) { page ->
                    when (page) {
                        0 -> DownloadsFeed(
                            downloadedVideos = downloadedVideos.orEmpty(),
                            incompleteDownloads = incompleteDownloads,
                            progress = downloadProgress,
                            mergingIds = mergingVideoIds,
                            activeActions =
                                ActiveDownloadActions(
                                    onPause = viewModel::pauseVideoDownload,
                                    onResume = viewModel::resumeVideoDownload,
                                    onRetry = viewModel::retryVideoDownload,
                                    onCancel = { id, title -> pendingCancelDownload = id to title },
                                    onCancelAll = { confirmRemoveAllIncomplete = true },
                                ),
                            selectionMode = downloadSelectionMode,
                            selectedVideoIds = selectedDownloadVideoIds,
                            onSelect = { id ->
                                downloadSelectionMode = true
                                selectedDownloadVideoIds = selectedDownloadVideoIds + id
                            },
                            onToggle = { id ->
                                val next = if (id in selectedDownloadVideoIds) selectedDownloadVideoIds - id else selectedDownloadVideoIds + id
                                selectedDownloadVideoIds = next
                                if (next.isEmpty()) downloadSelectionMode = false
                            },
                            onDownloadedVideoClick = onDownloadedVideoClick,
                            onDeleteVideo = { viewModel.deleteDownloadedVideo(it) },
                        )
                        1 -> WatchLaterFeed(
                            watchLaterVideos = watchLaterVideos.orEmpty(),
                            selectionMode = watchLaterSelectionMode,
                            selectedVideoIds = selectedWatchLaterVideoIds,
                            onSelect = { id ->
                                watchLaterSelectionMode = true
                                selectedWatchLaterVideoIds = selectedWatchLaterVideoIds + id
                            },
                            onToggle = { id ->
                                val next = if (id in selectedWatchLaterVideoIds) selectedWatchLaterVideoIds - id else selectedWatchLaterVideoIds + id
                                selectedWatchLaterVideoIds = next
                                if (next.isEmpty()) watchLaterSelectionMode = false
                            },
                            onVideoClick = onVideoClick,
                            onRemoveFromWatchLater = { viewModel.removeFromWatchLater(it) },
                        )
                        2 -> PlaylistsFeed(
                            playlists = playlists.orEmpty(),
                            selectionMode = playlistSelectionMode,
                            selectedPlaylistIds = selectedPlaylistIds,
                            onSelect = { id ->
                                playlistSelectionMode = true
                                selectedPlaylistIds = selectedPlaylistIds + id
                            },
                            onToggle = { id ->
                                val next = if (id in selectedPlaylistIds) selectedPlaylistIds - id else selectedPlaylistIds + id
                                selectedPlaylistIds = next
                                if (next.isEmpty()) playlistSelectionMode = false
                            },
                            onPlaylistClick = { id -> onPlaylistClick(id) },
                            onMusicPlaylistClick = { id -> onMusicPlaylistClick(id) },
                            onCreateVideoPlaylist = { name, desc -> viewModel.createVideoPlaylist(name, desc) },
                            onCreateMusicPlaylist = { name, desc -> viewModel.createMusicPlaylist(name, desc) },
                        )
                    }
                }
            }

            // Fixed bottom delete toolbar that does NOT scroll with the feed
            val currentSelectedCount = when (pagerState.currentPage) {
                0 -> selectedDownloadVideoIds.size
                1 -> selectedWatchLaterVideoIds.size
                2 -> selectedPlaylistIds.size
                else -> 0
            }
            val showSelectionToolbar = when (pagerState.currentPage) {
                0 -> downloadSelectionMode && selectedDownloadVideoIds.isNotEmpty()
                1 -> watchLaterSelectionMode && selectedWatchLaterVideoIds.isNotEmpty()
                2 -> playlistSelectionMode && selectedPlaylistIds.isNotEmpty()
                else -> false
            }

            FlowSelectionToolbar(
                visible = showSelectionToolbar,
                summary = pluralStringResource(R.plurals.selected_count_template, currentSelectedCount, currentSelectedCount),
                actions = listOf(
                    FlowSelectionAction(IosIcons.Trash, stringResource(R.string.action_delete)) {
                        when (pagerState.currentPage) {
                            0 -> {
                                selectedDownloadVideoIds.forEach { viewModel.deleteDownloadedVideo(it) }
                                downloadSelectionMode = false
                                selectedDownloadVideoIds = emptySet()
                            }
                            1 -> {
                                selectedWatchLaterVideoIds.forEach { viewModel.removeFromWatchLater(it) }
                                watchLaterSelectionMode = false
                                selectedWatchLaterVideoIds = emptySet()
                            }
                            2 -> {
                                selectedPlaylistIds.forEach { viewModel.deletePlaylist(it) }
                                playlistSelectionMode = false
                                selectedPlaylistIds = emptySet()
                            }
                        }
                    }
                ),
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    pendingCancelDownload?.let { (videoId, title) ->
        FlowAlertDialog(
            onDismissRequest = { pendingCancelDownload = null },
            title = { Text(stringResource(R.string.delete_download_dialog_title)) },
            text = { Text(stringResource(R.string.delete_download_dialog_text, title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.cancelVideoDownload(videoId)
                        pendingCancelDownload = null
                    },
                ) {
                    Text(text = stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelDownload = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (confirmRemoveAllIncomplete && incompleteDownloads.isNotEmpty()) {
        FlowAlertDialog(
            onDismissRequest = { confirmRemoveAllIncomplete = false },
            title = { Text(stringResource(R.string.remove_incomplete_downloads)) },
            text = {
                Text(
                    pluralStringResource(
                        R.plurals.remove_incomplete_downloads_message,
                        incompleteDownloads.size,
                        incompleteDownloads.size,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeIncompleteVideoDownloads()
                        confirmRemoveAllIncomplete = false
                    },
                ) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveAllIncomplete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

/**
 * YouTube-style sliding category tabs row: Downloads, Watch later, Playlists, Notes
 * with animated underline indicator.
 */
@Composable
private fun LibraryCategoryTabsRow(
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        stringResource(R.string.downloads_title),
        stringResource(R.string.watch_later),
        stringResource(R.string.library_playlists_label),
    )

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(TabRowHeight)
                .background(MaterialTheme.colorScheme.background),
    ) {
        val tabWidth = maxWidth / tabs.size
        val indicatorOffset = tabWidth * (pagerState.currentPage + pagerState.currentPageOffsetFraction) + (tabWidth - IndicatorWidth) / 2
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = pagerState.currentPage == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    },
                    animationSpec = tween(150),
                    label = "tabTextColor",
                )
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                onTabSelected(index)
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        color = textColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = indicatorOffset)
                    .width(IndicatorWidth)
                    .height(IndicatorHeight)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun DownloadsFeed(
    downloadedVideos: List<DownloadedVideo>,
    incompleteDownloads: List<DownloadWithItems>,
    progress: Map<String, DownloadProgressUpdate>,
    mergingIds: Set<String>,
    activeActions: ActiveDownloadActions,
    selectionMode: Boolean,
    selectedVideoIds: Set<String>,
    onSelect: (String) -> Unit,
    onToggle: (String) -> Unit,
    onDownloadedVideoClick: (List<DownloadedVideo>, Int) -> Unit,
    onDeleteVideo: (String) -> Unit,
) {
    if (downloadedVideos.isEmpty() && incompleteDownloads.isEmpty()) {
        FlowEmptyState(
            title = stringResource(R.string.downloads_title),
            subtitle = stringResource(R.string.library_empty_body),
            icon = IosIcons.ArrowDownCircle,
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize().padding(top = 96.dp),
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = flowBottomContentPadding()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (incompleteDownloads.isNotEmpty()) {
                item(key = "section_active_downloads") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.downloads_section_in_progress),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = incompleteDownloads.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp).weight(1f),
                        )
                        IconButton(onClick = activeActions.onCancelAll) {
                            Icon(
                                Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(R.string.remove_incomplete_downloads),
                            )
                        }
                    }
                }
                items(incompleteDownloads, key = { "active_${it.download.videoId}" }) { download ->
                    val id = download.download.videoId
                    ActiveDownloadRow(
                        download = download,
                        progress = progress[id],
                        isMerging = id in mergingIds,
                        onPauseClick = { activeActions.onPause(id) },
                        onResumeClick = { activeActions.onResume(id) },
                        onRetryClick = { activeActions.onRetry(id) },
                        onCancelClick = { activeActions.onCancel(id, download.download.title) },
                    )
                }
                if (downloadedVideos.isNotEmpty()) {
                    item(key = "section_downloaded_videos") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.downloads_section_downloaded),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = downloadedVideos.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
            itemsIndexed(downloadedVideos, key = { _, v -> "v_${v.video.id}" }) { index, video ->
                val isSelected = video.video.id in selectedVideoIds
                VideoDownloadItem(
                    video = video,
                    asCard = false,
                    selectionMode = selectionMode,
                    selected = isSelected,
                    onClick = {
                        if (selectionMode) {
                            onToggle(video.video.id)
                        } else {
                            onDownloadedVideoClick(downloadedVideos, index)
                        }
                    },
                    onLongClick = {
                        onSelect(video.video.id)
                    },
                    onDeleteClick = { onDeleteVideo(video.video.id) },
                )
            }
        }
    }
}

@Composable
private fun WatchLaterFeed(
    watchLaterVideos: List<Video>,
    selectionMode: Boolean,
    selectedVideoIds: Set<String>,
    onSelect: (String) -> Unit,
    onToggle: (String) -> Unit,
    onVideoClick: (Video) -> Unit,
    onRemoveFromWatchLater: (String) -> Unit,
) {
    if (watchLaterVideos.isEmpty()) {
        FlowEmptyState(
            title = stringResource(R.string.watch_later),
            subtitle = stringResource(R.string.no_videos_saved_body),
            icon = IosIcons.Clock,
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize().padding(top = 96.dp),
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = flowBottomContentPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(watchLaterVideos, key = { it.id }) { video ->
                val isSelected = video.id in selectedVideoIds
                PlaylistVideoRow(
                    video = video,
                    isSelected = isSelected,
                    inSelectionMode = selectionMode,
                    canModify = false,
                    reorderModifier = Modifier,
                    dragHandleModifier = Modifier,
                    showDragHandle = false,
                    showAddedDate = false,
                    isWatchLater = true,
                    onRemove = { onRemoveFromWatchLater(video.id) },
                    onClick = {
                        if (selectionMode) {
                            onToggle(video.id)
                        } else {
                            onVideoClick(video)
                        }
                    },
                    onLongClick = {
                        onSelect(video.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun PlaylistsFeed(
    playlists: List<Pair<PlaylistInfo, Boolean>>,
    selectionMode: Boolean,
    selectedPlaylistIds: Set<String>,
    onSelect: (String) -> Unit,
    onToggle: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onMusicPlaylistClick: (String) -> Unit,
    onCreateVideoPlaylist: (String, String) -> Unit,
    onCreateMusicPlaylist: (String, String) -> Unit,
) {
    var creationTarget by remember { mutableStateOf<PlaylistCreationTarget?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = flowBottomContentPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Playlist creation system below playlist category tabs
        item(key = "create_playlists_row") {
            FlowGlassButton(
                icon = Icons.Outlined.VideoLibrary,
                label = stringResource(R.string.create_new_playlist),
                onClick = { creationTarget = PlaylistCreationTarget.Video },
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
        }

        if (playlists.isEmpty()) {
            item(key = "empty_playlists") {
                FlowEmptyState(
                    title = stringResource(R.string.no_playlists_found),
                    icon = Icons.Outlined.PlaylistPlay,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }
        } else {
            items(playlists, key = { it.first.id }) { (playlist, isMusic) ->
                val isSelected = playlist.id in selectedPlaylistIds
                PlaylistCard(
                    playlist = playlist,
                    isMusic = isMusic,
                    selected = isSelected,
                    selectionMode = selectionMode,
                    onClick = {
                        if (selectionMode) {
                            onToggle(playlist.id)
                        } else {
                            if (isMusic) {
                                onMusicPlaylistClick(playlist.id)
                            } else {
                                onPlaylistClick(playlist.id)
                            }
                        }
                    },
                    onLongClick = {
                        onSelect(playlist.id)
                    },
                    layout = PlaylistCardLayout.LIST,
                )
            }
        }
    }

    creationTarget?.let { target ->
        val isVideo = target == PlaylistCreationTarget.Video
        CollectionEditDialog(
            title = stringResource(if (isVideo) R.string.create_new_playlist else R.string.new_playlist_button),
            confirmLabel = stringResource(R.string.create),
            icon = if (isVideo) Icons.Outlined.VideoLibrary else Icons.Outlined.MusicNote,
            onDismiss = { creationTarget = null },
            onConfirm = { name, description ->
                if (isVideo) {
                    onCreateVideoPlaylist(name, description.orEmpty())
                } else {
                    onCreateMusicPlaylist(name, description.orEmpty())
                }
                creationTarget = null
            },
        )
    }
}


/**
 * Modern iOS liquid glass-style action button with subtle translucent backdrop and outline border.
 */
@Composable
private fun FlowGlassButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Color.White,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
