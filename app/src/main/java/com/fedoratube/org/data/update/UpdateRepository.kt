package com.fedoratube.org.data.update

import android.os.Build
import com.fedoratube.org.BuildConfig
import com.fedoratube.org.data.local.LocalDataManager
import com.fedoratube.org.data.local.PlayerPreferences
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
private const val GITHUB_JSON = "application/vnd.github+json"

/** Where an automatic check may surface a release; each announces a version once. */
enum class UpdateAnnouncement { LAUNCH_PAGE, NOTIFICATION }

/** How the automatic checks space themselves out and which releases they may show. */
internal object UpdateSchedule {
    val COOLDOWN_MS: Long = TimeUnit.HOURS.toMillis(12)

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
        private val playerPreferences: PlayerPreferences,
    ) {
        private val mutex = Mutex()
        private val _latest = MutableStateFlow<AppRelease?>(null)
        private val _allReleases = MutableStateFlow<List<GitHubRelease>>(emptyList())

        /** The newest release found this process, or null when none is known or this build is current. */
        val latest: StateFlow<AppRelease?> = _latest.asStateFlow()

        /** All releases fetched from GitHub. */
        val allReleases: StateFlow<List<GitHubRelease>> = _allReleases.asStateFlow()

        /** Asks GitHub now. Throws when the request fails, so a check the user started can say so. */
        suspend fun fetch(forceBeta: Boolean? = null, forceChannelSwitch: Boolean = false): AppRelease? =
            mutex.withLock { fetchLocked(forceBeta = forceBeta, forceChannelSwitch = forceChannelSwitch) }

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

        private suspend fun fetchLocked(
            forceBeta: Boolean? = null,
            forceChannelSwitch: Boolean = false,
        ): AppRelease? {
            val includePrerelease = forceBeta ?: BuildConfig.IS_PRE_RELEASE
            val userAgent = "FedoraTube/${BuildConfig.VERSION_NAME}"
            val parsed =
                withContext(Dispatchers.IO) {
                    val allReleasesRequest =
                        Request
                            .Builder()
                            .url(ALL_RELEASES_API)
                            .header("Accept", GITHUB_JSON)
                            .header("User-Agent", userAgent)
                            .cacheControl(CacheControl.FORCE_NETWORK)
                            .build()
                    val allResponse = runCatching { client.newCall(allReleasesRequest).execute() }.getOrNull()
                    if (allResponse != null && allResponse.isSuccessful) {
                        val body = allResponse.body.string()
                        allResponse.close()
                        val allParsed = parseGitHubReleases(body)
                        val releases = allParsed.filter { it.isEligibleRelease(includePrerelease) }
                        if (releases.isNotEmpty()) {
                            _allReleases.value = releases
                            val newest =
                                releases.reduce { best, candidate ->
                                    val cmp = AppVersions.compare(candidate.tagName, best.tagName)
                                    when {
                                        cmp > 0 -> candidate
                                        // Same version: always prefer Stable over Pre-Release
                                        cmp == 0 && !candidate.prerelease && best.prerelease -> candidate
                                        else -> best
                                    }
                                }
                            return@withContext newest
                        }
                    } else {
                        allResponse?.close()
                    }

                    val request =
                        Request
                            .Builder()
                            .url(STABLE_RELEASE_API)
                            .header("Accept", GITHUB_JSON)
                            .header("User-Agent", userAgent)
                            .cacheControl(CacheControl.FORCE_NETWORK)
                            .build()
                    val response = runCatching { client.newCall(request).execute() }.getOrNull()
                    if (response != null && response.isSuccessful) {
                        val body = response.body.string()
                        response.close()
                        parseGitHubRelease(body)
                    } else {
                        val code = response?.code ?: "Unknown"
                        response?.close()
                        throw IOException("Update check failed: HTTP $code")
                    }
                }
            val release = parsed.toAppReleaseIfNewer(
                BuildConfig.VERSION_NAME,
                Build.SUPPORTED_ABIS.toList(),
                includeBeta = includePrerelease,
                forceChannelSwitch = forceChannelSwitch,
                currentIsPrerelease = BuildConfig.IS_PRE_RELEASE,
            )
            dataManager.setLastUpdateCheck(System.currentTimeMillis())
            _latest.value = release
            return release
        }
    }
