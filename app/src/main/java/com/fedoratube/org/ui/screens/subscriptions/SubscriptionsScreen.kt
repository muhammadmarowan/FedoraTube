package com.fedoratube.org.ui.screens.subscriptions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.SideEffect
import kotlin.math.roundToInt
import com.fedoratube.org.ui.components.layout.LocalHideBottomBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.fedoratube.org.R
import com.fedoratube.org.data.local.HomeFeedColumns
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.model.Channel
import com.fedoratube.org.data.model.SubscriptionGroup
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.data.feed.ShortsQueueSource
import com.fedoratube.org.ui.TabScrollEventBus
import com.fedoratube.org.ui.components.layout.LocalFlowBottomInsets
import com.fedoratube.org.ui.components.layout.floatAboveBottomChrome
import com.fedoratube.org.ui.components.layout.topbar.FlowSearchTopBar
import com.fedoratube.org.ui.components.layout.topbar.FlowTopBar
import com.fedoratube.org.ui.components.shared.FlowCommentsBottomSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private const val STALE_REFRESH_INTERVAL_MS = 3 * 60 * 1000L

@Composable
fun SubscriptionsScreen(
    onVideoClick: (Video) -> Unit,
    onChannelClick: (Channel) -> Unit = {},
    topCategoryTabs: List<com.fedoratube.org.ui.components.layout.navigation.FlowTab> = emptyList(),
    onCategorySelected: (com.fedoratube.org.ui.components.layout.navigation.FlowTab) -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    openMusicSubscriptions: Boolean = false,
    onMusicSubscriptionsOpened: () -> Unit = {},
    viewModel: SubscriptionsViewModel = sharedSubscriptionsViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val columnPreference by remember(context) { PlayerPreferences(context) }
        .homeFeedColumns
        .collectAsStateWithLifecycle(HomeFeedColumns.AUTO)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val feedGridState = rememberLazyGridState()
    var isManagingSubs by rememberSaveable { mutableStateOf(false) }

    val density = LocalDensity.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val topBarHeightPx = with(density) { 56.dp.toPx() } + statusTopPx.toFloat()

    SideEffect {
        val targetLimit = if (isManagingSubs) 0f else -topBarHeightPx
        if (scrollBehavior.state.heightOffsetLimit != targetLimit) {
            scrollBehavior.state.heightOffsetLimit = targetLimit
        }
        if (isManagingSubs && scrollBehavior.state.heightOffset != 0f) {
            scrollBehavior.state.heightOffset = 0f
        }
    }

    val currentOffsetPx = if (isManagingSubs) 0 else scrollBehavior.state.heightOffset.roundToInt()

    val hideBottomBar = LocalHideBottomBar.current
    LaunchedEffect(isManagingSubs) {
        hideBottomBar.value = isManagingSubs
    }
    DisposableEffect(Unit) {
        onDispose {
            hideBottomBar.value = false
        }
    }

    LaunchedEffect(openMusicSubscriptions) {
        if (!openMusicSubscriptions) return@LaunchedEffect
        isManagingSubs = true
        onMusicSubscriptionsOpened()
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showGroupsDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<SubscriptionGroup?>(null) }

    LaunchedEffect(viewModel) { viewModel.ensureStarted() }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refreshIfStaleOrMissedUploads()
            while (true) {
                delay(STALE_REFRESH_INTERVAL_MS)
                viewModel.refreshIfStaleOrMissedUploads()
            }
        }
    }

    LaunchedEffect(Unit) {
        TabScrollEventBus.scrollToTopEvents
            .filter { it == "subscriptions" }
            .collectLatest {
                if (feedGridState.firstVisibleItemIndex > 4) {
                    feedGridState.scrollToItem(4)
                }
                feedGridState.animateScrollToItem(0)
                delay(120)
                viewModel.refreshFeed()
            }
    }

    val sortedChannels =
        remember(uiState.subscribedChannels, uiState.sortMode, uiState.recentVideos) {
            sortSubscriptions(uiState.subscribedChannels, uiState.sortMode, uiState.recentVideos)
        }
    val topChannels =
        remember(sortedChannels) {
            quickAccessOrder(sortedChannels)
        }
    val subscribedChannelIds =
        remember(uiState.subscribedChannels) {
            uiState.subscribedChannels.mapTo(HashSet(uiState.subscribedChannels.size)) { it.id }
        }
    val videos =
        remember(uiState.recentVideos, subscribedChannelIds) {
            if (subscribedChannelIds.isEmpty()) {
                emptyList()
            } else {
                uiState.recentVideos.filter { it.channelId in subscribedChannelIds }
            }
        }

    LaunchedEffect(feedGridState, videos, isManagingSubs) {
        if (isManagingSubs) {
            viewModel.updateVisibleVideoIds(emptySet())
            return@LaunchedEffect
        }

        val feedVideoIds = videos.mapTo(HashSet(videos.size)) { it.id }
        snapshotFlow {
            feedGridState.layoutInfo.visibleItemsInfo
                .mapNotNull { item -> item.key as? String }
                .toSet()
        }.collectLatest { visibleKeys ->
            viewModel.updateVisibleVideoIds(visibleKeys.filterTo(HashSet()) { it in feedVideoIds })
        }
    }

    val subPreferences = androidx.compose.runtime.remember(context) { com.fedoratube.org.data.local.PlayerPreferences(context) }
    val isFeedPlaybackEnabled by subPreferences.feedPlaybackEnabled.collectAsStateWithLifecycle(initialValue = true)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            com.fedoratube.org.player.feed.FeedPlaybackManager.stop()
        }
    }

    LaunchedEffect(feedGridState, videos, isManagingSubs, isFeedPlaybackEnabled) {
        if (!isFeedPlaybackEnabled || isManagingSubs || videos.isEmpty()) {
            com.fedoratube.org.player.feed.FeedPlaybackManager.stop()
            return@LaunchedEffect
        }
        snapshotFlow {
            val info = feedGridState.layoutInfo
            val visible = info.visibleItemsInfo
            val vStart = info.viewportStartOffset
            val vEnd = info.viewportEndOffset
            var bestVideo: com.fedoratube.org.data.model.Video? = null
            var bestFrac = 0f
            for (item in visible) {
                val key = item.key as? String ?: continue
                val videoId = key.removePrefix("v_")
                val video = videos.firstOrNull { it.id == videoId } ?: continue
                val top = item.offset.y
                val bottom = top + item.size.height
                val vis = (minOf(bottom, vEnd) - maxOf(top, vStart)).coerceAtLeast(0)
                val frac = if (item.size.height > 0) vis.toFloat() / item.size.height else 0f
                if (frac >= 0.50f && frac > bestFrac) {
                    bestFrac = frac
                    bestVideo = video
                }
            }
            bestVideo
        }.collectLatest { video ->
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

    DisposableEffect(viewModel) {
        onDispose { viewModel.updateVisibleVideoIds(emptySet()) }
    }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val layoutHeight = (placeable.height + currentOffsetPx).coerceIn(0, placeable.height)
                            layout(placeable.width, layoutHeight) {
                                placeable.place(0, currentOffsetPx)
                            }
                        },
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    if (isManagingSubs) {
                        com.fedoratube.org.ui.components.layout.topbar.FlowTopBar(
                            title = "All subscriptions",
                            onBack = {
                                isManagingSubs = false
                                searchQuery = ""
                            },
                            windowInsets = WindowInsets(0),
                            globalActions = com.fedoratube.org.ui.components.layout.topbar.FlowGlobalActionsMode.None,
                            actions = {
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterAlt,
                                            contentDescription = stringResource(R.string.subscriptions_sort_label),
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                    ) {
                                        Text(
                                            text = stringResource(R.string.subscriptions_sort_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                        SubscriptionSortMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = { Text(stringResource(mode.labelRes())) },
                                                onClick = {
                                                    viewModel.setSortMode(mode)
                                                    showSortMenu = false
                                                },
                                                trailingIcon = {
                                                    if (uiState.sortMode == mode) {
                                                        Icon(Icons.Default.Check, contentDescription = null)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = onSearchClick) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.search),
                                    )
                                }
                            },
                        )
                    } else {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_fedora_tube_wordmark),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier.height(26.dp),
                                contentScale = ContentScale.FillHeight,
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = onNotificationClick) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.notifications),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = onSearchClick) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.search_subscriptions),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = isManagingSubs,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(200)) { -it / 8 } + fadeOut(tween(180)))
                        } else {
                            (slideInHorizontally(tween(240)) { -it / 8 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(180)))
                        }
                    },
                    label = "subscriptionsMode",
                ) { manageMode ->
                    if (manageMode) {
                        SubscriptionsManageContent(
                            channels = sortedChannels,
                            searchQuery = searchQuery,
                            notificationStates = uiState.notificationStates,
                            excludedShortsChannelIds = uiState.excludedShortsChannelIds,
                            onChannelClick = onChannelClick,
                            onNotificationChange = viewModel::updateNotificationState,
                            onShortsExcludeChange = viewModel::setShortsChannelExcluded,
                            onUnsubscribe = { channel ->
                                scope.launch {
                                    unsubscribeWithUndo(
                                        viewModel = viewModel,
                                        channel = channel,
                                        snackbarHostState = snackbarHostState,
                                        unsubscribedMessage =
                                            context.getString(R.string.unsubscribed_from_template, channel.name),
                                        undoLabel = context.getString(R.string.undo),
                                    )
                                }
                            },
                        )
                    } else if (uiState.subscribedChannels.isEmpty()) {
                        SubscriptionsEmptyState(modifier = Modifier.fillMaxSize())
                    } else {
                        SubscriptionsFeedContent(
                            state = uiState,
                            videos = videos,
                            topChannels = topChannels,
                            gridState = feedGridState,
                            columnPreference = columnPreference,
                            onRefresh = viewModel::refreshFeed,
                            onVideoClick = onVideoClick,
                            onChannelClick = { channel ->
                                viewModel.selectChannel(channel.id)
                                scope.launch { feedGridState.animateScrollToItem(0) }
                            },
                            onChannelLongClick = onChannelClick,
                            onViewAllClick = {
                                isManagingSubs = true
                            },
                            onRetryFailedChannels = viewModel::retryFailedChannels,
                            onDismissFailedChannels = viewModel::dismissFailedChannels,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).floatAboveBottomChrome(LocalFlowBottomInsets.current),
        )
    }

    if (showGroupsDialog) {
        SubscriptionGroupsManagerDialog(
            groups = uiState.groups,
            onDismiss = { showGroupsDialog = false },
            onCreateNew = {
                editingGroup = null
                showGroupsDialog = false
                showCreateGroupDialog = true
            },
            onEdit = { group ->
                editingGroup = group
                showGroupsDialog = false
                showCreateGroupDialog = true
            },
            onDelete = { group -> viewModel.deleteGroup(group.name) },
            onReorder = viewModel::reorderGroups,
        )
    }

    if (showCreateGroupDialog) {
        SubscriptionCreateEditGroupDialog(
            existingGroup = editingGroup,
            allChannels = uiState.subscribedChannels,
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { name, channelIds ->
                val existing = editingGroup
                if (existing == null) {
                    viewModel.createGroup(name, channelIds)
                } else {
                    viewModel.updateGroup(existing.name, name, channelIds)
                }
                showCreateGroupDialog = false
            },
        )
    }

}

private suspend fun unsubscribeWithUndo(
    viewModel: SubscriptionsViewModel,
    channel: Channel,
    snackbarHostState: SnackbarHostState,
    unsubscribedMessage: String,
    undoLabel: String,
) {
    val subscription = viewModel.getSubscriptionOnce(channel.id)
    viewModel.unsubscribe(channel.id)
    val result =
        snackbarHostState.showSnackbar(
            message = unsubscribedMessage,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short,
        )
    if (result == SnackbarResult.ActionPerformed) {
        subscription?.let { viewModel.subscribeChannel(it) }
    }
}
