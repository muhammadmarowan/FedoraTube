package com.fedoratube.org.data.localmedia

import android.net.Uri
import com.fedoratube.org.player.stream.ResolvedCaption
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalSubtitles
    @Inject
    constructor() {
        suspend fun beside(videoPath: String): List<ResolvedCaption> = emptyList()
        suspend fun picked(videoId: String): List<ResolvedCaption> = emptyList()
        suspend fun offsetMs(videoId: String): Long = 0L
        suspend fun setOffsetMs(videoId: String, offsetMs: Long) {}
        suspend fun pick(videoId: String, uri: Uri): ResolvedCaption? = null
        suspend fun folderDocument(videoPath: String): Uri? = null
    }
