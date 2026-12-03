package com.professor360.app.core.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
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
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class AppVersionManifest(
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val packageName: String = "com.professor360.app",
    val apkUrl: String = "",
    val sha256: String = "",
    val fileSize: Long = 0L,
    val releaseDate: String = "",
    val releaseNotes: String = "",
    val notes: String = "",
    val mandatory: Boolean = false
) {
    val effectiveNotes: String
        get() = releaseNotes.ifBlank { notes }
}

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : AppUpdateUiState
    data class Available(val manifest: AppVersionManifest, val showDialog: Boolean = true) : AppUpdateUiState
    data class Downloading(val manifest: AppVersionManifest, val progressPercent: Int, val downloadedMb: String, val totalMb: String) : AppUpdateUiState
    data class Verifying(val manifest: AppVersionManifest) : AppUpdateUiState
    data class ReadyToInstall(val manifest: AppVersionManifest, val apkFile: File) : AppUpdateUiState
    data class NeedsInstallPermission(val manifest: AppVersionManifest, val apkFile: File? = null) : AppUpdateUiState
    data class Error(val message: String, val manifest: AppVersionManifest? = null) : AppUpdateUiState
}

object AppUpdateChecker {
    private const val CHANNEL_ID = "p360_app_updates"
    private const val NOTIFICATION_ID = 36001
    private const val PREFS_NAME = "p360_updater_prefs"
    private const val KEY_DISMISSED_CODE = "dismissed_version_code"

    private val TRUSTED_URL_PREFIXES = listOf(
        "https://github.com/NoorMohamedHalith/P360/",
        "https://raw.githubusercontent.com/NoorMohamedHalith/P360/",
        "https://objects.githubusercontent.com/",
        "https://release-assets.githubusercontent.com/"
    )

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun parseManifest(raw: String): AppVersionManifest =
        json.decodeFromString<AppVersionManifest>(raw)

    fun isTrustedApkUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://") &&
            TRUSTED_URL_PREFIXES.any { trimmed.startsWith(it, ignoreCase = true) }
    }

    fun isRemoteNewer(
        remote: AppVersionManifest,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        expectedPackageName: String = BuildConfig.APPLICATION_ID
    ): Boolean {
        val pkgOk = remote.packageName.isBlank() || remote.packageName == expectedPackageName
        return pkgOk && remote.versionCode > currentVersionCode && isTrustedApkUrl(remote.apkUrl)
    }

    fun verifySha256(file: File, expectedSha256: String): Boolean {
        val cleanExpected = expectedSha256.trim().lowercase(Locale.US)
        if (cleanExpected.isBlank()) return true
        if (!cleanExpected.matches(Regex("^[0-9a-f]{64}$"))) return false
        return computeFileSha256(file) == cleanExpected
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun wasVersionDismissed(context: Context, versionCode: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_DISMISSED_CODE, -1) == versionCode
    }

    fun markVersionDismissed(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_DISMISSED_CODE, versionCode)
            .apply()
    }

    suspend fun fetchLatestManifest(
        primaryUrl: String = BuildConfig.GITHUB_UPDATE_VERSION_URL,
        fallbackUrl: String = BuildConfig.GITHUB_FALLBACK_VERSION_URL
    ): AppVersionManifest = withContext(Dispatchers.IO) {
        val urls = listOf(primaryUrl, fallbackUrl).filter { it.isNotBlank() }.distinct()
        var lastError: Throwable? = null
        for (base in urls) {
            try {
                val bustedUrl = "$base?t=${System.currentTimeMillis()}"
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
                    return@withContext parseManifest(body)
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("Unable to reach GitHub Releases.")
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        manifest: AppVersionManifest,
        onProgress: (percent: Int, downloadedMb: String, totalMb: String) -> Unit,
        onVerifying: () -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!isTrustedApkUrl(manifest.apkUrl)) {
            error("Untrusted APK download URL blocked for security.")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, "Professor360-v${manifest.versionName}.apk")
        val tempFile = File(updatesDir, "Professor360-update.apk.part")
        // Remove older cached APKs before storing the new one
        updatesDir.listFiles()?.forEach { old ->
            if (old.name != tempFile.name) old.delete()
        }

        val request = Request.Builder()
            .url(manifest.apkUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Download failed (HTTP ${response.code})")
            }
            val finalUrl = response.request.url.toString()
            if (!isTrustedApkUrl(finalUrl)) {
                error("Redirect to untrusted domain blocked.")
            }
            val body = response.body ?: error("Empty APK response")
            val totalBytes = body.contentLength().takeIf { it > 0 } ?: manifest.fileSize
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

        onVerifying()

        if (!tempFile.exists() || tempFile.length() < 500_000L) {
            tempFile.delete()
            error("Downloaded APK is incomplete.")
        }
        if (manifest.fileSize > 0 && tempFile.length() != manifest.fileSize) {
            tempFile.delete()
            error("APK file size mismatch (expected ${manifest.fileSize} bytes, got ${tempFile.length()}).")
        }
        val header = ByteArray(2)
        tempFile.inputStream().use { it.read(header) }
        if (header[0] != 'P'.code.toByte() || header[1] != 'K'.code.toByte()) {
            tempFile.delete()
            error("Downloaded file is not a valid Android APK.")
        }

        if (manifest.sha256.isNotBlank() && !verifySha256(tempFile, manifest.sha256)) {
            tempFile.delete()
            error("SHA-256 security verification failed. Update blocked.")
        }

        verifyArchiveCompatibility(context, tempFile, manifest)

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        targetFile
    }

    @Suppress("DEPRECATION")
    private fun verifyArchiveCompatibility(
        context: Context,
        apkFile: File,
        manifest: AppVersionManifest
    ) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            ?: error("Unable to read downloaded APK package manifest.")

        if (archiveInfo.packageName != context.packageName) {
            apkFile.delete()
            error("Package name mismatch (${archiveInfo.packageName} != ${context.packageName}). Update aborted.")
        }

        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            archiveInfo.versionCode.toLong()
        }
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong() || archiveVersionCode < manifest.versionCode.toLong()) {
            apkFile.delete()
            error("Downloaded APK versionCode ($archiveVersionCode) is not newer than installed (${BuildConfig.VERSION_CODE}).")
        }

        val installedCerts = getCertDigests(pm, context.packageName)
        val archiveCerts = extractCertDigests(archiveInfo)
        if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() && installedCerts.intersect(archiveCerts).isEmpty()) {
            apkFile.delete()
            error("APK signing certificate does not match your installed app. Install blocked to protect your data.")
        }
    }

    @Suppress("DEPRECATION")
    private fun getCertDigests(pm: PackageManager, pkg: String): Set<String> = runCatching {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val info = pm.getPackageInfo(pkg, flags)
        extractCertDigests(info)
    }.getOrDefault(emptySet())

    @Suppress("DEPRECATION")
    private fun extractCertDigests(info: android.content.pm.PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
        } else {
            info.signatures
        } ?: return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return sigs.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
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

    fun showUpdateNotification(context: Context, manifest: AppVersionManifest) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications when a new Professor360 APK release is available on GitHub"
        }
        nm.createNotificationChannel(channel)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("New Update Available: v${manifest.versionName}")
            .setContentText(manifest.effectiveNotes.ifBlank { "Tap to review and install the latest Professor360 update." })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Professor360 v${manifest.versionName} is ready.\n${manifest.effectiveNotes}")
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        nm.notify(NOTIFICATION_ID, notif)
    }

    private fun formatMb(bytes: Long): String =
        String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
