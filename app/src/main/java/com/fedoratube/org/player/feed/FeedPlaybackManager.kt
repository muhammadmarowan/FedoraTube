package com.fedoratube.org.player.feed

import android.content.Context
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.local.VideoQuality
import com.fedoratube.org.data.local.ViewHistory
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.player.MiniPlayerExpansionState
import com.fedoratube.org.player.cache.SharedPlayerCacheProvider
import com.fedoratube.org.player.datasource.YouTubeHttpDataSource
import com.fedoratube.org.player.resolver.VideoPlaybackResolver
import com.fedoratube.org.player.stream.InnerTubeStreamBridge
import com.fedoratube.org.player.stream.InnerTubeVideoStreamExtractor
import com.fedoratube.org.player.stream.VideoCodecUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages inline video playback for feed cards when scrolling stops (YouTube style).
 */
@OptIn(UnstableApi::class)
object FeedPlaybackManager {
    private var exoPlayer: ExoPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val prefetchScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var loadJob: Job? = null
    private var progressJob: Job? = null

    private data class CachedExtraction(
        val result: InnerTubeVideoStreamExtractor.VideoExtractionResult,
        val cachedAtMs: Long,
    )

    private const val EXTRACTION_CACHE_TTL_MS = 10L * 60L * 1000L
    private const val EXTRACTION_CACHE_SIZE = 16
    private val extractionCache = LruCache<String, CachedExtraction>(EXTRACTION_CACHE_SIZE)
    private val inFlightPrefetches = ConcurrentHashMap<String, Job>()

    private val _activeVideoId = MutableStateFlow<String?>(null)
    val activeVideoId: StateFlow<String?> = _activeVideoId.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isFirstFrameRendered = MutableStateFlow(false)
    val isFirstFrameRendered: StateFlow<Boolean> = _isFirstFrameRendered.asStateFlow()

    private val _isReadyToPlay = MutableStateFlow(false)
    val isReadyToPlay: StateFlow<Boolean> = _isReadyToPlay.asStateFlow()

