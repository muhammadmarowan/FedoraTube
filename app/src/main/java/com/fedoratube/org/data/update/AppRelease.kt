package com.fedoratube.org.data.update

import java.time.Instant

/** A published FedoraTube release that is newer than (or promoted to stable over) the running build. */
data class AppRelease(
    val version: String,
    val tag: String,
    val notes: String,
    val publishedAt: Instant?,
    val pageUrl: String,
    val apk: ReleaseApk?,
    val isPrerelease: Boolean = false,
) {
    /** Distinct key separating pre-release vs stable builds of the same version number. */
    val channelKey: String
        get() = if (isPrerelease) "$version-pre" else "$version-stable"
}

/** The APK this device should install: the build for its ABI, with the size and digest GitHub reports. */
data class ReleaseApk(
    val name: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String?,
)

/** Orders dotted version names, ignoring a leading `v` and anything after the first `-`. */
object AppVersions {
    fun normalize(version: String): String = version.trim().removePrefix("v").substringBefore('-')

    fun compare(
        a: String,
        b: String,
    ): Int {
        val aParts = normalize(a).split('.').map { it.toIntOrNull() ?: 0 }
        val bParts = normalize(b).split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(aParts.size, bParts.size)) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun isNewer(
        candidate: String,
        current: String,
    ): Boolean = compare(candidate, current) > 0

    fun isSame(
        candidate: String,
        current: String,
    ): Boolean = compare(candidate, current) == 0
}
