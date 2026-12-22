package com.fedoratube.org.ui.screens.channel

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.fedoratube.org.R
import com.fedoratube.org.data.model.SubscriptionGroup
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.innertube.pages.channel.ChannelHeader
import com.fedoratube.org.innertube.pages.channel.ChannelTabKind
import com.fedoratube.org.ui.components.channel.ChannelBanner
import com.fedoratube.org.ui.components.icons.IosIcons
import com.fedoratube.org.ui.components.layout.topbar.FlowTopBar
import com.fedoratube.org.ui.components.shared.ChannelAvatarImage
import com.fedoratube.org.ui.components.shared.CollectionEditDialog
import com.fedoratube.org.ui.components.shared.CollectionSheetEntry
import com.fedoratube.org.ui.components.shared.FlowEmptyState
import com.fedoratube.org.ui.components.shared.FlowErrorState
import com.fedoratube.org.ui.components.shared.FlowLoadingIndicator
import com.fedoratube.org.ui.components.shared.FlowNoteEditorDialog
import com.fedoratube.org.ui.components.shared.FlowSubscribeButton
import com.fedoratube.org.ui.components.shared.FullSizeImageDialog
import com.fedoratube.org.ui.components.shared.SaveToCollectionSheet
import com.fedoratube.org.ui.theme.extendedColors
import com.fedoratube.org.ui.youtubeChannelUrl
import com.fedoratube.org.utils.ThumbnailUrlResolver
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelScreen(
    channelUrl: String,
    onVideoClick: (Video) -> Unit,
    onChannelClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChannelViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val preferences =
        remember(context) {
            com.fedoratube.org.data.local
                .PlayerPreferences(context)
        }
    val isGridView by preferences.channelIsGridView.collectAsState(initial = false)
    val uiState by viewModel.uiState.collectAsState()
    val tabStates by viewModel.tabStates.collectAsStateWithLifecycle()
    val subscribedChannelIds by viewModel.subscribedChannelIds.collectAsStateWithLifecycle()
    val channelNote by viewModel.channelNote.collectAsStateWithLifecycle()
    val notesEnabled by viewModel.notesEnabled.collectAsStateWithLifecycle()
    var showNoteEditor by rememberSaveable { mutableStateOf(false) }
    val subscriptionGroups by viewModel.subscriptionGroups.collectAsStateWithLifecycle()
    var showGroupSheet by rememberSaveable { mutableStateOf(false) }
    var showCreateGroupDialog by rememberSaveable { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    val hasSortFilters = tabStates[uiState.selectedTab]?.filters.orEmpty().isNotEmpty()

    val showLayoutToggle =
        uiState.selectedTab != null && uiState.selectedTab != ChannelTabKind.Home

    LaunchedEffect(channelUrl) { viewModel.loadChannel(channelUrl) }

    var showCollapsedChannelTitle by remember(channelUrl) { mutableStateOf(false) }
    val collapsedChannelTitle = uiState.header?.title.orEmpty()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color.Black),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                uiState.isLoading -> {
                    FlowLoadingIndicator()
                }

                uiState.error != null -> {
                    FlowErrorState(
                        error = uiState.error ?: stringResource(R.string.failed_to_load_channel),
                        onRetry = { viewModel.loadChannel(channelUrl) },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                uiState.header != null -> {
                    ChannelContent(
                        uiState = uiState,
                        tabStates = tabStates,
                        onFilterSelected = viewModel::selectTabFilter,
                        subscribedChannelIds = subscribedChannelIds,
                        channelNote = null,
                        onEditNote = null,
                        onSubscribeChannel = viewModel::setChannelSubscription,
                        onVideoClick = onVideoClick,
                        onChannelClick = onChannelClick,
                        onPlaylistClick = onPlaylistClick,
                        onSubscribeClick = { viewModel.toggleSubscription() },
                        onUnsubscribeClick = { viewModel.unsubscribe() },
                        onNotificationChange = { viewModel.setNotificationState(it) },
                        onManageGroups = { showGroupSheet = true },
                        onTabSelected = { viewModel.selectTab(it) },
                        initialScrollIndex = viewModel.listScrollIndex,
                        initialScrollOffset = viewModel.listScrollOffset,
                        onScrollChanged = { idx, off -> viewModel.saveScrollPosition(idx, off) },
                        onCollapsedTitleVisibilityChange = { showCollapsedChannelTitle = it },
                        showSortSheet = showSortSheet,
                        onDismissSortSheet = { showSortSheet = false },
                    )
                }
            }

            // When collapsed (scrolled past header) or in loading/error states, show the standard top bar
            androidx.compose.animation.AnimatedVisibility(
                visible = (showCollapsedChannelTitle && collapsedChannelTitle.isNotBlank()) || uiState.isLoading || uiState.error != null,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                FlowTopBar(
                    title = {
                        Text(
                            text = collapsedChannelTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onBack = onBackClick,
                    actions = {
                        if (hasSortFilters) {
                            IconButton(onClick = { showSortSheet = true }) {
                                Icon(
                                    imageVector = IosIcons.SortLines,
                                    contentDescription = stringResource(R.string.filter_sort_by),
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                        IconButton(onClick = onSearchClick) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.search),
                            )
                        }
                    },
                    windowInsets = WindowInsets(0.dp),
                )
            }

            // When at top viewing banner, overlay modern translucent back button
            androidx.compose.animation.AnimatedVisibility(
                visible = (!showCollapsedChannelTitle || collapsedChannelTitle.isBlank()) && uiState.header != null && !uiState.isLoading && uiState.error == null,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.TopStart),
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 2.dp,
                    modifier =
                        Modifier
                            .padding(start = 12.dp, top = 8.dp)
                            .size(36.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Same row as the back button, pinned at the far right: filter (left of search) + search.
            androidx.compose.animation.AnimatedVisibility(
                visible = (!showCollapsedChannelTitle || collapsedChannelTitle.isBlank()) && uiState.header != null && !uiState.isLoading && uiState.error == null,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp, top = 8.dp),
                ) {
                    if (hasSortFilters) {
                        Surface(
                            onClick = { showSortSheet = true },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            contentColor = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Icon(
                                    imageVector = IosIcons.SortLines,
                                    contentDescription = stringResource(R.string.filter_sort_by),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onSearchClick,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.search),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    val channelId = uiState.header?.id.orEmpty()
    if (showGroupSheet && channelId.isNotBlank()) {
        ChannelGroupSheet(
            groups = subscriptionGroups,
            channelId = channelId,
            onToggle = { groupName, inGroup -> viewModel.setChannelInGroup(groupName, channelId, inGroup) },
            onCreateNew = {
                showGroupSheet = false
                showCreateGroupDialog = true
            },
            onDismiss = { showGroupSheet = false },
        )
    }

    if (showCreateGroupDialog && channelId.isNotBlank()) {
        CollectionEditDialog(
            title = stringResource(R.string.new_group),
            confirmLabel = stringResource(R.string.save),
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { name, _ ->
                viewModel.createGroupWithChannel(name, channelId)
                showCreateGroupDialog = false
            },
            icon = Icons.Rounded.Folder,
            showDescription = false,
        )
    }
}
