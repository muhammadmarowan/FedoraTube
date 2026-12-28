package com.fedoratube.org.data.update

import android.os.Build
import com.fedoratube.org.BuildConfig
import com.fedoratube.org.data.local.LocalDataManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val STABLE_RELEASE_API = "https://api.github.com/repos/muhammadmarowan/FedoraTube/releases/latest"
private const val ALL_RELEASES_API = "https://api.github.com/repos/muhammadmarowan/FedoraTube/releases"
private const val RELEASES_ATOM_FEED = "https://github.com/muhammadmarowan/FedoraTube/releases.atom"
private const val GITHUB_DOWNLOAD_BASE = "https://github.com/muhammadmarowan/FedoraTube/releases/download"
private const val GITHUB_RELEASE_TAG_BASE = "https://github.com/muhammadmarowan/FedoraTube/releases/tag"
private const val GITHUB_JSON = "application/vnd.github+json"

/** Where an automatic check may surface a release; each announces a version once. */
enum class UpdateAnnouncement { LAUNCH_PAGE, NOTIFICATION }

/** How the automatic checks space themselves out and which releases they may show. */
internal object UpdateSchedule {
    val COOLDOWN_MS: Long = TimeUnit.MINUTES.toMillis(1)

    fun isDue(
        lastCheckMs: Long,
        nowMs: Long,
    ): Boolean = nowMs < lastCheckMs || nowMs - lastCheckMs >= COOLDOWN_MS

    fun mayAnnounce(
        version: String,
        skippedVersion: String?,
        announcedVersion: String?,
    ): Boolean = version != skippedVersion && version != announcedVersion
}

/**
 * The one place Flow asks GitHub about releases. The launch check, the background worker and the
 * Settings button all come through here, so a cold start never fetches twice and a skipped version
 * stays skipped everywhere.
 */
