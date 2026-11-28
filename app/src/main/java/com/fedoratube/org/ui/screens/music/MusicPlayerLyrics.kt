package com.fedoratube.org.ui.screens.music

import android.content.Context
import com.fedoratube.org.data.local.PlayerPreferences
import com.fedoratube.org.data.music.model.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

internal class MusicPlayerLyrics(
    private val context: Context,
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<MusicPlayerUiState>,
    private val playerPreferences: PlayerPreferences,
) {
    fun setShowTranslation(show: Boolean) {}
    fun setShowRomanization(show: Boolean) {}
    fun setAutoRomanize(enabled: Boolean) {}
    fun setKeepScreenOn(enabled: Boolean) {}
    fun fetch(
        videoId: String,
        artist: String,
        title: String,
        duration: Int? = null,
        album: String? = null,
    ) {}
    fun ensureLoaded(track: MusicTrack) {}
    fun refresh() {}
    fun browseCandidates() {}
    fun cancelBrowse() {}
    fun applyCandidate(candidate: Any) {}
    fun applyEdited(text: String) {}
    fun adjustSyncOffset(deltaMs: Long) {}
    fun resetSyncOffset() {}
    fun setTextAlign(align: String) {}
}
