package com.fedoratube.org.ui.screens.player

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.SupportingPaneScaffold
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberSupportingPaneScaffoldNavigator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.fedoratube.org.data.localmedia.LocalMediaIds
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.player.EnhancedPlayerManager
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.ui.components.rememberFeedGridLayout
import com.fedoratube.org.ui.components.shared.rememberMediaPalette
import com.fedoratube.org.ui.components.videoplayer.sheet.PlaylistQueueDock
import com.fedoratube.org.ui.components.videoplayer.sheet.PlaylistQueueDockDefaults
import com.fedoratube.org.ui.components.videoplayer.sheet.PlaylistQueuePaneCard
import com.fedoratube.org.ui.screens.player.content.PlayerDetailSideColumn
import com.fedoratube.org.ui.screens.player.content.VideoInfoContent
import com.fedoratube.org.ui.screens.player.content.relatedListUsesGrid
import com.fedoratube.org.ui.screens.player.content.relatedVideosContent
import com.fedoratube.org.ui.screens.player.content.relatedVideosGridContent
import com.fedoratube.org.ui.screens.player.dialogs.PlayerCommentsPanelHost
import com.fedoratube.org.ui.screens.player.state.PlayerLayoutMode
import com.fedoratube.org.ui.screens.player.state.PlayerScreenState
import com.fedoratube.org.ui.screens.player.state.PlayerSheet
import com.fedoratube.org.ui.screens.player.state.QueueDockPlacement
import com.fedoratube.org.ui.screens.player.state.VideoPlayerPreferencesState
import com.fedoratube.org.ui.screens.player.state.hasVisibleQueue
import com.fedoratube.org.ui.screens.player.state.nextQueueVideo
import com.fedoratube.org.ui.screens.player.state.playerLayoutModeFor
import com.fedoratube.org.ui.screens.player.state.queueDockPlacement
import com.fedoratube.org.ui.screens.player.state.rememberPlayerCommentsUiState
import com.fedoratube.org.ui.utils.LocalWindowIsLandscape
import com.fedoratube.org.ui.utils.LocalWindowSizeClass
import kotlin.math.roundToInt

/** A readable cap for the dock, which would otherwise stretch across a tablet's whole width. */
private val QueueDockMaxWidth = 600.dp
private val QueueDockMargin = 16.dp
private val QueueDockGap = 8.dp
private val ListEndPadding = 80.dp

/**
 * EnhancedVideoPlayerScreen - Simplified version for DraggablePlayerLayout
 *
 * This composable only renders the VIDEO DETAILS (description, comments, related videos).
 * The video player surface and all effects are handled by FlowApp.kt
 */
