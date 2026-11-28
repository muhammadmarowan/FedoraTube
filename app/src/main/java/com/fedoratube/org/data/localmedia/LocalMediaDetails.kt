package com.fedoratube.org.data.localmedia

import com.fedoratube.org.data.model.Video
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalMediaDetails
    @Inject
    constructor() {
        suspend fun enrich(video: Video): Video? = null
    }
