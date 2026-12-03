package com.professor360.app.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.professor360.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class AppVersionManifest(
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val apkUrl: String = "",
    val notes: String = "",
    val mandatory: Boolean = false
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : AppUpdateUiState
    data class Available(val manifest: AppVersionManifest) : AppUpdateUiState
    data class Downloading(val progressPercent: Int, val downloadedMb: String, val totalMb: String) : AppUpdateUiState
    data class NeedsInstallPermission(val manifest: AppVersionManifest) : AppUpdateUiState
    data class Error(val message: String, val manifest: AppVersionManifest? = null) : AppUpdateUiState
}

object AppUpdateChecker {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun parseManifest(raw: String): AppVersionManifest =
        json.decodeFromString<AppVersionManifest>(raw)

    fun isRemoteNewer(
        remote: AppVersionManifest,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): Boolean = remote.versionCode > currentVersionCode && remote.apkUrl.isNotBlank()

    suspend fun fetchLatestManifest(
        manifestUrl: String = BuildConfig.GITHUB_UPDATE_VERSION_URL
    ): AppVersionManifest = withContext(Dispatchers.IO) {
        val bustedUrl = "$manifestUrl?t=${System.currentTimeMillis()}"
        val request = Request.Builder()
            .url(bustedUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Update check failed (HTTP ${response.code})")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) error("Empty update manifest")
            parseManifest(body)
        }
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (percent: Int, downloadedMb: String, totalMb: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, "Professor360-update.apk")
        val tempFile = File(updatesDir, "Professor360-update.apk.part")

        val request = Request.Builder()
            .url(apkUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Download failed (HTTP ${response.code})")
            }
            val body = response.body ?: error("Empty APK response")
            val totalBytes = body.contentLength()
            val totalMb = if (totalBytes > 0) formatMb(totalBytes) else "?"

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
                        if (pct != lastPercent) {
                            lastPercent = pct
                            onProgress(pct, formatMb(downloaded), totalMb)
                        }
                    }
                    output.flush()
                }
            }
        }

        if (!tempFile.exists() || tempFile.length() < 1_000_000L) {
            tempFile.delete()
            error("Downloaded APK appears incomplete.")
        }
        val header = ByteArray(2)
        tempFile.inputStream().use { it.read(header) }
        if (header[0] != 'P'.code.toByte() || header[1] != 'K'.code.toByte()) {
            tempFile.delete()
            error("Downloaded file is not a valid APK package.")
        }
        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        targetFile
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    private fun formatMb(bytes: Long): String =
        String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
