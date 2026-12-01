package com.cointoss.idle.update

import org.json.JSONArray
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
    val isBeta: Boolean = false,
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
        val remotePre = parsePreRelease(remoteVersion)
        val currentPre = parsePreRelease(currentVersion)
        if (remotePre == null && currentPre == null) return false
        if (remotePre == null) return true // Stable release is newer than pre-release of same numeric version
        if (currentPre == null) return false // Pre-release is not newer than stable release of same numeric version
        return comparePreRelease(remotePre, currentPre) > 0
    }

    private fun parseNumericParts(version: String): List<Int> {
        val core = normalize(version).substringBefore('-').substringBefore('+')
        if (core.isBlank()) return emptyList()
        return core.split('.').map { token ->
            token.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    private fun parsePreRelease(version: String): String? {
        val normalized = normalize(version).substringBefore('+')
        val dashIndex = normalized.indexOf('-')
        if (dashIndex < 0) return null
        return normalized.substring(dashIndex + 1).ifBlank { null }
    }

    private fun comparePreRelease(remotePre: String, currentPre: String): Int {
        val rTokens = remotePre.split('.', '-')
        val cTokens = currentPre.split('.', '-')
        val len = max(rTokens.size, cTokens.size)
        for (i in 0 until len) {
            val r = rTokens.getOrNull(i) ?: return -1
            val c = cTokens.getOrNull(i) ?: return 1
            val rNum = r.toIntOrNull()
            val cNum = c.toIntOrNull()
            val cmp = when {
                rNum != null && cNum != null -> rNum.compareTo(cNum)
                else -> r.compareTo(c, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }
}

object GitHubReleaseParser {
    fun parseLatestRelease(jsonRaw: String, currentVersion: String): UpdateCheckResult {
        return try {
            val root = JSONObject(jsonRaw)
            parseReleaseObject(root, currentVersion, isBeta = false)
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Failed to parse release data")
        }
    }

    fun parseLatestBetaRelease(jsonArrayRaw: String, currentVersion: String): UpdateCheckResult {
        return try {
            val releases = JSONArray(jsonArrayRaw)
            var bestBetaObj: JSONObject? = null
            var bestBetaVersion: String? = null

            for (i in 0 until releases.length()) {
                val obj = releases.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue

                val tagName = obj.optString("tag_name", "").trim()
                if (tagName.isEmpty()) continue

                val isBetaRelease = obj.optBoolean("prerelease", false) ||
                    obj.optString("target_commitish", "").equals("beta", ignoreCase = true) ||
                    tagName.contains("beta", ignoreCase = true)
                if (!isBetaRelease) continue

                val cleanVersion = VersionComparator.normalize(tagName)
                if (bestBetaVersion == null || VersionComparator.isNewerVersion(cleanVersion, bestBetaVersion)) {
                    bestBetaVersion = cleanVersion
                    bestBetaObj = obj
                }
            }

            val selected = bestBetaObj ?: return UpdateCheckResult.UpToDate("")
            parseReleaseObject(selected, currentVersion, isBeta = true)
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Failed to parse beta release data")
        }
    }

    private fun parseReleaseObject(
        root: JSONObject,
        currentVersion: String,
        isBeta: Boolean,
    ): UpdateCheckResult {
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

        return UpdateCheckResult.UpdateAvailable(
            UpdateInfo(
                versionName = cleanRemote,
                title = title,
                releaseNotes = notes,
                releasePageUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize,
                isBeta = isBeta,
            ),
        )
    }
}
