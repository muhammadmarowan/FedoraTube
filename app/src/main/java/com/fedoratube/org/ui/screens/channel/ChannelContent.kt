package com.fedoratube.org.ui.screens.channel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import com.fedoratube.org.R
import com.fedoratube.org.data.local.HomeFeedColumns
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.innertube.pages.channel.ChannelTabKind
import com.fedoratube.org.innertube.pages.renderer.FeedShelf
import com.fedoratube.org.ui.components.channel.ChannelAboutSection
import com.fedoratube.org.ui.components.channel.ChannelFilterChipBar
import com.fedoratube.org.ui.components.channel.ChannelHeaderSection
import com.fedoratube.org.ui.components.channel.ChannelReadingPane
import com.fedoratube.org.ui.components.channel.ChannelRow
import com.fedoratube.org.ui.components.channel.ChannelSortBottomSheet
import com.fedoratube.org.ui.components.channel.ChannelTabItems
import com.fedoratube.org.ui.components.channel.ChannelTabRow
import com.fedoratube.org.ui.components.layout.flowBottomContentPadding
import com.fedoratube.org.ui.components.shared.FeedShelfActions
import com.fedoratube.org.ui.components.shared.FeedShelfSections
import com.fedoratube.org.ui.components.shared.FeedShelfSlots
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelContent(
    uiState: ChannelUiState,
    onManageGroups: (() -> Unit)?,
    tabStates: Map<ChannelTabKind, ChannelTabState>,
    onFilterSelected: (ChannelTabKind, Int, Int) -> Unit,
    subscribedChannelIds: Set<String>,
    channelNote: String?,
    onEditNote: (() -> Unit)?,
    onSubscribeChannel: (com.fedoratube.org.data.model.Channel, Boolean) -> Unit,
    onVideoClick: (Video) -> Unit,
    onChannelClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onSubscribeClick: () -> Unit,
    onUnsubscribeClick: () -> Unit,
    onNotificationChange: (Boolean) -> Unit,
    onTabSelected: (ChannelTabKind) -> Unit,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    onScrollChanged: (index: Int, offset: Int) -> Unit = { _, _ -> },
    onCollapsedTitleVisibilityChange: (Boolean) -> Unit = {},
) {
    val header = uiState.header ?: return

    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences =
        remember {
            com.fedoratube.org.data.local
                .PlayerPreferences(context)
        }
    val isGridView by preferences.channelIsGridView.collectAsState(initial = false)
    val columnPreference by preferences.homeFeedColumns.collectAsState(initial = HomeFeedColumns.AUTO)
    val coroutineScope = rememberCoroutineScope()

    val aboutTitle = stringResource(R.string.tab_about)
    val visibleTabs =
        remember(uiState.tabs, uiState.header, aboutTitle) {
            channelScreenTabs(uiState.tabs, uiState.header, aboutTitle)
        }
    if (visibleTabs.isEmpty()) return

    // Keyed on the resolved list: the tab count changes once, when the header lands, and a pager
    // holding a stale count indexes out of bounds on the first swipe.
    val pagerState =
        key(visibleTabs) {
            rememberPagerState(
                initialPage = visibleTabs.indexOfFirst { it.kind == uiState.selectedTab }.coerceAtLeast(0),
                pageCount = { visibleTabs.size },
            )
        }

    val settledTab = visibleTabs.getOrElse(pagerState.settledPage) { visibleTabs.first() }

    // Persist only fully settled pages so an in-progress swipe cannot trigger a competing animation.
    LaunchedEffect(header.id, settledTab) {
        onTabSelected(settledTab.kind)
    }

    val activeState = tabStates[settledTab.kind]
    val activeFilters = activeState?.filters.orEmpty()
    val activeSelection = activeState?.selected.orEmpty()
    var showSortBottomSheet by remember { mutableStateOf(false) }

    var collapsingHeaderHeightPx by remember { mutableFloatStateOf(0f) }
    var stickySectionHeightPx by remember { mutableFloatStateOf(0f) }
    var headerOffsetPx by rememberSaveable { mutableFloatStateOf(0f) }

    val density = LocalDensity.current
    val topBarHeightDp = 48.dp
    val topBarHeightPx = with(density) { topBarHeightDp.toPx() }
    val collapseTitleThresholdPx = with(density) { 6.dp.toPx() }
    val visibleHeaderHeightDp =
        with(density) {
            (collapsingHeaderHeightPx + stickySectionHeightPx + headerOffsetPx)
                .coerceAtLeast(topBarHeightPx + stickySectionHeightPx)
                .toDp()
        }
    val headerMeasured by remember { derivedStateOf { collapsingHeaderHeightPx > 0f } }
    val showCollapsedTopBarTitle by remember(collapseTitleThresholdPx, topBarHeightPx) {
        derivedStateOf {
            val maxOffset = -(collapsingHeaderHeightPx - topBarHeightPx).coerceAtLeast(0f)
            headerMeasured &&
                headerOffsetPx <= maxOffset + collapseTitleThresholdPx
        }
    }

    LaunchedEffect(showCollapsedTopBarTitle) {
        onCollapsedTitleVisibilityChange(showCollapsedTopBarTitle)
    }

    DisposableEffect(Unit) {
        onDispose { onCollapsedTitleVisibilityChange(false) }
    }

    LaunchedEffect(collapsingHeaderHeightPx, topBarHeightPx) {
        val maxOffset = -(collapsingHeaderHeightPx - topBarHeightPx).coerceAtLeast(0f)
        headerOffsetPx = headerOffsetPx.coerceIn(maxOffset, 0f)
    }

    val nestedScrollConnection =
        remember(collapsingHeaderHeightPx, topBarHeightPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (available.y >= 0f) return Offset.Zero
                    val maxOffset = -(collapsingHeaderHeightPx - topBarHeightPx).coerceAtLeast(0f)
                    val previous = headerOffsetPx
                    val next = (previous + available.y).coerceIn(maxOffset, 0f)
                    headerOffsetPx = next
                    return Offset(x = 0f, y = next - previous)
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (available.y <= 0f) return Offset.Zero
                    val maxOffset = -(collapsingHeaderHeightPx - topBarHeightPx).coerceAtLeast(0f)
                    val previous = headerOffsetPx
                    val next = (previous + available.y).coerceIn(maxOffset, 0f)
                    headerOffsetPx = next
                    return Offset(x = 0f, y = next - previous)
                }
            }
        }

    // Persist Videos-tab scroll position across navigation
    val videosListState =
        rememberLazyGridState(
            initialFirstVisibleItemIndex = initialScrollIndex,
            initialFirstVisibleItemScrollOffset = initialScrollOffset,
        )
    val liveListState = rememberLazyGridState()
    val playlistsListState = rememberLazyGridState()
    val homeListState = rememberLazyGridState()
    val aboutListState = rememberLazyListState()
    val genericListState = rememberLazyGridState()

    fun listStateFor(kind: ChannelTabKind) =
        when (kind) {
            ChannelTabKind.Videos -> videosListState
            ChannelTabKind.Live -> liveListState
            ChannelTabKind.Playlists -> playlistsListState
            else -> genericListState
        }

    LaunchedEffect(videosListState) {
        snapshotFlow { videosListState.firstVisibleItemIndex to videosListState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> onScrollChanged(index, offset) }
    }

    // A new tab or filter starts at the top; coming back to the page keeps the list where it was.
    var scrolledFor by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(activeSelection, settledTab.kind) {
        val target = "${settledTab.kind}:$activeSelection"
        if (scrolledFor != null && scrolledFor != target) listStateFor(settledTab.kind).scrollToItem(0)
        scrolledFor = target
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .nestedScroll(nestedScrollConnection),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (headerMeasured) 1f else 0f },
            verticalAlignment = Alignment.Top,
            userScrollEnabled = true,
        ) { page ->
            val listPadding = PaddingValues(top = visibleHeaderHeightDp, bottom = flowBottomContentPadding())
            val tab = visibleTabs.getOrElse(page) { visibleTabs.first() }

            when {
                tab.isAbout -> {
                    ChannelReadingPane {
                        LazyColumn(
                            state = aboutListState,
                            userScrollEnabled = true,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = listPadding,
                        ) {
                            item { ChannelAboutSection(header = header) }
                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }

        tab.kind == ChannelTabKind.Home -> {
                    FeedShelfSections(
                        sections = tabStates[tab.kind]?.sections.orEmpty(),
                        isLoading = tabStates[tab.kind]?.sections.isNullOrEmpty(),
                        listState = homeListState,
                        columnPreference = columnPreference,
                        contentPadding = listPadding,
                        topInset = visibleHeaderHeightDp,
                        userScrollEnabled = true,
                        actions =
                            FeedShelfActions(
                                onVideoClick = onVideoClick,
                                onPlaylistClick = onPlaylistClick,
                                canOpenSection = { section -> sectionTarget(section, visibleTabs) != null },
                                subscribedChannelIds = subscribedChannelIds,
                                onSubscribeChannel = onSubscribeChannel,
                                onSectionMore = { section ->
                                    when (val target = sectionTarget(section, visibleTabs)) {
                                        is SectionTarget.Playlist -> {
                                            onPlaylistClick(target.playlistId)
                                        }

                                        is SectionTarget.Tab -> {
                                            coroutineScope.launch { pagerState.animateScrollToPage(target.index) }
                                        }

                                        null -> {
                                            Unit
                                        }
                                    }
                                },
                            ),
                        slots =
                            FeedShelfSlots(
                                channelRow = { channel, isSubscribed ->
                                    ChannelRow(
                                        channel = channel,
                                        onClick = { onChannelClick(channel.id) },
                                        isSubscribed = isSubscribed,
                                        onSubscribeClick = { onSubscribeChannel(channel, true) },
                                        onUnsubscribeClick = { onSubscribeChannel(channel, false) },
                                        showSubscribe = true,
                                    )
                                },
                            ),
                    )
                }

                else -> {
                    val items = tabStates[tab.kind]?.items?.collectAsLazyPagingItems()
                    ChannelTabItems(
                        pagingItems = items,
                        kind = tab.kind,
                        isGridView = isGridView,
                        columnPreference = columnPreference,
                        hasFilterBar = tabStates[tab.kind]?.filters.orEmpty().isNotEmpty(),
                        listState = listStateFor(tab.kind),
                        contentPadding = listPadding,
                        topInset = visibleHeaderHeightDp,
                        onVideoClick = onVideoClick,
                        onPlaylistClick = onPlaylistClick,
                        onChannelClick = onChannelClick,
                        userScrollEnabled = true,
                    )
                }
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(x = 0, y = headerOffsetPx.roundToInt()) },
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged { collapsingHeaderHeightPx = it.height.toFloat() },
            ) {
                // Reserve the pinned top-bar row. The back/search buttons are drawn above this
                // spacer in ChannelScreen, so the banner and everything below it start lower while
                // the buttons stay where they were.
                Spacer(modifier = Modifier.height(topBarHeightDp))

                ChannelHeaderSection(
                    header = header,
                    isSubscribed = uiState.isSubscribed,
                    isNotificationsEnabled = uiState.isNotificationsEnabled,
                    onSubscribeClick = onSubscribeClick,
                    onUnsubscribeClick = onUnsubscribeClick,
                    onNotificationChange = onNotificationChange,
                    onManageGroups = onManageGroups.takeIf { uiState.isSubscribed },
                    note = channelNote,
                    onEditNote = onEditNote,
                    showSubscribe = true,
                )
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .onSizeChanged { stickySectionHeightPx = it.height.toFloat() },
            ) {
                // The tab row stays pinned (sticky) even when the header collapses;
                // the filter chips scroll away once the header has collapsed.
                ChannelTabRow(
                    selectedIndex = pagerState.currentPage,
                    tabs = visibleTabs.map { it.title },
                    onTabSelected = { idx ->
                        coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                    },
                )
                if (!showCollapsedTopBarTitle) {
                    // YouTube-style inline filters (Latest / Popular / Oldest) under the tabs.
                    // The old banner dropdown and its bottom sheet are gone for these short
                    // lists; the sheet only survives for longer filter groups.
                    ChannelFilterChipBar(
                        groups = activeFilters,
                        selection = activeSelection,
                        onFilterSelected = { groupIndex, optionIndex ->
                            onFilterSelected(settledTab.kind, groupIndex, optionIndex)
                        },
                        onOpenSortSheet = { showSortBottomSheet = true },
                    )
                }
            }
        }

        if (showSortBottomSheet && activeFilters.isNotEmpty()) {
            ChannelSortBottomSheet(
                groups = activeFilters,
                selection = activeSelection,
                onFilterSelected = { groupIndex, optionIndex ->
                    onFilterSelected(settledTab.kind, groupIndex, optionIndex)
                },
                onDismissRequest = { showSortBottomSheet = false },
            )
        }
    }
}

// Filter + grid toggle bar

/**
 * Where a Home shelf's chevron leads. Most shelves carry a `moreParams` that maps to no tab the app
 * shows, so the chevron is drawn only when this resolves — a chevron that does nothing reads as broken.
 */
private sealed interface SectionTarget {
    data class Playlist(
        val playlistId: String,
    ) : SectionTarget

    data class Tab(
        val index: Int,
    ) : SectionTarget
}

private fun sectionTarget(
    section: FeedShelf,
    tabs: List<ChannelScreenTab>,
): SectionTarget? {
    section.morePlaylistId?.let { return SectionTarget.Playlist(it) }
    val params = section.moreParams ?: return null
    val index = tabs.indexOfFirst { it.params == params }
    return if (index >= 0) SectionTarget.Tab(index) else null
}