@Singleton
class UpdateRepository
    @Inject
    constructor(
        private val client: OkHttpClient,
        private val dataManager: LocalDataManager,
    ) {
        private val mutex = Mutex()
        private val _latest = MutableStateFlow<AppRelease?>(null)
        private val _allReleases = MutableStateFlow<List<GitHubRelease>>(emptyList())

        /** The newest release found this process, or null when none is known or this build is current. */
        val latest: StateFlow<AppRelease?> = _latest.asStateFlow()

        /** All releases fetched from GitHub. */
        val allReleases: StateFlow<List<GitHubRelease>> = _allReleases.asStateFlow()

        /** Asks GitHub now on the installed build's channel. Throws when the request fails. */
        suspend fun fetch(): AppRelease? = mutex.withLock { fetchLocked() }

        /**
         * For the automatic checks: fetches only once the cooldown has passed, and returns a release
         * only if [announcement] has not shown this version before and the user has not skipped it.
         */
        suspend fun releaseToAnnounce(
            announcement: UpdateAnnouncement,
            nowMs: Long = System.currentTimeMillis(),
        ): AppRelease? =
            mutex.withLock {
                val release =
                    if (UpdateSchedule.isDue(dataManager.lastUpdateCheck.first(), nowMs)) {
                        runCatching { fetchLocked() }.getOrNull() ?: return@withLock null
                    } else {
                        _latest.value ?: return@withLock null
                    }
                val announced =
                    when (announcement) {
                        UpdateAnnouncement.LAUNCH_PAGE -> dataManager.promptedUpdateVersion.first()
                        UpdateAnnouncement.NOTIFICATION -> dataManager.notifiedUpdateVersion.first()
                    }
                if (!UpdateSchedule.mayAnnounce(release.channelKey, dataManager.skippedUpdateVersion.first(), announced)) {
                    return@withLock null
                }
                when (announcement) {
                    UpdateAnnouncement.LAUNCH_PAGE -> dataManager.setPromptedUpdateVersion(release.channelKey)
                    UpdateAnnouncement.NOTIFICATION -> dataManager.setNotifiedUpdateVersion(release.channelKey)
                }
                release
            }

        suspend fun skip(versionKey: String) = dataManager.setSkippedUpdateVersion(versionKey)

        private suspend fun fetchLocked(): AppRelease? {
            // The installed build alone decides the channel: stable builds only receive stable
            // releases, and pre-release builds only receive pre-releases. There is no in-app
            // switch that can cross channels; installing a build of that channel is the opt-in.
            val preReleaseChannel = BuildConfig.IS_PRE_RELEASE
            val userAgent = "FedoraTube/${BuildConfig.VERSION_NAME}"
            val parsed =
                withContext(Dispatchers.IO) {
                    if (preReleaseChannel) {
                        fetchNewestRelease(userAgent, preReleaseChannel = true)
                            ?: fetchFromReleasesAtomFallback(userAgent, preReleaseChannel = true)
                            ?: throw IOException("Update check failed")
                    } else {
                        fetchStableLatest(userAgent)
                            ?: fetchFromReleasesAtomFallback(userAgent, preReleaseChannel = false)
                            ?: throw IOException("Update check failed")
                    }
                }
            val release = parsed.toAppReleaseIfNewer(
                BuildConfig.VERSION_NAME,
                Build.SUPPORTED_ABIS.toList(),
                currentIsPrerelease = BuildConfig.IS_PRE_RELEASE,
            )
            dataManager.setLastUpdateCheck(System.currentTimeMillis())
            _latest.value = release
            return release
        }

        /** Reads `/releases` and chooses the newest release on the requested channel. */
        private fun fetchNewestRelease(
            userAgent: String,
            preReleaseChannel: Boolean,
        ): GitHubRelease? {
            val request =
                Request
                    .Builder()
                    .url(ALL_RELEASES_API)
                    .header("Accept", GITHUB_JSON)
                    .header("User-Agent", userAgent)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .build()
            val response = runCatching { client.newCall(request).execute() }.getOrNull() ?: return null
            if (!response.isSuccessful) {
                response.close()
                return null
            }
            val body = response.body.string()
            response.close()
            val releases = parseGitHubReleases(body).filter { it.isEligibleRelease(preReleaseChannel) }
            if (releases.isEmpty()) return null
            _allReleases.value = releases
            return releases.reduce { best, candidate ->
                val cmp = AppVersions.compare(candidate.tagName, best.tagName)
                when {
                    cmp > 0 -> candidate
                    // Same version: always prefer Stable over Pre-Release, else the newer beta suffix.
                    cmp == 0 && !candidate.prerelease && best.prerelease -> candidate
                    cmp == 0 && candidate.prerelease && best.prerelease &&
                        AppVersions.isNewer(candidate.tagName, best.tagName) -> candidate
                    else -> best
                }
            }
        }

        /** Reads `/releases/latest`, which GitHub only ever points at a stable release. */
        private fun fetchStableLatest(userAgent: String): GitHubRelease? {
            val request =
                Request
                    .Builder()
                    .url(STABLE_RELEASE_API)
                    .header("Accept", GITHUB_JSON)
                    .header("User-Agent", userAgent)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .build()
            val response = runCatching { client.newCall(request).execute() }.getOrNull() ?: return null
            if (!response.isSuccessful) {
                response.close()
                return null
            }
            val body = response.body.string()
            response.close()
            val release = runCatching { parseGitHubRelease(body) }.getOrNull() ?: return null
            // Guard against a stale cache or an unexpected response carrying a pre-release.
            if (release.prerelease || !release.isStableRelease()) return null
            _allReleases.value = listOf(release)
            return release
        }

        /**
         * Parses `releases.atom` on github.com when api.github.com is rate-limited (HTTP 403/429) on
         * shared mobile IPs, synthesizing direct GitHub APK download URLs for the device ABI.
         */
        private fun fetchFromReleasesAtomFallback(
            userAgent: String,
            preReleaseChannel: Boolean,
        ): GitHubRelease? {
            val atomRequest =
                Request
                    .Builder()
                    .url(RELEASES_ATOM_FEED)
                    .header("User-Agent", userAgent)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .build()
            val response = runCatching { client.newCall(atomRequest).execute() }.getOrNull() ?: return null
            if (!response.isSuccessful) {
                response.close()
                return null
            }
            val xml = response.body.string()
            response.close()

            val entryRegex = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
            val tagRegex = Regex("""releases/tag/([^"'<\s]+)""")
            val titleRegex = Regex("<title[^>]*>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            val updatedRegex = Regex("<updated>(.*?)</updated>")

            val candidates =
                entryRegex.findAll(xml).mapNotNull { match ->
                    val entryXml = match.groupValues[1]
                    val tag = tagRegex.find(entryXml)?.groupValues?.get(1)?.trim() ?: return@mapNotNull null
                    if (tag.equals("nightly", ignoreCase = true)) return@mapNotNull null
                    val title = titleRegex.find(entryXml)?.groupValues?.get(1).orEmpty()
                    val isPre =
                        title.contains("pre-release", ignoreCase = true) ||
                            title.contains("beta", ignoreCase = true) ||
                            tag.contains("beta", ignoreCase = true)
                    if (isPre != preReleaseChannel) return@mapNotNull null
                    val updated = updatedRegex.find(entryXml)?.groupValues?.get(1)?.trim()

                    val abis = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86", "universal")
                    val assets =
                        abis.map { abi ->
                            val filename = "FedoraTube-$abi-release.apk"
                            GitHubAsset(
                                name = filename,
                                downloadUrl = "$GITHUB_DOWNLOAD_BASE/$tag/$filename",
                                size = 0L,
                                digest = null,
                            )
                        }
                    GitHubRelease(
                        tagName = tag,
                        body = title.ifBlank { "FedoraTube $tag" },
                        htmlUrl = "$GITHUB_RELEASE_TAG_BASE/$tag",
                        publishedAt = updated,
                        prerelease = isPre,
                        draft = false,
                        assets = assets,
                    )
                }.toList()

            if (candidates.isEmpty()) return null
            _allReleases.value = candidates
            return candidates.reduce { best, candidate ->
                val cmp = AppVersions.compare(candidate.tagName, best.tagName)
                when {
                    cmp > 0 -> candidate
                    cmp == 0 && !candidate.prerelease && best.prerelease -> candidate
                    cmp == 0 && candidate.prerelease && best.prerelease &&
                        AppVersions.isNewer(candidate.tagName, best.tagName) -> candidate
                    else -> best
                }
            }
        }
    }
