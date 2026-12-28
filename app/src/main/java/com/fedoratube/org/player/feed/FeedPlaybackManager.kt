package com.fedoratube.org.player.feed

import android.content.Context
import android.util.Log
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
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
import com.fedoratube.org.player.error.StreamDenialClassifier
import com.fedoratube.org.player.error.StreamDenialKind
import com.fedoratube.org.player.resolver.VideoPlaybackResolver
import com.fedoratube.org.player.stream.ClientGateTracker
import com.fedoratube.org.player.stream.InnerTubeStreamBridge
import com.fedoratube.org.player.stream.InnerTubeVideoStreamExtractor
import com.fedoratube.org.player.stream.VideoCodecUtils
import com.fedoratube.org.utils.potoken.WebPoTokenSession
import kotlinx.coroutines.CancellationException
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
    private const val TAG = "FeedPlaybackManager"
    // Three fresh loads cover: a token refusal's first strike, the demotion on its second, and one
    // last attempt on the surviving client before the card is abandoned cleanly.
    private const val MAX_RECOVERY_ATTEMPTS = 3
    private const val EXTRACTION_CACHE_TTL_MS = 10L * 60L * 1000L
    private const val EXTRACTION_CACHE_SIZE = 16

    private var exoPlayer: ExoPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val prefetchScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val historyScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var loadJob: Job? = null
    private var progressJob: Job? = null
    private var activeVideo: Video? = null
    private var appContext: Context? = null
    private var pendingStartPosMs: Long = 0L
    private var lastPersistedPosMs: Long = -1L
    private var lastKnownUrls: List<String> = emptyList()
    private var recoveryAttempts: Int = 0
    private var loadGeneration: Long = 0L

    private data class CachedExtraction(
        val result: InnerTubeVideoStreamExtractor.VideoExtractionResult,
        val cachedAtMs: Long,
    )

    private val extractionCache = LruCache<String, CachedExtraction>(EXTRACTION_CACHE_SIZE)
    private val inFlightPrefetches = ConcurrentHashMap<String, Job>()

    /** Bumped whenever cached stream URLs are known to be stale; late prefetches must not store. */
    @Volatile
    private var cacheGeneration: Long = 0L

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
                .setWakeMode(C.WAKE_MODE_NETWORK)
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
                                    val targetStart = pendingStartPosMs
                                    if (targetStart > 0L) {
                                        pendingStartPosMs = 0L
                                        if (currentPosition < targetStart - 1_500L) {
                                            seekTo(targetStart)
                                            _currentPositionMs.value = targetStart
                                        }
                                    }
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

                        override fun onPlayerError(error: PlaybackException) {
                            handlePlayerError(error)
                        }
                    })
                    exoPlayer = this
                }
        }
    }

    /**
     * Stream URLs handed out by the fast client can be refused by YouTube after about a minute,
     * and so can cached URLs minted for a client that has since been gated. A refusal demotes the
     * client (so the next extraction picks a surviving one), drops every cached extraction, and
     * reloads this card with fresh URLs instead of retrying the dead ones forever.
     */
    private fun handlePlayerError(error: PlaybackException) {
        val player = exoPlayer ?: return
        val video = activeVideo ?: return
        val code = error.errorCode

        if (_isLive.value || code == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            player.seekToDefaultPosition()
            player.prepare()
            player.play()
            return
        }

        val httpCode = extractHttpStatusCode(error)
        val isStreamRefusal =
            (code == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS && httpCode in setOf(403, 404, 410)) ||
                code == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
                code == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND

        if (isStreamRefusal) {
            reportStreamDenied(httpCode)
        }

        if (recoveryAttempts >= MAX_RECOVERY_ATTEMPTS) {
            Log.w(
                TAG,
                "Giving up on feed video ${video.id} after $recoveryAttempts recoveries " +
                    "(code=$code http=$httpCode): ${error.message}",
            )
            abandonPlayback()
            return
        }
        recoveryAttempts++

        val resumePos =
            player.currentPosition.coerceAtLeast(0L).let { pos ->
                if (pos > 0L) pos else _currentPositionMs.value
            }
        if (resumePos > 0L) _currentPositionMs.value = resumePos

        Log.w(
            TAG,
            "Feed playback error for ${video.id} code=$code http=$httpCode at ${resumePos}ms — " +
                "recovery $recoveryAttempts/$MAX_RECOVERY_ATTEMPTS",
        )
        runCatching { player.stop() }

        val context = appContext
        if (context == null) {
            abandonPlayback()
            return
        }
        launchLoad(
            video = video,
            context = context,
            resumeFromMs = resumePos.takeIf { it > 0L },
            forceFreshExtraction = isStreamRefusal || isDecoderOrFormatError(code),
            generation = loadGeneration,
        )
    }

    private fun isDecoderOrFormatError(errorCode: Int): Boolean =
        when (errorCode) {
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
            -> true

            else -> false
        }

    private fun reportStreamDenied(httpCode: Int) {
        val urls = lastKnownUrls
        for (url in urls) {
            when (ClientGateTracker.reportDenied(url)) {
                StreamDenialKind.ATTESTATION_GATED -> Unit
                StreamDenialKind.TOKEN_REJECTED -> WebPoTokenSession.reportTokenRejected()
                StreamDenialKind.URL_EXPIRED, StreamDenialKind.UNKNOWN -> Unit
            }
        }
        invalidateExtractions()
        Log.w(
            TAG,
            "Feed stream refused (HTTP $httpCode) — demoted clients=${ClientGateTracker.gatedClients().joinToString()} " +
                "urls=${urls.size}",
        )
    }

    private fun extractHttpStatusCode(error: PlaybackException): Int {
        try {
            var cause: Throwable? = error.cause
            while (cause != null) {
                val current = cause
                val field =
                    runCatching { current.javaClass.getField("responseCode") }.getOrNull()
                        ?: runCatching { current.javaClass.getDeclaredField("responseCode") }.getOrNull()
                if (field != null) {
                    field.isAccessible = true
                    return (field.get(current) as? Int) ?: 0
                }
                cause = current.cause
            }
        } catch (_: Exception) {
            // Status code unavailable; the error code still drives recovery.
        }
        return 0
    }

    private fun invalidateExtractions() {
        cacheGeneration++
        synchronized(extractionCache) { extractionCache.evictAll() }
    }

    private fun cachedExtraction(videoId: String): InnerTubeVideoStreamExtractor.VideoExtractionResult? {
        val cached = synchronized(extractionCache) { extractionCache.get(videoId) } ?: return null
        if (System.currentTimeMillis() - cached.cachedAtMs >= EXTRACTION_CACHE_TTL_MS) return null
        val client = firstStreamClient(cached.result)
        if (client != null && ClientGateTracker.isGated(client)) return null
        return cached.result
    }

    private fun putExtraction(
        videoId: String,
        result: InnerTubeVideoStreamExtractor.VideoExtractionResult,
        generation: Long,
    ) {
        if (generation != cacheGeneration) return
        val client = firstStreamClient(result)
        if (client != null && ClientGateTracker.isGated(client)) return
        synchronized(extractionCache) {
            extractionCache.put(videoId, CachedExtraction(result, System.currentTimeMillis()))
        }
    }

    private fun firstStreamClient(result: InnerTubeVideoStreamExtractor.VideoExtractionResult): String? {
        val firstUrl = result.videoFormats.firstOrNull()?.url ?: result.audioFormats.firstOrNull()?.url
        return StreamDenialClassifier.clientOf(firstUrl)
    }

    /**
     * Proactively extracts and caches stream URLs for upcoming visible feed cards so scrolling
     * into the next card starts inline playback almost instantaneously instead of waiting 2-3s.
     */
    fun prefetch(videos: List<Video>) {
        if (videos.isEmpty()) return
        videos.take(3).forEach { video ->
            val id = video.id
            if (id.isBlank() || video.isUpcoming || video.isShort) return@forEach
            if (cachedExtraction(id) != null) return@forEach
            if (inFlightPrefetches[id]?.isActive == true) return@forEach

            val generation = cacheGeneration
            val job = prefetchScope.launch {
                try {
                    val extracted = InnerTubeVideoStreamExtractor.extract(id)
                    if (extracted != null) putExtraction(id, extracted, generation)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Best-effort prefetch
                } finally {
                    inFlightPrefetches.remove(id)
                }
            }
            inFlightPrefetches[id] = job
        }
    }

    private suspend fun extractOrCached(
        videoId: String,
        forceFresh: Boolean = false,
    ): InnerTubeVideoStreamExtractor.VideoExtractionResult? {
        if (forceFresh) {
            synchronized(extractionCache) { extractionCache.remove(videoId) }
        } else {
            cachedExtraction(videoId)?.let { return it }
            inFlightPrefetches[videoId]?.let { job ->
                runCatching { job.join() }
            }
            cachedExtraction(videoId)?.let { return it }
        }
        val generation = cacheGeneration
        return withContext(Dispatchers.IO) {
            InnerTubeVideoStreamExtractor.extract(videoId)
        }?.also { result ->
            putExtraction(videoId, result, generation)
        }
    }

    fun play(video: Video, context: Context) {
        if (_activeVideoId.value == video.id) return
        if (GlobalPlayerState.currentVideo.value != null &&
            GlobalPlayerState.miniPlayerExpansionState.value == MiniPlayerExpansionState.EXPANDED) {
            return
        }

        stop()
        appContext = context.applicationContext
        activeVideo = video
        lastPersistedPosMs = -1L
        pendingStartPosMs = 0L
        lastKnownUrls = emptyList()
        recoveryAttempts = 0
        loadGeneration++
        _activeVideoId.value = video.id
        _isLive.value = video.isLive
        _isReadyToPlay.value = false
        _isFirstFrameRendered.value = false
        _currentPositionMs.value = 0L
        _durationMs.value = if (video.isLive) 0L else (video.duration * 1000L).coerceAtLeast(0L)

        val player = getPlayer(context)
        player.volume = if (_isMuted.value) 0f else 1f
        player.repeatMode = if (video.isLive) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL

        launchLoad(
            video = video,
            context = context.applicationContext,
            resumeFromMs = null,
            forceFreshExtraction = false,
            generation = loadGeneration,
        )
    }

    private fun launchLoad(
        video: Video,
        context: Context,
        resumeFromMs: Long?,
        forceFreshExtraction: Boolean,
        generation: Long,
    ) {
        loadJob?.cancel()
        loadJob = scope.launch {
            try {
                val startPosMs =
                    if (resumeFromMs != null) {
                        resumeFromMs.coerceAtLeast(0L)
                    } else {
                        val savedProgress =
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    ViewHistory.getInstance(context).getWatchProgress(video.id)
                                }.getOrNull()
                            }
                        val resolvedDurationMs =
                            savedProgress?.duration?.takeIf { it > 0L }
                                ?: (video.duration * 1000L).coerceAtLeast(0L)
                        if (!video.isLive &&
                            savedProgress != null &&
                            savedProgress.position >= 1_000L &&
                            (resolvedDurationMs <= 0L || savedProgress.position < (resolvedDurationMs * 0.95f))
                        ) {
                            savedProgress.position
                        } else {
                            0L
                        }
                    }
                if (startPosMs > 0L) {
                    _currentPositionMs.value = startPosMs
                    if (resumeFromMs == null) lastPersistedPosMs = startPosMs
                }

                val preferredQuality =
                    try {
                        PlayerPreferences(context).feedPlaybackQuality.first()
                    } catch (_: Exception) {
                        VideoQuality.Q_480P
                    }

                val extraction = extractOrCached(video.id, forceFresh = forceFreshExtraction)
                if (extraction == null) {
                    if (_activeVideoId.value == video.id && generation == loadGeneration) {
                        Log.w(TAG, "No playable extraction for feed video ${video.id}")
                        abandonPlayback()
                    }
                    return@launch
                }

                if (_activeVideoId.value != video.id || generation != loadGeneration) return@launch

                // Opening the shared cache index on first use scans the cache directory, so it must
                // not happen on the main thread in the middle of a feed scroll.
                val dataSources =
                    withContext(Dispatchers.IO) {
                        val upstream =
                            DefaultDataSource.Factory(
                                context.applicationContext,
                                YouTubeHttpDataSource.Factory(),
                            )
                        val cache =
                            SharedPlayerCacheProvider.existing()
                                ?: SharedPlayerCacheProvider.getOrCreate(context.applicationContext)
                        val cached =
                            CacheDataSource.Factory()
                                .setCache(cache)
                                .setUpstreamDataSourceFactory(upstream)
                                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                        upstream to cached
                    }
                if (_activeVideoId.value != video.id || generation != loadGeneration) return@launch
                val upstream = dataSources.first
                val dataSourceFactory = dataSources.second

                val convertedVideos = InnerTubeStreamBridge.convertVideoFormats(extraction.videoFormats)
                val convertedAudios = InnerTubeStreamBridge.convertAudioFormats(extraction.audioFormats)

                val filteredVideos =
                    if (convertedVideos.isNotEmpty()) {
                        if (preferredQuality != VideoQuality.AUTO) {
                            // Nearest height to the viewer's preference, but always the most
                            // device-safe codec at that height (H.264 before VP9 before AV1). The
                            // old first-match pick could land on AV1, which stalls on phones with
                            // a slow/buggy software decoder.
                            val targetHeight = preferredQuality.height
                            val nearest =
                                convertedVideos.minByOrNull {
                                    kotlin.math.abs(VideoCodecUtils.qualityHeightFromStream(it) - targetHeight)
                                }
                            val chosenHeight = nearest?.let { VideoCodecUtils.qualityHeightFromStream(it) }
                            val safestAtHeight =
                                convertedVideos
                                    .filter { VideoCodecUtils.qualityHeightFromStream(it) == chosenHeight }
                                    .minByOrNull { VideoCodecUtils.playbackCodecRank(it) }
                            if (safestAtHeight != null) listOf(safestAtHeight) else convertedVideos
                        } else {
                            // Auto: keep the adaptive ladder but leave AV1 out while any codec
                            // with wider hardware support is offered at the same heights.
                            val nonAv1 =
                                convertedVideos.filter {
                                    VideoCodecUtils.playbackCodecRank(it) < VideoCodecUtils.playbackCodecRank("av1")
                                }
                            nonAv1.ifEmpty { convertedVideos }
                        }
                    } else {
                        convertedVideos
                    }

                val resolver =
                    VideoPlaybackResolver(
                        dashDataSourceFactory = dataSourceFactory,
                        progressiveDataSourceFactory = dataSourceFactory,
                        liveDashDataSourceFactory = upstream,
                        liveHlsDataSourceFactory = upstream,
                        mediaId = video.id,
                    )

                val isLiveStream = extraction.isLive || video.isLive
                _isLive.value = isLiveStream
                val player = exoPlayer ?: return@launch
                player.repeatMode = if (isLiveStream) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL

                val originalAudio =
                    convertedAudios.firstOrNull {
                        it.audioTrackType == org.schabi.newpipe.extractor.stream.AudioTrackType.ORIGINAL
                    } ?: convertedAudios.firstOrNull()

                val mediaSource =
                    resolver.resolve(
                        videoStreams = filteredVideos,
                        audioStream = originalAudio,
                        dashManifestUrl = extraction.playerResponse.streamingData?.dashManifestUrl,
                        hlsUrl = extraction.liveHlsUrl,
                        durationSeconds = if (isLiveStream) 0L else video.duration.toLong(),
                        isLiveStream = isLiveStream,
                        asAdaptiveLadder = filteredVideos.size > 1,
                    ) ?: run {
                        val muxedUrl =
                            extraction.playerResponse.streamingData?.formats
                                ?.firstOrNull { !it.url.isNullOrEmpty() }
                                ?.url
                        if (muxedUrl != null) {
                            ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(MediaItem.fromUri(muxedUrl))
                        } else {
                            null
                        }
                    } ?: run {
                        if (_activeVideoId.value == video.id && generation == loadGeneration) {
                            Log.w(TAG, "Resolver produced no media source for feed video ${video.id}")
                            abandonPlayback()
                        }
                        return@launch
                    }

                lastKnownUrls =
                    buildList {
                        extraction.videoFormats.forEach { format ->
                            format.url?.takeIf { it.isNotBlank() }?.let(::add)
                        }
                        extraction.audioFormats.forEach { format ->
                            format.url?.takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }

                val startPos =
                    if (!isLiveStream && startPosMs > 0L) {
                        pendingStartPosMs = startPosMs
                        _currentPositionMs.value = startPosMs
                        startPosMs
                    } else {
                        pendingStartPosMs = 0L
                        0L
                    }
                if (startPos > 0L) {
                    player.setMediaSource(mediaSource, startPos)
                } else {
                    player.setMediaSource(mediaSource)
                }
                player.prepare()
                if (isLiveStream) {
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
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                Log.w(TAG, "Feed playback load failed for ${video.id}", e)
                if (_activeVideoId.value == video.id && generation == loadGeneration) {
                    abandonPlayback()
                }
            }
        }
    }

    private fun persistProgressAsync(
        video: Video?,
        positionMs: Long,
        durationMs: Long,
        isLiveStream: Boolean,
    ) {
        val ctx = appContext ?: return
        val targetVideo = video ?: return
        if (isLiveStream || positionMs < 1_000L) return
        val effectiveDuration =
            durationMs.takeIf { it > 0L }
                ?: (targetVideo.duration * 1000L).takeIf { it > 0L }
                ?: return
        val clampedPos = positionMs.coerceIn(0L, effectiveDuration)
        lastPersistedPosMs = clampedPos
        historyScope.launch {
            try {
                ViewHistory.getInstance(ctx).savePlaybackPosition(
                    videoId = targetVideo.id,
                    position = clampedPos,
                    duration = effectiveDuration,
                    title = targetVideo.title,
                    thumbnailUrl = targetVideo.thumbnailUrl,
                    channelName = targetVideo.channelName,
                    channelId = targetVideo.channelId,
                    isMusic = false,
                    isShort = targetVideo.isShort,
                )
            } catch (_: Exception) {
                // Ignore best-effort history save failures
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
                    if (!_isLive.value && pos >= 1_000L && kotlin.math.abs(pos - lastPersistedPosMs) >= 1_500L) {
                        val dur = p.duration.takeIf { it > 0L } ?: _durationMs.value
                        persistProgressAsync(activeVideo, pos, dur, isLiveStream = false)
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
            pendingStartPosMs = 0L
            p.seekTo(target)
            _currentPositionMs.value = target
            persistProgressAsync(activeVideo, target, maxDur, isLiveStream = _isLive.value)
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
        // Persist watched position before resetting ExoPlayer so blue timeline & resume stay exact
        val finishingVideo = activeVideo
        val finishingIsLive = _isLive.value
        val finishingDur = exoPlayer?.duration?.takeIf { it > 0L } ?: _durationMs.value
        val finishingPos =
            exoPlayer?.currentPosition?.takeIf { it > 0L }
                ?: _currentPositionMs.value
        if (finishingVideo != null && !finishingIsLive && finishingPos >= 1_000L) {
            persistProgressAsync(finishingVideo, finishingPos, finishingDur, isLiveStream = false)
        }

        loadJob?.cancel()
        progressJob?.cancel()
        loadGeneration++
        activeVideo = null
        pendingStartPosMs = 0L
        lastPersistedPosMs = -1L
        lastKnownUrls = emptyList()
        recoveryAttempts = 0
        _activeVideoId.value = null
        _isLive.value = false
        _isReadyToPlay.value = false
        _isFirstFrameRendered.value = false
        _isPlaying.value = false
        _currentPositionMs.value = 0L
        exoPlayer?.let { p ->
            runCatching {
                p.clearVideoSurface()
                p.stop()
                p.clearMediaItems()
            }
        }
    }

    /**
     * Stops playback after the recovery budget is spent and releases the player, so a codec or
     * network condition that broke this card cannot leak into the next one. The next [play] starts
     * from a fresh ExoPlayer instance.
     */
    private fun abandonPlayback() {
        loadJob?.cancel()
        progressJob?.cancel()
        loadGeneration++
        activeVideo = null
        pendingStartPosMs = 0L
        lastPersistedPosMs = -1L
        lastKnownUrls = emptyList()
        recoveryAttempts = 0
        _activeVideoId.value = null
        _isLive.value = false
        _isReadyToPlay.value = false
        _isFirstFrameRendered.value = false
        _isPlaying.value = false
        _currentPositionMs.value = 0L
        exoPlayer?.let { p ->
            runCatching {
                p.clearVideoSurface()
                p.stop()
                p.clearMediaItems()
            }
            runCatching { p.release() }
        }
        exoPlayer = null
    }

    fun release() {
        abandonPlayback()
    }
}
