package com.fedoratube.org.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.work.WorkManager
import com.fedoratube.org.BuildConfig
import com.fedoratube.org.MainActivity
import com.fedoratube.org.R
import com.fedoratube.org.data.local.BackupRepository
import com.fedoratube.org.data.update.AppRelease
import com.fedoratube.org.data.update.UpdateDownload
import com.fedoratube.org.data.update.UpdateFailure
import com.fedoratube.org.network.AppProxyManager
import com.fedoratube.org.notification.NotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val WORK_NAME = "app_update_download"
private const val INSTALL_REQUEST = 7301
private const val PROGRESS_NOTIFICATION_ID = 9998
private const val READY_NOTIFICATION_ID = 9999
private const val BUFFER_SIZE = 64 * 1024
private const val PROGRESS_INTERVAL_MS = 120L
private const val PERCENT = 100
private const val MAX_OKHTTP_ATTEMPTS = 2
private const val MAX_URLCONN_ATTEMPTS = 2
private const val MAX_REDIRECT_HOPS = 8
private const val RETRY_DELAY_MS = 1200L
private const val TAG = "AppUpdateInstaller"

/**
 * Downloads a release APK using a dedicated HTTP/1.1 streaming OkHttp client (immune to HTTP/2
 * stream resets on GitHub/Azure release CDNs and without the 60s callTimeout cap), supports
 * Range-based resume on transient mobile drops, and automatically falls back to Android's native
 * HttpURLConnection if OkHttp encounters a network/TLS error.
 */