    private val _isMuted = MutableStateFlow(true)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isLive = MutableStateFlow(false)
    val isLive: StateFlow<Boolean> = _isLive.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    fun getPlayer(context: Context): ExoPlayer {
        return exoPlayer ?: run {
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 6_000,
                    /* maxBufferMs = */ 30_000,
                    /* bufferForPlaybackMs = */ 250,
                    /* bufferForPlaybackAfterRebufferMs = */ 500,
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            ExoPlayer.Builder(context.applicationContext)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    /* handleAudioFocus = */ true,
                )
                .setLoadControl(loadControl)
                .build().apply {
                    volume = if (_isMuted.value) 0f else 1f
                    repeatMode = Player.REPEAT_MODE_ALL
                    playWhenReady = true
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            _isPlaying.value = playing
                        }
                        override fun onRenderedFirstFrame() {
                            _isFirstFrameRendered.value = true
                            if (exoPlayer?.playbackState == Player.STATE_READY) {
                                _isReadyToPlay.value = true
                            }
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) {
                                if (!_isLive.value) {
                                    _durationMs.value = duration.coerceAtLeast(0L)
                                }
                                if (_isFirstFrameRendered.value) {
                                    _isReadyToPlay.value = true
                                }
                            } else if (playbackState == Player.STATE_BUFFERING && _isLive.value) {
                                exoPlayer?.let { p ->
                                    if (!p.playWhenReady) p.playWhenReady = true
                                }
                            }
                        }
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            if (_isLive.value || error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                                exoPlayer?.seekToDefaultPosition()
                                exoPlayer?.prepare()
                                exoPlayer?.play()
                            }
                        }
                    })
                    exoPlayer = this
                }
        }
    }

    /**
     * Proactively extracts and caches stream URLs for upcoming visible feed cards so scrolling
     * into the next card starts inline playback almost instantaneously instead of waiting 2-3s.
     */
    fun prefetch(videos: List<Video>) {
        if (videos.isEmpty()) return
        val now = System.currentTimeMillis()
        videos.take(3).forEach { video ->
            val id = video.id
            if (id.isBlank() || video.isUpcoming || video.isShort) return@forEach
            val cached = synchronized(extractionCache) { extractionCache.get(id) }
            if (cached != null && now - cached.cachedAtMs < EXTRACTION_CACHE_TTL_MS) return@forEach
            if (inFlightPrefetches[id]?.isActive == true) return@forEach

            val job = prefetchScope.launch {
                try {
                    val extracted = InnerTubeVideoStreamExtractor.extract(id)
                    if (extracted != null) {
                        synchronized(extractionCache) {
                            extractionCache.put(id, CachedExtraction(extracted, System.currentTimeMillis()))
                        }
                    }
                } catch (_: Exception) {
                    // Best-effort prefetch
                } finally {
                    inFlightPrefetches.remove(id)
                }
            }
            inFlightPrefetches[id] = job
        }
    }

    private suspend fun extractOrCached(videoId: String): InnerTubeVideoStreamExtractor.VideoExtractionResult? {
        val now = System.currentTimeMillis()
        val cached = synchronized(extractionCache) { extractionCache.get(videoId) }
        if (cached != null && now - cached.cachedAtMs < EXTRACTION_CACHE_TTL_MS) {
            return cached.result
        }
        inFlightPrefetches[videoId]?.join()
        val afterJoin = synchronized(extractionCache) { extractionCache.get(videoId) }
        if (afterJoin != null && System.currentTimeMillis() - afterJoin.cachedAtMs < EXTRACTION_CACHE_TTL_MS) {
            return afterJoin.result
        }
        return withContext(Dispatchers.IO) {
            InnerTubeVideoStreamExtractor.extract(videoId)
        }?.also { result ->
            synchronized(extractionCache) {
                extractionCache.put(videoId, CachedExtraction(result, System.currentTimeMillis()))
            }
        }
    }

    fun play(video: Video, context: Context) {
        if (_activeVideoId.value == video.id) return
        if (GlobalPlayerState.currentVideo.value != null &&
            GlobalPlayerState.miniPlayerExpansionState.value == MiniPlayerExpansionState.EXPANDED) {
            return
        }

        stop()
        _activeVideoId.value = video.id
        _isLive.value = video.isLive
        _isReadyToPlay.value = false
        _isFirstFrameRendered.value = false
        _currentPositionMs.value = 0L
        _durationMs.value = if (video.isLive) 0L else (video.duration * 1000L).coerceAtLeast(0L)

        val player = getPlayer(context)
        player.volume = if (_isMuted.value) 0f else 1f

        loadJob = scope.launch {
            try {
                val savedProgress = withContext(Dispatchers.IO) {
                    try {
                        ViewHistory.getInstance(context.applicationContext).getWatchProgress(video.id)
                    } catch (_: Exception) {
                        null
                    }
                }
                val startPosMs = if (savedProgress != null && savedProgress.position > 1500L &&
                    (savedProgress.duration <= 0L || savedProgress.position < (savedProgress.duration * 0.95f))) {
                    savedProgress.position
                } else 0L

                val preferredQuality = try {
                    PlayerPreferences(context.applicationContext).feedPlaybackQuality.first()
                } catch (_: Exception) {
                    VideoQuality.Q_480P
                }

                val extraction = extractOrCached(video.id) ?: return@launch

                if (_activeVideoId.value != video.id) return@launch

                val upstream = DefaultDataSource.Factory(
                    context.applicationContext,
                    YouTubeHttpDataSource.Factory(),
                )
                val cache = SharedPlayerCacheProvider.existing() ?: SharedPlayerCacheProvider.getOrCreate(context.applicationContext)
                val dataSourceFactory = CacheDataSource.Factory()
                    .setCache(cache)
                    .setUpstreamDataSourceFactory(upstream)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

                val convertedVideos = InnerTubeStreamBridge.convertVideoFormats(extraction.videoFormats)
                val convertedAudios = InnerTubeStreamBridge.convertAudioFormats(extraction.audioFormats)

                val filteredVideos = if (preferredQuality != VideoQuality.AUTO && convertedVideos.isNotEmpty()) {
                    val candidate = convertedVideos.minByOrNull {
                        kotlin.math.abs(VideoCodecUtils.qualityHeightFromStream(it) - preferredQuality.height)
                    }
                    if (candidate != null) listOf(candidate) else convertedVideos
                } else {
                    convertedVideos
                }

                val resolver = VideoPlaybackResolver(
                    dashDataSourceFactory = dataSourceFactory,
                    progressiveDataSourceFactory = dataSourceFactory,
                    liveDashDataSourceFactory = upstream,
                    liveHlsDataSourceFactory = upstream,
                    mediaId = video.id,
                )

                val isLiveStream = extraction.isLive || video.isLive
                _isLive.value = isLiveStream
                player.repeatMode = if (isLiveStream) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL

                val mediaSource = resolver.resolve(
                    videoStreams = filteredVideos,
                    audioStream = convertedAudios.firstOrNull(),
                    dashManifestUrl = extraction.playerResponse.streamingData?.dashManifestUrl,
                    hlsUrl = extraction.liveHlsUrl,
                    durationSeconds = if (isLiveStream) 0L else video.duration.toLong(),
                    isLiveStream = isLiveStream,
                    asAdaptiveLadder = filteredVideos.size > 1,
                ) ?: run {
                    val muxedUrl = extraction.playerResponse.streamingData?.formats?.firstOrNull { !it.url.isNullOrEmpty() }?.url
                    if (muxedUrl != null) {
                        ProgressiveMediaSource.Factory(dataSourceFactory)
                            .createMediaSource(MediaItem.fromUri(muxedUrl))
                    } else null
                } ?: return@launch

                player.setMediaSource(mediaSource)
                player.prepare()
                if (!isLiveStream && startPosMs > 0L) {
                    player.seekTo(startPosMs)
                    _currentPositionMs.value = startPosMs
                } else if (isLiveStream) {
                    player.seekToDefaultPosition()
                }
                player.play()

                withContext(Dispatchers.IO) {
                    try {
                        ViewHistory.getInstance(context.applicationContext).touchHistoryEntry(
                            videoId = video.id,
                            title = video.title,
                            thumbnailUrl = video.thumbnailUrl,
                            channelName = video.channelName,
                            channelId = video.channelId,
                            duration = if (isLiveStream) 0L else (video.duration * 1000L).coerceAtLeast(0L),
                            isShort = video.isShort,
                        )
                    } catch (_: Exception) {
                        // Ignore history write failure
                    }
                }

                startProgressTracking()
            } catch (_: Exception) {
                // Fail gracefully, keep image thumbnail
            }
        }
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                exoPlayer?.let { p ->
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    if (pos != _currentPositionMs.value) {
                        _currentPositionMs.value = pos
                    }
                    if (p.duration > 0 && p.duration != _durationMs.value) {
                        _durationMs.value = p.duration
                    }
                }
                delay(100)
            }
        }
    }

    fun toggleMute() {
        val newMuted = !_isMuted.value
        _isMuted.value = newMuted
        exoPlayer?.volume = if (newMuted) 0f else 1f
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.let { p ->
            val maxDur = if (p.duration > 0) p.duration else _durationMs.value
            val target = positionMs.coerceIn(0L, maxDur.coerceAtLeast(0L))
            p.seekTo(target)
            _currentPositionMs.value = target
        }
    }

    fun stopAndGetPosition(videoId: String): Long? {
        val pos = if (_activeVideoId.value == videoId && !_isLive.value) {
            val livePos = exoPlayer?.currentPosition?.takeIf { it > 0L } ?: _currentPositionMs.value
            livePos.takeIf { it > 0L }
        } else null
        stop()
        return pos
    }

    fun stop() {
        loadJob?.cancel()
        progressJob?.cancel()
        _activeVideoId.value = null
        _isLive.value = false
        _isReadyToPlay.value = false
        _isFirstFrameRendered.value = false
        _isPlaying.value = false
        _currentPositionMs.value = 0L
        exoPlayer?.let { p ->
            p.clearVideoSurface()
            p.stop()
            p.clearMediaItems()
        }
    }

    fun release() {
        stop()
        exoPlayer?.release()
        exoPlayer = null
    }
}
