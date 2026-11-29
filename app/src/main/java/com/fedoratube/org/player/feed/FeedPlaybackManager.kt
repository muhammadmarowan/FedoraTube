package com.fedoratube.org.player.feed

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.local.VideoQuality
import com.fedoratube.org.data.local.ViewHistory
import com.fedoratube.org.data.model.Video
import com.fedoratube.org.player.GlobalPlayerState
import com.fedoratube.org.player.MiniPlayerExpansionState
import com.fedoratube.org.player.cache.SharedPlayerCacheProvider
import com.fedoratube.org.player.datasource.YouTubeHttpDataSource
import com.fedoratube.org.player.stream.InnerTubeVideoStreamExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages inline video playback for feed cards when scrolling stops (YouTube style).
 */
@OptIn(UnstableApi::class)
object FeedPlaybackManager {
    private var exoPlayer: ExoPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var loadJob: Job? = null
    private var progressJob: Job? = null

    private val _activeVideoId = MutableStateFlow<String?>(null)
    val activeVideoId: StateFlow<String?> = _activeVideoId.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isFirstFrameRendered = MutableStateFlow(false)
    val isFirstFrameRendered: StateFlow<Boolean> = _isFirstFrameRendered.asStateFlow()

    private val _isMuted = MutableStateFlow(true)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    fun getPlayer(context: Context): ExoPlayer {
        return exoPlayer ?: run {
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 25_000,
                    /* maxBufferMs = */ 60_000,
                    /* bufferForPlaybackMs = */ 2_000,
                    /* bufferForPlaybackAfterRebufferMs = */ 3_000,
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
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) {
                                _durationMs.value = duration.coerceAtLeast(0L)
                            }
                        }
                    })
                    exoPlayer = this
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
        _isFirstFrameRendered.value = false
        _currentPositionMs.value = 0L
        _durationMs.value = (video.duration * 1000L).coerceAtLeast(0L)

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

                val extraction = withContext(Dispatchers.IO) {
                    InnerTubeVideoStreamExtractor.extract(video.id)
                } ?: return@launch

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

                // Check for single muxed format (audio + video together) first to avoid stream desync / stall
                val muxedFormats = extraction.playerResponse.streamingData?.formats?.filter { !it.url.isNullOrEmpty() }
                val muxedCandidate = if (!muxedFormats.isNullOrEmpty()) {
                    if (preferredQuality != VideoQuality.AUTO) {
                        muxedFormats.minByOrNull { kotlin.math.abs((it.height ?: 0) - preferredQuality.height) }
                    } else {
                        muxedFormats.minByOrNull { kotlin.math.abs((it.height ?: 0) - 480) } ?: muxedFormats.firstOrNull()
                    }
                } else null

                val mediaSource = if (muxedCandidate?.url != null) {
                    ProgressiveMediaSource.Factory(dataSourceFactory)
                        .createMediaSource(MediaItem.fromUri(muxedCandidate.url))
                } else {
                    val validFormats = extraction.videoFormats.filter { it.url != null && !it.url.isNullOrEmpty() }
                    val videoCandidate = if (preferredQuality != VideoQuality.AUTO) {
                        validFormats.minByOrNull { kotlin.math.abs((it.height ?: 0) - preferredQuality.height) }
                            ?: validFormats.firstOrNull()
                    } else {
                        validFormats.minByOrNull { kotlin.math.abs((it.height ?: 0) - 480) }
                            ?: validFormats.firstOrNull()
                    }

                    val audioCandidate = extraction.audioFormats.firstOrNull {
                        it.url != null && !it.url.isNullOrEmpty()
                    } ?: extraction.audioFormats.firstOrNull()

                    val videoUrl = videoCandidate?.url
                    val audioUrl = audioCandidate?.url

                    if (videoUrl != null) {
                        if (audioUrl != null) {
                            val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(MediaItem.fromUri(videoUrl))
                            val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(MediaItem.fromUri(audioUrl))
                            MergingMediaSource(true, true, videoSource, audioSource)
                        } else {
                            ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(MediaItem.fromUri(videoUrl))
                        }
                    } else null
                } ?: return@launch

                player.setMediaSource(mediaSource)
                player.prepare()
                if (startPosMs > 0L) {
                    player.seekTo(startPosMs)
                    _currentPositionMs.value = startPosMs
                }
                player.play()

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
                    _currentPositionMs.value = p.currentPosition
                    if (p.duration > 0) {
                        _durationMs.value = p.duration
                    }
                }
                delay(200)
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
        val pos = if (_activeVideoId.value == videoId) {
            _currentPositionMs.value.takeIf { it > 1000L }
        } else null
        stop()
        return pos
    }

    fun stop() {
        loadJob?.cancel()
        progressJob?.cancel()
        _activeVideoId.value = null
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