@UnstableApi
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun EnhancedVideoPlayerScreen(
    viewModel: VideoPlayerViewModel,
    video: Video,
    alpha: () -> Float,
    videoPlayerHeightPx: () -> Float = { 0f },
    screenState: PlayerScreenState, // Shared screenState from FlowApp
    isFullscreenShown: Boolean,
    prefs: VideoPlayerPreferencesState,
    onVideoClick: (Video) -> Unit,
    onChannelClick: (String) -> Unit,
) {
    val context = LocalContext.current
    val windowSizeClass = LocalWindowSizeClass.current
    val isLandscapeWindow = LocalWindowIsLandscape.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val commentsUiState = rememberPlayerCommentsUiState(viewModel)
    val isFocusModeEnabled by prefs.preferences.focusModeEnabled.collectAsStateWithLifecycle(initialValue = false)

    val isLocalMedia = LocalMediaIds.isLocal(video.id)
    val showRelatedVideos = prefs.showRelatedVideos && !isLocalMedia
    val commentsEnabled = prefs.commentsEnabled && !isLocalMedia
    val showCommentsPreview = prefs.commentsPreviewEnabled
    val relatedCardStyle = prefs.relatedCardStyle
    val isInPipMode by GlobalPlayerState.isInPipMode.collectAsStateWithLifecycle()
    val playerState by EnhancedPlayerManager.getInstance().playerState.collectAsStateWithLifecycle()
    val ambientActive = prefs.ambientModeEnabled && !isFullscreenShown && !isInPipMode
    val liveAmbientFrame by GlobalPlayerState.ambientFrame.collectAsStateWithLifecycle()

    val ambientAlpha by animateFloatAsState(
        targetValue = if (ambientActive && liveAmbientFrame != null) 0.65f else 0.0f,
        animationSpec = tween(durationMillis = 650, easing = EaseInOutCubic),
        label = "ambientAlpha",
    )

    val ambientGlowTransition = rememberInfiniteTransition(label = "ambientGlowPulse")
    val pulseFactor by ambientGlowTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseFactor",
    )

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha() }
                .background(MaterialTheme.colorScheme.background),
    ) {
        if (ambientAlpha > 0f) {
            val liveFrame = liveAmbientFrame
            if (liveFrame != null) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.75f),
                ) {
                    Image(
                        bitmap = liveFrame,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.matchParentSize().graphicsLayer {
                            this.alpha = (ambientAlpha * pulseFactor).coerceIn(0f, 0.85f)
                        },
                    )
                    Box(
                        modifier =
                            Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.20f to MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                                        0.50f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                        0.80f to MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
                                        1.0f to MaterialTheme.colorScheme.background,
                                    ),
                                ),
                    )
                }
            }
        }
        val layoutMode =
            playerLayoutModeFor(
                windowSizeClass = windowSizeClass,
                isLandscapeWindow = isLandscapeWindow,
                isFullscreen = isFullscreenShown,
                isInPipMode = isInPipMode,
            )
        // Focus mode hides the supporting pane, so a wide window falls back to the single-column
        // layout instead of leaving an empty reserved column beside the video.
        val isWideLayout = layoutMode == PlayerLayoutMode.WIDE && !isFocusModeEnabled
        val isMediumLayout = layoutMode == PlayerLayoutMode.MEDIUM

        val queueVideos by EnhancedPlayerManager.getInstance().queueVideos.collectAsStateWithLifecycle(initialValue = emptyList())
        val currentQueueIndex by EnhancedPlayerManager.getInstance().currentQueueIndexState.collectAsStateWithLifecycle(
            initialValue = -1,
        )
        val dockPlacement = queueDockPlacement(hasVisibleQueue(playerState.queueTitle, queueVideos.size), layoutMode)
        val showsQueueDock = dockPlacement == QueueDockPlacement.FLOATING
        val nextVideo = nextQueueVideo(queueVideos, currentQueueIndex, playerState.isQueueLooping)
        val dockReserve =
            if (showsQueueDock) {
                PlaylistQueueDockDefaults.Height + QueueDockMargin +
                    WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
            } else {
                0.dp
            }

        if (isWideLayout) {
            // The host sizes the video from the same directive (PlayerDetailPanes.supportingPaneReserve),
            // so the video row above the main pane and the scaffold's main pane keep one width.
            val navigator =
                rememberSupportingPaneScaffoldNavigator(
                    scaffoldDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo()),
                )
            SupportingPaneScaffold(
                directive = navigator.scaffoldDirective,
                scaffoldState = navigator.scaffoldState,
                mainPane = {
                    AnimatedPane {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Spacer(
                                Modifier
                                    .fillMaxWidth()
                                    .layout { measurable, constraints ->
                                        val height = videoPlayerHeightPx().roundToInt().coerceAtLeast(0)
                                        val placeable =
                                            measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                                        layout(placeable.width, height) { placeable.place(0, 0) }
                                    },
                            )

                            VideoInfoContent(
                                video = video,
                                uiState = uiState,
                                viewModel = viewModel,
                                screenState = screenState,
                                commentsUiState = commentsUiState,
                                commentsEnabled = commentsEnabled,
                                showCommentsPreview = showCommentsPreview,
                                deArrowEnabled = prefs.deArrowEnabled,
                                context = context,
                                scope = scope,
                                snackbarHostState = snackbarHostState,
                                onChannelClick = onChannelClick,
                                isFocusMode = isFocusModeEnabled,
                            )
                        }
                    }
                },
                supportingPane = {
                    AnimatedPane {
                        PlayerDetailSideColumn(
                            video = video,
                            uiState = uiState,
                            playerState = playerState,
                            viewModel = viewModel,
                            screenState = screenState,
                            prefs = prefs,
                            commentsEnabled = commentsEnabled,
                            showRelatedVideos = if (isFocusModeEnabled) false else showRelatedVideos,
                            relatedCardStyle = relatedCardStyle,
                            onVideoClick = onVideoClick,
                            onChannelClick = onChannelClick,
                            modifier = Modifier.fillMaxSize(),
                            queueCard =
                                if (dockPlacement == QueueDockPlacement.IN_PANE) {
                                    {
                                        PlaylistQueuePaneCard(
                                            nextVideo = nextVideo?.value,
                                            nextPosition = (nextVideo?.index ?: 0) + 1,
                                            playlistName = playerState.queueTitle.orEmpty(),
                                            queueSize = queueVideos.size,
                                            onClick = { screenState.open(PlayerSheet.Queue) },
                                        )
                                    }
                                } else {
                                    null
                                },
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val relatedLayout = rememberFeedGridLayout(maxWidth, prefs.feedColumns)
                // Kept through fullscreen: the layout hides the page there, and keeping the list
                // means leaving fullscreen, or waiting for the turn into it, never shows it empty.
                if (!isInPipMode) {
                    if (isFocusModeEnabled) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            VideoInfoContent(
                                video = video,
                                uiState = uiState,
                                viewModel = viewModel,
                                screenState = screenState,
                                commentsUiState = commentsUiState,
                                commentsEnabled = commentsEnabled,
                                showCommentsPreview = showCommentsPreview,
                                deArrowEnabled = prefs.deArrowEnabled,
                                context = context,
                                scope = scope,
                                snackbarHostState = snackbarHostState,
                                onChannelClick = onChannelClick,
                                isFocusMode = true,
                            )
                            var isFocusCommentsDismissed by remember(video.id) { mutableStateOf(false) }
                            if (commentsEnabled && !isFocusCommentsDismissed) {
                                PlayerCommentsPanelHost(
                                    videoId = video.id,
                                    screenState = screenState,
                                    viewModel = viewModel,
                                    commentsUiState = commentsUiState,
                                    artworkUrl = video.thumbnailUrl,
                                    onNavigateToChannel = onChannelClick,
                                    onClose = {
                                        isFocusCommentsDismissed = true
                                        screenState.closeSheet()
                                    },
                                    showCloseButton = true,
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                )
                            }
                        }
                    } else {
                        val relatedListState = rememberLazyListState()
                        LaunchedEffect(relatedListState, uiState.relatedVideos.size) {
                            snapshotFlow {
                                val lastVisible = relatedListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                val total = relatedListState.layoutInfo.totalItemsCount
                                total > 0 && lastVisible >= total - 3
                            }.collect { nearEnd ->
                                if (nearEnd) {
                                    viewModel.loadMoreRelatedVideos()
                                }
                            }
                        }
                        LazyColumn(
                            state = relatedListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = maxOf(ListEndPadding, dockReserve + QueueDockGap)),
                        ) {
                            item {
                                VideoInfoContent(
                                    video = video,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    screenState = screenState,
                                    commentsUiState = commentsUiState,
                                    commentsEnabled = commentsEnabled,
                                    showCommentsPreview = showCommentsPreview,
                                    deArrowEnabled = prefs.deArrowEnabled,
                                    context = context,
                                    scope = scope,
                                    snackbarHostState = snackbarHostState,
                                    onChannelClick = onChannelClick,
                                    isFocusMode = false,
                                )
                            }
                            if (showRelatedVideos) {
                                if (relatedListUsesGrid(isMediumLayout, relatedCardStyle, relatedLayout)) {
                                    relatedVideosGridContent(
                                        relatedVideos = uiState.relatedVideos,
                                        layout = relatedLayout,
                                        onVideoClick = onVideoClick,
                                        cardStyle = relatedCardStyle,
                                    )
                                } else {
                                    relatedVideosContent(
                                        relatedVideos = uiState.relatedVideos,
                                        onVideoClick = onVideoClick,
                                        cardStyle = relatedCardStyle,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showsQueueDock) {
            PlaylistQueueDock(
                nextVideo = nextVideo?.value,
                nextPosition = (nextVideo?.index ?: 0) + 1,
                playlistName = playerState.queueTitle.orEmpty(),
                queueSize = queueVideos.size,
                onClick = { screenState.open(PlayerSheet.Queue) },
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = QueueDockMargin)
                        .widthIn(max = QueueDockMaxWidth),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dockReserve),
        )
    }
}
