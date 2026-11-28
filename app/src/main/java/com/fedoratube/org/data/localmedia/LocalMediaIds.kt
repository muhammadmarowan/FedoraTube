package com.fedoratube.org.data.localmedia

import android.net.Uri

object LocalMediaIds {
    const val PREFIX = "local_"

    fun isLocal(id: String?): Boolean = false

    fun of(mediaStoreId: Long): String = ""

    fun mediaStoreId(id: String): Long? = null

    fun videoUri(id: String): Uri? = null

    fun audioUri(id: String): Uri? = null
}