@Singleton
class AppUpdateInstaller
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val baseOkHttpClient: OkHttpClient,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val downloadStates = MutableStateFlow<Map<String, UpdateDownload>>(emptyMap())
        private var activeJob: Job? = null
        private var activeVersion: String? = null

        private val _installFailed = MutableStateFlow(false)

        /** True once the installer reported a failure, until the next install attempt. */
        val installFailed: StateFlow<Boolean> = _installFailed.asStateFlow()

        val isAvailable: Boolean = true

        private val downloadClient: OkHttpClient by lazy {
            // Dedicated HTTP/1.1 client with its own clean pool and zero total callTimeout cap
            AppProxyManager.buildLive(
                OkHttpClient
                    .Builder()
                    .protocols(listOf(Protocol.HTTP_1_1))
                    .connectionPool(ConnectionPool(2, 1, TimeUnit.MINUTES))
                    .cache(null)
                    .callTimeout(0, TimeUnit.SECONDS)
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(90, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .retryOnConnectionFailure(true),
            )
        }

        fun download(release: AppRelease) {
            val apk = release.apk ?: return
            val version = release.version
            val cacheKey = release.channelKey
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
            activeJob?.cancel()
            activeVersion = cacheKey
            _installFailed.value = false

            UpdateFiles.clean(context, keepVersion = null)
            setVersionState(cacheKey, UpdateDownload.Running(null))
            postProgressNotification(version, null)

            activeJob =
                scope.launch {
                    val part = UpdateFiles.partFile(context, cacheKey)
                    val apkFile = UpdateFiles.apkFile(context, cacheKey)
                    try {
                        downloadWithFallbackAndResume(apk.url, version, cacheKey, apk.sizeBytes, part)

                        setVersionState(cacheKey, UpdateDownload.Verifying)
                        val expectedSha = apk.sha256?.takeIf { it.isNotBlank() }
                        if (expectedSha != null) {
                            val actualSha = computeSha256(part)
                            if (!expectedSha.equals(actualSha, ignoreCase = true)) {
                                Log.w(TAG, "SHA-256 mismatch for v$version: expected=$expectedSha actual=$actualSha")
                                part.delete()
                                cancelProgressNotification()
                                setVersionState(cacheKey, UpdateDownload.Failed(UpdateFailure.CHECKSUM))
                                return@launch
                            }
                        }

                        if (!moveIntoPlace(part, apkFile)) {
                            Log.w(TAG, "Failed to move downloaded APK into place for v$version")
                            part.delete()
                            apkFile.delete()
                            cancelProgressNotification()
                            setVersionState(cacheKey, UpdateDownload.Failed(UpdateFailure.STORAGE))
                            return@launch
                        }

                        if (!isValidAppPackage(apkFile)) {
                            Log.w(TAG, "Downloaded APK failed package verification for v$version")
                            apkFile.delete()
                            cancelProgressNotification()
                            setVersionState(cacheKey, UpdateDownload.Failed(UpdateFailure.PACKAGE))
                            return@launch
                        }

                        stagePublicCopyAndBackup(apkFile, version)
                        cancelProgressNotification()
                        notifyReady(version)
                        setVersionState(cacheKey, UpdateDownload.Ready)
                    } catch (e: CancellationException) {
                        part.delete()
                        cancelProgressNotification()
                        setVersionState(cacheKey, UpdateDownload.Idle)
                        throw e
                    } catch (e: IOException) {
                        Log.w(TAG, "Update download failed for v$version: ${e.javaClass.simpleName}: ${e.message}", e)
                        part.delete()
                        cancelProgressNotification()
                        val failure =
                            if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
                                UpdateFailure.STORAGE
                            } else {
                                UpdateFailure.NETWORK
                            }
                        setVersionState(cacheKey, UpdateDownload.Failed(failure))
                    } catch (e: Exception) {
                        Log.w(TAG, "Unexpected update download error for v$version: ${e.javaClass.simpleName}: ${e.message}", e)
                        part.delete()
                        cancelProgressNotification()
                        setVersionState(cacheKey, UpdateDownload.Failed(UpdateFailure.NETWORK))
                    }
                }
        }

        fun cancel() {
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
            activeJob?.cancel()
            activeJob = null
            activeVersion?.let { version ->
                UpdateFiles.partFile(context, version).delete()
                setVersionState(version, UpdateDownload.Idle)
            }
            activeVersion = null
            cancelProgressNotification()
        }

        fun state(version: String): Flow<UpdateDownload> =
            downloadStates.map { map ->
                map[version] ?: if (UpdateFiles.apkFile(context, version).exists()) {
                    UpdateDownload.Ready
                } else {
                    UpdateDownload.Idle
                }
            }

        fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

        fun installPermissionIntent(): Intent =
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

        /**
         * Hands the verified APK to the system installer; falls back to ACTION_VIEW via FileProvider
         * if PackageInstaller session creation/commit fails on restricted OEM ROMs.
         */
        suspend fun install(version: String): Boolean =
            withContext(Dispatchers.IO) {
                val apk = UpdateFiles.apkFile(context, version)
                if (!apk.exists() || apk.length() <= 0L) return@withContext false
                _installFailed.value = false
                val sessionStarted =
                    runCatching {
                        val installer = context.packageManager.packageInstaller
                        val params =
                            PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                                setAppPackageName(context.packageName)
                                setSize(apk.length())
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                                }
                            }
                        val sessionId = installer.createSession(params)
                        installer.openSession(sessionId).use { session ->
                            session.openWrite(apk.name, 0, apk.length()).use { output ->
                                apk.inputStream().use { it.copyTo(output) }
                                session.fsync(output)
                            }
                            val callback =
                                PendingIntent.getBroadcast(
                                    context,
                                    INSTALL_REQUEST,
                                    Intent(context, UpdateInstallReceiver::class.java),
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                                )
                            session.commit(callback.intentSender)
                        }
                        true
                    }.getOrElse { error ->
                        Log.w(TAG, "PackageInstaller session failed, falling back to ACTION_VIEW", error)
                        false
                    }

                if (sessionStarted) return@withContext true

                runCatching {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
                    val intent =
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    context.startActivity(intent)
                    true
                }.getOrElse { fallbackError ->
                    Log.w(TAG, "Fallback ACTION_VIEW install also failed", fallbackError)
                    _installFailed.value = true
                    false
                }
            }

        /** Forgets downloads for anything but [keepVersion], e.g. once an update has been installed. */
        fun clean(keepVersion: String?) = UpdateFiles.clean(context, keepVersion)

        internal fun reportInstallFailure() {
            _installFailed.value = true
        }

        private suspend fun downloadWithFallbackAndResume(
            url: String,
            version: String,
            cacheKey: String,
            expectedSizeBytes: Long,
            target: File,
        ) {
            target.parentFile?.mkdirs()
            if (target.exists()) target.delete()

            var lastError: IOException? = null
            // Phase 1: Dedicated HTTP/1.1 OkHttp with Range resume
            for (attempt in 1..MAX_OKHTTP_ATTEMPTS) {
                try {
                    downloadViaOkHttp(url, version, cacheKey, expectedSizeBytes, target)
                    return
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    lastError = e
                    Log.w(TAG, "OkHttp attempt $attempt/$MAX_OKHTTP_ATTEMPTS failed: ${e.message}")
                    if (attempt < MAX_OKHTTP_ATTEMPTS) delay(RETRY_DELAY_MS)
                }
            }

            // Phase 2: Native Android HttpURLConnection fallback with manual redirect & Range resume
            for (attempt in 1..MAX_URLCONN_ATTEMPTS) {
                try {
                    downloadViaUrlConnection(url, version, cacheKey, expectedSizeBytes, target)
                    return
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    lastError = e
                    Log.w(TAG, "HttpURLConnection fallback $attempt/$MAX_URLCONN_ATTEMPTS failed: ${e.message}")
                    // On final fallback retry, clear partial file in case server rejected Range
                    if (attempt == 1 && target.exists()) target.delete()
                    if (attempt < MAX_URLCONN_ATTEMPTS) delay(RETRY_DELAY_MS)
                }
            }

            throw lastError ?: IOException("Update download failed across all transports")
        }

        private suspend fun downloadViaOkHttp(
            url: String,
            version: String,
            cacheKey: String,
            expectedSizeBytes: Long,
            target: File,
        ) = withContext(Dispatchers.IO) {
            val existingBytes = target.takeIf { it.exists() }?.length() ?: 0L
            val requestBuilder =
                Request
                    .Builder()
                    .url(url)
                    .header("User-Agent", "FedoraTube/${BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/octet-stream, */*")
                    .header("Accept-Encoding", "identity")
            if (existingBytes > 0L) {
                requestBuilder.header("Range", "bytes=$existingBytes-")
            }

            downloadClient.newCall(requestBuilder.build()).execute().use { response ->
                val isPartial = response.code == 206 && existingBytes > 0L
                if (!response.isSuccessful && response.code != 206) {
                    if (response.code == 416 && target.exists()) {
                        target.delete()
                    }
                    throw IOException("HTTP ${response.code} downloading update")
                }

                val resumeOffset = if (isPartial) existingBytes else 0L
                if (!isPartial && target.exists()) target.delete()

                val body = response.body
                val contentLength = body.contentLength().takeIf { it > 0L }
                val total =
                    contentLength?.let { it + resumeOffset }
                        ?: expectedSizeBytes.takeIf { it > 0L }

                var read = resumeOffset
                var reportedAt = 0L
                var lastNotifiedPercent = -1
                setVersionState(cacheKey, UpdateDownload.Running(total?.let { (read.toFloat() / it).coerceIn(0f, 1f) }))

                body.byteStream().use { input ->
                    FileOutputStream(target, isPartial).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            read += count

                            val now = System.currentTimeMillis()
                            if (now - reportedAt >= PROGRESS_INTERVAL_MS) {
                                reportedAt = now
                                val progress = total?.let { (read.toFloat() / it).coerceIn(0f, 1f) }
                                setVersionState(cacheKey, UpdateDownload.Running(progress))
                                val pct = progress?.let { (it * PERCENT).toInt() } ?: -1
                                if (pct != lastNotifiedPercent) {
                                    lastNotifiedPercent = pct
                                    postProgressNotification(version, progress)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                if (read <= 0L) throw IOException("Downloaded 0 bytes")
                if (expectedSizeBytes > 0L && target.length() < expectedSizeBytes) {
                    throw IOException("Incomplete download: got ${target.length()} of $expectedSizeBytes bytes")
                }
            }
            setVersionState(cacheKey, UpdateDownload.Running(1f))
        }

        private suspend fun downloadViaUrlConnection(
            initialUrl: String,
            version: String,
            cacheKey: String,
            expectedSizeBytes: Long,
            target: File,
        ) = withContext(Dispatchers.IO) {
            val existingBytes = target.takeIf { it.exists() }?.length() ?: 0L
            var currentUrl = initialUrl
            var connection: HttpURLConnection? = null

            try {
                var hops = 0
                while (hops < MAX_REDIRECT_HOPS) {
                    ensureActive()
                    val proxy = AppProxyManager.currentProxy()
                    val urlObj = URL(currentUrl)
                    val conn =
                        (if (proxy != null) urlObj.openConnection(proxy) else urlObj.openConnection()) as HttpURLConnection
                    conn.instanceFollowRedirects = false
                    conn.connectTimeout = 30_000
                    conn.readTimeout = 90_000
                    conn.setRequestProperty("User-Agent", "FedoraTube/${BuildConfig.VERSION_NAME}")
                    conn.setRequestProperty("Accept", "application/octet-stream, */*")
                    conn.setRequestProperty("Accept-Encoding", "identity")
                    if (existingBytes > 0L) {
                        conn.setRequestProperty("Range", "bytes=$existingBytes-")
                    }

                    val code = conn.responseCode
                    if (code in setOf(301, 302, 303, 307, 308)) {
                        val location = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (location.isNullOrBlank()) throw IOException("Redirect without Location header")
                        currentUrl = URL(urlObj, location).toString()
                        hops++
                        continue
                    }
                    connection = conn
                    break
                }

                val conn = connection ?: throw IOException("Too many redirects downloading update")
                val code = conn.responseCode
                val isPartial = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
                if (code !in 200..299) {
                    if (code == 416 && target.exists()) target.delete()
                    throw IOException("HTTP $code downloading update (fallback)")
                }

                val resumeOffset = if (isPartial) existingBytes else 0L
                if (!isPartial && target.exists()) target.delete()

                val contentLength = conn.contentLengthLong.takeIf { it > 0L }
                val total =
                    contentLength?.let { it + resumeOffset }
                        ?: expectedSizeBytes.takeIf { it > 0L }

                var read = resumeOffset
                var reportedAt = 0L
                var lastNotifiedPercent = -1
                setVersionState(cacheKey, UpdateDownload.Running(total?.let { (read.toFloat() / it).coerceIn(0f, 1f) }))

                conn.inputStream.use { input ->
                    FileOutputStream(target, isPartial).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            read += count

                            val now = System.currentTimeMillis()
                            if (now - reportedAt >= PROGRESS_INTERVAL_MS) {
                                reportedAt = now
                                val progress = total?.let { (read.toFloat() / it).coerceIn(0f, 1f) }
                                setVersionState(cacheKey, UpdateDownload.Running(progress))
                                val pct = progress?.let { (it * PERCENT).toInt() } ?: -1
                                if (pct != lastNotifiedPercent) {
                                    lastNotifiedPercent = pct
                                    postProgressNotification(version, progress)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                if (read <= 0L) throw IOException("Downloaded 0 bytes (fallback)")
                if (expectedSizeBytes > 0L && target.length() < expectedSizeBytes) {
                    throw IOException("Incomplete fallback download: got ${target.length()} of $expectedSizeBytes bytes")
                }
                setVersionState(cacheKey, UpdateDownload.Running(1f))
            } finally {
                connection?.disconnect()
            }
        }

        private suspend fun computeSha256(file: File): String =
            withContext(Dispatchers.IO) {
                val digest = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { input ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        digest.update(buffer, 0, count)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }

        private fun moveIntoPlace(
            part: File,
            apkFile: File,
        ): Boolean {
            apkFile.parentFile?.mkdirs()
            if (apkFile.exists()) apkFile.delete()
            if (part.renameTo(apkFile)) return true
            return runCatching {
                part.copyTo(apkFile, overwrite = true)
                part.delete()
                apkFile.exists() && apkFile.length() > 0L
            }.getOrDefault(false)
        }

        private fun isValidAppPackage(apk: File): Boolean {
            val info =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageArchiveInfo(
                        apk.path,
                        PackageManager.PackageInfoFlags.of(0L),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageArchiveInfo(apk.path, 0)
                }
            return info?.packageName == context.packageName
        }

        private suspend fun stagePublicCopyAndBackup(
            apkFile: File,
            version: String,
        ) {
            try {
                val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FedoraTube")
                val fallbackDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "FedoraTube")
                val targetDir = if (publicDir.mkdirs() || publicDir.isDirectory) publicDir else fallbackDir
                targetDir.mkdirs()

                val targetApk = File(targetDir, "FedoraTube-v$version.apk")
                apkFile.copyTo(targetApk, overwrite = true)

                val backupFile = File(targetDir, "FedoraTube_MasterBackup.zip")
                val backupRepo = BackupRepository(context)
                backupRepo.exportMasterBackupToFile(backupFile)

                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetApk.absolutePath, backupFile.absolutePath),
                    null,
                    null,
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to stage APK or master backup to Downloads", e)
            }
        }

        private fun setVersionState(
            version: String,
            state: UpdateDownload,
        ) {
            downloadStates.update { it + (version to state) }
        }

        private fun postProgressNotification(
            version: String,
            progress: Float?,
        ) {
            runCatching {
                val notification =
                    NotificationCompat
                        .Builder(context, NotificationHelper.CHANNEL_UPDATES)
                        .setSmallIcon(R.drawable.ic_notification_logo)
                        .setContentTitle(context.getString(R.string.update_downloading_notification, version))
                        .setProgress(PERCENT, ((progress ?: 0f) * PERCENT).toInt(), progress == null)
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .build()
                NotificationManagerCompat.from(context).notify(PROGRESS_NOTIFICATION_ID, notification)
            }
        }

        private fun cancelProgressNotification() {
            runCatching { NotificationManagerCompat.from(context).cancel(PROGRESS_NOTIFICATION_ID) }
        }

        private fun notifyReady(version: String) {
            runCatching {
                val open =
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        .putExtra(NotificationHelper.EXTRA_OPEN_UPDATE, true)
                val notification =
                    NotificationCompat
                        .Builder(context, NotificationHelper.CHANNEL_UPDATES)
                        .setSmallIcon(R.drawable.ic_notification_logo)
                        .setContentTitle(context.getString(R.string.update_ready_notification, version))
                        .setContentText(context.getString(R.string.update_ready_notification_text))
                        .setContentIntent(
                            PendingIntent.getActivity(
                                context,
                                0,
                                open,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                            ),
                        ).setAutoCancel(true)
                        .build()
                NotificationManagerCompat.from(context).notify(READY_NOTIFICATION_ID, notification)
            }
        }
    }
