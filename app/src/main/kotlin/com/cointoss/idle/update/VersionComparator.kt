package com.cointoss.idle.update

import org.json.JSONObject
import kotlin.math.max

data class UpdateInfo(
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
    data class UpToDate(val latestVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object VersionComparator {
    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericParts(remoteVersion)
        val currentParts = parseNumericParts(currentVersion)
        val len = max(remoteParts.size, currentParts.size)
        for (i in 0 until len) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        // If numeric parts are equal, a clean release (no pre-release suffix) is newer than a pre-release
        val rClean = !normalize(remoteVersion).contains('-')
        val cPre = normalize(currentVersion).contains('-')
        return rClean && cPre
    }

    private fun parseNumericParts(version: String): List<Int> {
        val core = normalize(version).substringBefore('-').substringBefore('+')
        if (core.isBlank()) return emptyList()
        return core.split('.').map { token ->
            token.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }
}

object GitHubReleaseParser {
    fun parseLatestRelease(jsonRaw: String, currentVersion: String): UpdateCheckResult {
        return try {
            val root = JSONObject(jsonRaw)
            if (root.optBoolean("draft", false)) {
                return UpdateCheckResult.UpToDate(VersionComparator.normalize(currentVersion))
            }
            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return UpdateCheckResult.Error("No release tag found")
            }
            val cleanRemote = VersionComparator.normalize(tagName)
            if (!VersionComparator.isNewerVersion(cleanRemote, currentVersion)) {
                return UpdateCheckResult.UpToDate(cleanRemote)
            }

            val htmlUrl = root.optString("html_url", "")
            val title = root.optString("name", "Coin Toss Idle v$cleanRemote").ifBlank {
                "Coin Toss Idle v$cleanRemote"
            }
            val notes = root.optString("body", "").ifBlank { "Bug fixes and improvements." }

            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = 0L

            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            UpdateCheckResult.UpdateAvailable(
                UpdateInfo(
                    versionName = cleanRemote,
                    title = title,
                    releaseNotes = notes,
                    releasePageUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize,
                ),
            )
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Failed to parse release data")
        }
    }
}
