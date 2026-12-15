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
    ): Boolean {
        val numeric = compare(candidate, current)
        if (numeric != 0) return numeric > 0
        // Same numbers: a beta.2 supersedes beta.1, while a stable release of the same number is
        // never "newer" here (that promotion is handled separately by channel logic).
        return comparePrerelease(candidate, current) > 0
    }

    fun isSame(
        candidate: String,
        current: String,
    ): Boolean = compare(candidate, current) == 0

    private fun comparePrerelease(
        a: String,
        b: String,
    ): Int {
        val aSuffix = a.trim().removePrefix("v").substringAfter('-', "")
        val bSuffix = b.trim().removePrefix("v").substringAfter('-', "")
        if (aSuffix.isEmpty() || bSuffix.isEmpty()) return 0
        val aParts = aSuffix.split('.')
        val bParts = bSuffix.split('.')
        for (i in 0 until maxOf(aParts.size, bParts.size)) {
            val ap = aParts.getOrElse(i) { "" }
            val bp = bParts.getOrElse(i) { "" }
            val an = ap.toIntOrNull()
            val bn = bp.toIntOrNull()
            val result = if (an != null && bn != null) an.compareTo(bn) else ap.compareTo(bp, ignoreCase = true)
            if (result != 0) return result
        }
        return 0
    }
}
