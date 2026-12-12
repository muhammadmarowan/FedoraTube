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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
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
private const val MAX_DOWNLOAD_ATTEMPTS = 3
private const val RETRY_DELAY_MS = 1500L
private const val TAG = "AppUpdateInstaller"

/**
 * Downloads a release APK directly with no WorkManager/FGS stall or 60s timeout cap, verifies its
 * SHA-256 and package identity, and installs it through a platform PackageInstaller session with
 * an automatic FileProvider ACTION_VIEW fallback.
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
            baseOkHttpClient
                .newBuilder()
                .cache(null)
                .callTimeout(0, TimeUnit.SECONDS) // Never abort large APK downloads at 60s
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .build()
        }

        fun download(release: AppRelease) {
            val apk = release.apk ?: return
            val version = release.version
            val cacheKey = release.channelKey
            // Cancel any legacy WorkManager job or previous in-flight download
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
                        val actualSha = downloadWithRetry(apk.url, version, cacheKey, apk.sizeBytes, part)

                        setVersionState(cacheKey, UpdateDownload.Verifying)
                        val expectedSha = apk.sha256?.takeIf { it.isNotBlank() }
                        if (expectedSha != null && !expectedSha.equals(actualSha, ignoreCase = true)) {
                            Log.w(TAG, "SHA-256 mismatch for v$version: expected=$expectedSha actual=$actualSha")
                            part.delete()
                            cancelProgressNotification()
                            setVersionState(cacheKey, UpdateDownload.Failed(UpdateFailure.CHECKSUM))
                            return@launch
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
                        Log.w(TAG, "Update download failed for v$version", e)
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
                        Log.w(TAG, "Unexpected update download error for v$version", e)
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

                // Fallback: hand APK directly to Android's package installer activity via FileProvider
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

        private suspend fun downloadWithRetry(
            url: String,
            version: String,
            cacheKey: String,
            expectedSizeBytes: Long,
            target: File,
        ): String {
            var lastError: IOException? = null
            for (attempt in 1..MAX_DOWNLOAD_ATTEMPTS) {
                try {
                    return downloadOnce(url, version, cacheKey, expectedSizeBytes, target)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    lastError = e
                    Log.w(TAG, "Download attempt $attempt/$MAX_DOWNLOAD_ATTEMPTS failed: ${e.message}")
                    target.delete()
                    if (attempt < MAX_DOWNLOAD_ATTEMPTS) {
                        delay(RETRY_DELAY_MS * attempt)
                    }
                }
            }
            throw lastError ?: IOException("Update download failed")
        }

        private suspend fun downloadOnce(
            url: String,
            version: String,
            cacheKey: String,
            expectedSizeBytes: Long,
            target: File,
        ): String =
            withContext(Dispatchers.IO) {
                target.parentFile?.mkdirs()
                if (target.exists()) target.delete()

                val request =
                    Request
                        .Builder()
                        .url(url)
                        .header("User-Agent", "FedoraTube/${BuildConfig.VERSION_NAME}")
                        .header("Accept", "application/octet-stream, */*")
                        .build()

                val digest = MessageDigest.getInstance("SHA-256")
                downloadClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code} downloading update")
                    }
                    val body = response.body
                    val total =
                        body.contentLength().takeIf { it > 0L }
                            ?: expectedSizeBytes.takeIf { it > 0L }

                    var read = 0L
                    var reportedAt = 0L
                    var lastNotifiedPercent = -1
                    setVersionState(cacheKey, UpdateDownload.Running(if (total != null) 0f else null))

                    body.byteStream().use { input ->
                        target.outputStream().use { output ->
                            val buffer = ByteArray(BUFFER_SIZE)
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                digest.update(buffer, 0, count)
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
                }
                setVersionState(cacheKey, UpdateDownload.Running(1f))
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
