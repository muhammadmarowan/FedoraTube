package com.fedoratube.org.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import com.fedoratube.org.MainActivity
import com.fedoratube.org.R
import com.fedoratube.org.data.local.BackupRepository
import com.fedoratube.org.data.update.UpdateEntryPoint
import com.fedoratube.org.data.update.UpdateFailure
import com.fedoratube.org.notification.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest

private const val PROGRESS_NOTIFICATION_ID = 9998
private const val READY_NOTIFICATION_ID = 9999
private const val BUFFER_SIZE = 64 * 1024
private const val PROGRESS_STEP = 0.01f
private const val PROGRESS_INTERVAL_MS = 250L
private const val PERCENT = 100

/**
 * Downloads one release APK in the foreground, hashing it as it arrives. The file is kept only if
 * its SHA-256 matches the digest GitHub published and it is a Flow package; anything else is
 * deleted and reported as a failure.
 */
class UpdateDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    private val version = inputData.getString(KEY_VERSION).orEmpty()

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(null)

    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            val url = inputData.getString(KEY_URL) ?: return@withContext fail(UpdateFailure.NETWORK)
            val expectedSha = inputData.getString(KEY_SHA256)?.takeIf { it.isNotBlank() }
            runCatching { setForeground(foregroundInfo(null)) }
            val part = UpdateFiles.partFile(applicationContext, version)
            try {
                val actualSha = download(url, part)
                setProgress(workDataOf(KEY_PHASE to PHASE_VERIFY))
                if (expectedSha != null &&
                    !expectedSha.equals(actualSha, ignoreCase = true)
                ) {
                    return@withContext fail(UpdateFailure.CHECKSUM, part)
                }
                val apkFile = UpdateFiles.apkFile(applicationContext, version)
                if (apkFile.exists()) apkFile.delete()
                val moved = part.renameTo(apkFile) || runCatching { part.copyTo(apkFile, overwrite = true); part.delete(); apkFile.exists() }.getOrDefault(false)
                if (!moved) return@withContext fail(UpdateFailure.STORAGE, part)
                if (!isFlowPackage(apkFile)) return@withContext fail(UpdateFailure.PACKAGE, apkFile)

                // Copy to public Downloads and create master backup for seamless downgrade/restore
                try {
                    val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "FedoraTube")
                    val fallbackDir = File(applicationContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "FedoraTube")
                    val targetDir = if (publicDir.mkdirs() || publicDir.isDirectory) publicDir else fallbackDir
                    targetDir.mkdirs()

                    val targetApk = File(targetDir, "FedoraTube-v$version.apk")
                    apkFile.copyTo(targetApk, overwrite = true)

                    val backupFile = File(targetDir, "FedoraTube_MasterBackup.zip")
                    val backupRepo = BackupRepository(applicationContext)
                    backupRepo.exportMasterBackupToFile(backupFile)

                    MediaScannerConnection.scanFile(
                        applicationContext,
                        arrayOf(targetApk.absolutePath, backupFile.absolutePath),
                        null,
                        null,
                    )
                } catch (e: Exception) {
                    Log.w("UpdateDownloadWorker", "Failed to stage APK or master backup to Downloads", e)
                }

                notifyReady()
                Result.success()
            } catch (e: IOException) {
                fail(if (e.message?.contains("ENOSPC") == true) UpdateFailure.STORAGE else UpdateFailure.NETWORK, part)
            }
        }

    private suspend fun download(
        url: String,
        target: File,
    ): String {
        val client =
            EntryPointAccessors
                .fromApplication(applicationContext, UpdateEntryPoint::class.java)
                .okHttpClient()
                .newBuilder()
                .cache(null)
                .callTimeout(0, java.util.concurrent.TimeUnit.SECONDS)
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        val digest = MessageDigest.getInstance("SHA-256")
        val request =
            Request
                .Builder()
                .url(url)
                .header("User-Agent", "FedoraTube/${com.fedoratube.org.BuildConfig.VERSION_NAME}")
                .header("Accept", "application/octet-stream, */*")
                .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val total = response.body.contentLength().takeIf { it > 0 }
            var read = 0L
            var reported = -1f
            var reportedAt = 0L
            response.body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        read += count
                        val progress = total?.let { read.toFloat() / it }
                        val now = System.currentTimeMillis()
                        if (progress != null && progress - reported >= PROGRESS_STEP && now - reportedAt >= PROGRESS_INTERVAL_MS) {
                            reported = progress
                            reportedAt = now
                            setProgress(workDataOf(KEY_PHASE to PHASE_DOWNLOAD, KEY_PROGRESS to progress))
                            runCatching { setForeground(foregroundInfo(progress)) }
                        }
                    }
                }
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isFlowPackage(apk: File): Boolean =
        applicationContext.packageManager.getPackageArchiveInfo(apk.path, 0)?.packageName == applicationContext.packageName

    private fun fail(
        reason: UpdateFailure,
        part: File? = null,
    ): Result {
        part?.delete()
        return Result.failure(workDataOf(KEY_FAILURE to reason.name))
    }

    private fun foregroundInfo(progress: Float?): ForegroundInfo {
        val notification =
            NotificationCompat
                .Builder(applicationContext, NotificationHelper.CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle(applicationContext.getString(R.string.update_downloading_notification, version))
                .setProgress(PERCENT, ((progress ?: 0f) * PERCENT).toInt(), progress == null)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(
                    0,
                    applicationContext.getString(R.string.cancel),
                    WorkManager.getInstance(applicationContext).createCancelPendingIntent(id),
                ).build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(PROGRESS_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(PROGRESS_NOTIFICATION_ID, notification)
        }
    }

    private fun notifyReady() {
        val open =
            Intent(applicationContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(NotificationHelper.EXTRA_OPEN_UPDATE, true)
        val notification =
            NotificationCompat
                .Builder(applicationContext, NotificationHelper.CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle(applicationContext.getString(R.string.update_ready_notification, version))
                .setContentText(applicationContext.getString(R.string.update_ready_notification_text))
                .setContentIntent(
                    PendingIntent.getActivity(
                        applicationContext,
                        0,
                        open,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                ).setAutoCancel(true)
                .build()
        runCatching { NotificationManagerCompat.from(applicationContext).notify(READY_NOTIFICATION_ID, notification) }
    }

    companion object {
        const val KEY_URL = "url"
        const val KEY_SHA256 = "sha256"
        const val KEY_VERSION = "version"
        const val KEY_PHASE = "phase"
        const val KEY_PROGRESS = "progress"
        const val KEY_FAILURE = "failure"
        const val PHASE_DOWNLOAD = "download"
        const val PHASE_VERIFY = "verify"
    }
}

/** Where downloaded updates live: one directory in the cache, one file per version. */
internal object UpdateFiles {
    private const val DIRECTORY = "updates"

    private fun directory(context: Context) = File(context.cacheDir, DIRECTORY).apply { mkdirs() }

    fun apkFile(
        context: Context,
        version: String,
    ) = File(directory(context), "flow-$version.apk")

    fun partFile(
        context: Context,
        version: String,
    ) = File(directory(context), "flow-$version.apk.part")

    /** Deletes every downloaded update except [keepVersion]'s. */
    fun clean(
        context: Context,
        keepVersion: String?,
    ) {
        val keep = keepVersion?.let { apkFile(context, it).name }
        directory(context).listFiles()?.filter { it.name != keep }?.forEach { it.delete() }
    }
}
