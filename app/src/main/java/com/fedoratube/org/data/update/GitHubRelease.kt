package com.fedoratube.org.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

private val ReleaseJson = Json { ignoreUnknownKeys = true }
private const val SHA256_PREFIX = "sha256:"
private const val FOSS_PREFIX = "flow-foss"
private const val UNIVERSAL_APK = "flow.apk"
private const val APK_SUFFIX = ".apk"
private const val NIGHTLY_TAG = "nightly"
private const val NIGHTLY_MARKER = "nightly"

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
    val size: Long = 0,
    val digest: String? = null,
)

internal fun parseGitHubRelease(json: String): GitHubRelease = ReleaseJson.decodeFromString(GitHubRelease.serializer(), json)

internal fun parseGitHubReleases(json: String): List<GitHubRelease> =
    runCatching {
        ReleaseJson.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(GitHubRelease.serializer()),
            json,
        )
    }.getOrDefault(emptyList())

/**
 * [release] as an [AppRelease] when it is newer than [currentVersion], when a pre-release build is
 * promoted to a stable release of the same version, or when [forceChannelSwitch] is true; otherwise null.
 */
internal fun GitHubRelease.toAppReleaseIfNewer(
    currentVersion: String,
    supportedAbis: List<String>,
    includeBeta: Boolean = false,
    forceChannelSwitch: Boolean = false,
    currentIsPrerelease: Boolean = false,
): AppRelease? {
    if (draft || isNightlyRelease()) return null
    if (!includeBeta && prerelease) return null
    if (tagName.isBlank()) return null
    val isNewerVersion = AppVersions.isNewer(tagName, currentVersion)
    val isSameVersion = AppVersions.isSame(tagName, currentVersion)
    val isPromotedToStable = currentIsPrerelease && !prerelease && isSameVersion
    // A channel switch may move between stable and pre-release builds of the same version, but it
    // must never offer the same channel again or an older version as a downgrade (Android rejects
    // those installs anyway).
    val isSameVersionChannelSwitch =
        forceChannelSwitch && isSameVersion && currentIsPrerelease != prerelease
    if (!isNewerVersion && !isPromotedToStable && !isSameVersionChannelSwitch) return null
    val apk = selectApk(assets, supportedAbis)?.toReleaseApk() ?: return null
    return AppRelease(
        // Keep a -beta.N suffix so pre-release channels get distinct keys and titles.
        version = tagName.trim().removePrefix("v"),
        tag = tagName,
        notes = body.orEmpty(),
        publishedAt = publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
        pageUrl = htmlUrl,
        apk = apk,
        isPrerelease = prerelease,
    )
}

/** The retired rolling nightly release, or any old tag that still carries nightly APKs. */
internal fun GitHubRelease.isNightlyRelease(): Boolean =
    tagName.equals(NIGHTLY_TAG, ignoreCase = true) ||
        assets.any { it.name.contains(NIGHTLY_MARKER, ignoreCase = true) }

/** Stable releases only: prereleases, drafts and nightlies never reach the updater. */
internal fun GitHubRelease.isStableRelease(): Boolean =
    !prerelease && !draft && !isNightlyRelease()

/** Eligible releases for the updater: allows prereleases when [includePrerelease] is true. */
internal fun GitHubRelease.isEligibleRelease(includePrerelease: Boolean): Boolean =
    !draft && !isNightlyRelease() && (includePrerelease || !prerelease)

/**
 * The github-flavour APK for this device: the split build for its preferred ABI, else the universal
 * `flow.apk`, else any github APK. Foss builds are never picked; they are signed for other stores.
 */
internal fun selectApk(
    assets: List<GitHubAsset>,
    supportedAbis: List<String>,
): GitHubAsset? {
    val github =
        assets.filter {
            it.name.endsWith(APK_SUFFIX, ignoreCase = true) &&
                !it.name.startsWith(FOSS_PREFIX, ignoreCase = true) &&
                !it.name.contains(NIGHTLY_MARKER, ignoreCase = true)
        }
    val matchesAbi = { asset: GitHubAsset, abi: String ->
        val lowerName = asset.name.lowercase()
        val lowerAbi = abi.lowercase()
        lowerName == "flow-$lowerAbi.apk" ||
            lowerName.contains("-$lowerAbi-") ||
            lowerName.contains("-$lowerAbi.") ||
            lowerName.contains("_${lowerAbi}_") ||
            lowerName.contains("_$lowerAbi.")
    }
    val splits = github.filter { asset -> supportedAbis.any { abi -> matchesAbi(asset, abi) } }
    if (splits.isNotEmpty()) {
        return supportedAbis.firstNotNullOfOrNull { abi -> splits.firstOrNull { matchesAbi(it, abi) } }
    }
    val publishesSplits = github.any {
        it.name.startsWith("flow-", ignoreCase = true) ||
            it.name.contains("-arm", ignoreCase = true) ||
            it.name.contains("-x86", ignoreCase = true)
    }
    val isUniversal = { name: String -> name.equals(UNIVERSAL_APK, ignoreCase = true) || name.contains("universal", ignoreCase = true) }
    if (publishesSplits && github.none { isUniversal(it.name) }) return null
    return github.firstOrNull { isUniversal(it.name) } ?: github.firstOrNull()
}

private fun GitHubAsset.toReleaseApk(): ReleaseApk =
    ReleaseApk(
        name = name,
        url = downloadUrl,
        sizeBytes = size,
        sha256 = digest?.takeIf { it.startsWith(SHA256_PREFIX) }?.removePrefix(SHA256_PREFIX)?.lowercase(),
    )
