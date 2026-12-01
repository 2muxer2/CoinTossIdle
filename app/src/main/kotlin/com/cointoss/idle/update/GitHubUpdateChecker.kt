package com.cointoss.idle.update

import com.cointoss.idle.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object GitHubUpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 6000

    fun releasesPageUrl(): String =
        "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases"

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = fetchAndParse(
        apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest",
        notFoundFallbackVersion = VersionComparator.normalize(currentVersion),
        parse = { body -> GitHubReleaseParser.parseLatestRelease(body, currentVersion) },
    )

    suspend fun checkLatestBetaRelease(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = fetchAndParse(
        apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases?per_page=20",
        notFoundFallbackVersion = "",
        parse = { body -> GitHubReleaseParser.parseLatestBetaRelease(body, currentVersion) },
    )

    private suspend fun fetchAndParse(
        apiUrl: String,
        notFoundFallbackVersion: String,
        parse: (String) -> UpdateCheckResult,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CoinTossIdle-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.UpToDate(notFoundFallbackVersion)
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Network unavailable")
        } finally {
            conn?.disconnect()
        }
    }
}
