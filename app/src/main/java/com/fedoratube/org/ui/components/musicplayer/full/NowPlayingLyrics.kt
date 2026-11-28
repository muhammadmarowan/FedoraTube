package com.fedoratube.org.ui.components.musicplayer.full

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color
import com.fedoratube.org.ui.screens.music.MusicPlayerUiState
import com.fedoratube.org.ui.screens.music.MusicPlayerViewModel

@Composable
internal fun NowPlayingLyricsSheet(
    uiState: MusicPlayerUiState,
    viewModel: MusicPlayerViewModel,
    visible: Boolean,
    retainContent: Boolean,
    backdropBaseColor: Color,
    accentColor: Color,
    fallbackTitle: String,
    fallbackArtist: String,
    artworkUrl: String,
    positionState: State<Long>,
    baseTextSize: Float,
    onDismiss: () -> Unit,
) {}

@Composable
internal fun NowPlayingLyricsPane(
    uiState: MusicPlayerUiState,
    viewModel: MusicPlayerViewModel,
    accentColor: Color,
    backdropColor: Color,
    positionState: State<Long>,
    active: Boolean,
) {}
