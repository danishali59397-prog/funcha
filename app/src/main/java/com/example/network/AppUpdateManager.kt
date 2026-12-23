package com.example.network

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

/**
 * Lightweight self-update checker & APK downloader for FunChat.
 * Uses Firebase RTDB REST endpoint with short timeouts and silent offline handling.
 */
object AppUpdateManager {
    const val UPDATE_ENDPOINT_URL: String =
        "https://funchat-live-7f007-default-rtdb.asia-southeast1.firebasedatabase.app/app_updates/funchat.json"

    private const val UPDATES_SUBDIR = "updates"
    private const val APK_FILE_NAME = "funchat-update.apk"
    private const val TEMP_APK_FILE_NAME = "funchat-update.apk.part"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val MIN_VALID_APK_BYTES = 1024L

    private val checkClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun updatesDir(context: Context): File {
        return File(context.cacheDir, UPDATES_SUBDIR)
    }

    fun downloadedApkFile(context: Context): File {
        return File(updatesDir(context), APK_FILE_NAME)
    }

    /**
     * Deletes any old downloaded APK or partial temp files from cacheDir/updates/.
     * Safe to run on app startup on Dispatchers.IO.
     */
    suspend fun cleanupOldUpdates(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val dir = updatesDir(context)
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        file.delete()
                    }
                }
            }
        }
    }

    /**
     * Checks the Firebase RTDB update manifest with a typed result for manual UI checks.
     */
    suspend fun checkForUpdateResult(currentVersionCode: Int): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(UPDATE_ENDPOINT_URL)
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-cache")
                    .get()
                    .build()

                checkClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use UpdateCheckResult.Failed
                    val bodyText = response.body?.string()?.trim().orEmpty()
                    if (bodyText.isEmpty() || bodyText == "null") return@use UpdateCheckResult.UpToDate

                    val json = JSONObject(bodyText)
                    val versionCode = json.optInt("versionCode", -1)
                    val versionName = json.optString("versionName", "").trim()
                    val apkUrl = json.optString("apkUrl", "").trim()
                    val changelog = json.optString("changelog", "").trim()
                        .ifEmpty { "Bug fixes and performance improvements." }

                    if (versionCode <= 0 || versionName.isEmpty() || !apkUrl.startsWith("https://", ignoreCase = true)) {
                        return@use UpdateCheckResult.Failed
                    }

                    if (versionCode > currentVersionCode) {
                        UpdateCheckResult.UpdateAvailable(
                            AppUpdateInfo(
                                versionCode = versionCode,
                                versionName = versionName,
                                apkUrl = apkUrl,
                                changelog = changelog
                            )
                        )
                    } else {
                        UpdateCheckResult.UpToDate
                    }
                }
            } catch (_: Exception) {
                UpdateCheckResult.Failed
            }
        }

    /**
     * Returns remote update info only when remote.versionCode > currentVersionCode.
     * Silently returns null when offline or invalid.
     */
    suspend fun checkForNewerVersion(currentVersionCode: Int): AppUpdateInfo? {
        return (checkForUpdateResult(currentVersionCode) as? UpdateCheckResult.UpdateAvailable)?.info
    }

    /**
     * Downloads the APK over HTTPS into cacheDir/updates/funchat-update.apk on Dispatchers.IO.
     * Calls [onProgress] with 0f..1f for determinate downloads or null when size is unknown.
     */
    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (Float?) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val trimmedUrl = apkUrl.trim()
        if (!trimmedUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Update link must use HTTPS."))
        }

        val dir = updatesDir(context)
        if (!dir.exists() && !dir.mkdirs()) {
            return@withContext Result.failure(IllegalStateException("Unable to create update cache folder."))
        }
        val partFile = File(dir, TEMP_APK_FILE_NAME)
        val targetFile = File(dir, APK_FILE_NAME)
        if (partFile.exists()) partFile.delete()

        val result = runCatching {
            val request = Request.Builder()
                .url(trimmedUrl)
                .get()
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed (HTTP ${response.code}).")
                }
                val finalUrl = response.request.url
                if (!finalUrl.isHttps) {
                    error("Insecure redirect blocked.")
                }
                val body = response.body ?: error("Empty update response.")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastReportedPercent = -1
                var lastReportMs = 0L

                if (totalBytes <= 0L) {
                    onProgress(null)
                } else {
                    onProgress(0f)
                }

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            if (totalBytes > 0L) {
                                val fraction = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                val percent = (fraction * 100f).toInt()
                                val now = System.currentTimeMillis()
                                if (percent != lastReportedPercent && (now - lastReportMs >= 50L || percent == 100)) {
                                    lastReportedPercent = percent
                                    lastReportMs = now
                                    onProgress(fraction)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (downloadedBytes < MIN_VALID_APK_BYTES) {
                    error("Downloaded update file is incomplete.")
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            onProgress(1f)
            targetFile
        }

        if (result.isFailure && partFile.exists()) {
            partFile.delete()
        }
        result
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    /**
     * Builds the system Settings intent to allow installing unknown apps for this package on Android 8+.
     */
    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = "package:${context.packageName}".toUri()
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    /**
     * Launches the Android package installer for the downloaded APK via FileProvider.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || apkFile.length() < MIN_VALID_APK_BYTES) return false
        return try {
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
