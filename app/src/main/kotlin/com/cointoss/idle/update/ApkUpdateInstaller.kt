package com.cointoss.idle.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.cointoss.idle.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface ApkInstallOutcome {
    data object InstallerLaunched : ApkInstallOutcome
    data object NeedsInstallPermission : ApkInstallOutcome
    data class Failed(val reason: String) : ApkInstallOutcome
}

object ApkUpdateInstaller {

    suspend fun downloadAndInstall(
        context: Context,
        update: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): ApkInstallOutcome {
        val appContext = context.applicationContext
        val downloadUrl = update.apkDownloadUrl
        if (downloadUrl.isNullOrBlank()) {
            openReleasePageInBrowser(appContext, update.releasePageUrl)
            return ApkInstallOutcome.InstallerLaunched
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !appContext.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(permIntent)
            return ApkInstallOutcome.NeedsInstallPermission
        }

        val safeName = (update.apkFileName ?: "CoinTossIdle-v${update.versionName}.apk")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        // Clean older cached APKs
        updatesDir.listFiles()?.forEach { old ->
            if (old.name != safeName) old.delete()
        }
        val targetFile = File(updatesDir, safeName)

        val downloaded = withContext(Dispatchers.IO) {
            downloadFile(downloadUrl, targetFile, onProgress)
        }
        if (!downloaded || !targetFile.exists() || targetFile.length() < 1024L) {
            return ApkInstallOutcome.Failed("Download failed. Try GitHub Page instead.")
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                targetFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            appContext.startActivity(installIntent)
            ApkInstallOutcome.InstallerLaunched
        } catch (t: Throwable) {
            ApkInstallOutcome.Failed(t.message ?: "Could not open package installer")
        }
    }

    fun openReleasePageInBrowser(context: Context, url: String) {
        val safeUrl = url.ifBlank { GitHubUpdateChecker.releasesPageUrl() }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.applicationContext.startActivity(intent) }
    }

    private fun downloadFile(
        urlString: String,
        target: File,
        onProgress: (Float) -> Unit,
    ): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "CoinTossIdle-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) return false

            val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
            var downloadedBytes = 0L
            val buffer = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            onProgress(1f)
            true
        } catch (_: Throwable) {
            target.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }
}
