package com.cointoss.idle

import com.cointoss.idle.update.GitHubReleaseParser
import com.cointoss.idle.update.UpdateCheckResult
import com.cointoss.idle.update.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `version comparator detects newer releases properly`() {
        assertTrue(VersionComparator.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewerVersion("1.1.0", "1.0.9"))
        assertTrue(VersionComparator.isNewerVersion("v2.0", "1.9.9"))
        assertFalse(VersionComparator.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("0.9.9", "1.0.0"))
    }

    @Test
    fun `github release parser extracts apk asset when newer release exists`() {
        val json = """
            {
              "tag_name": "v1.1.0",
              "name": "Coin Toss Idle v1.1.0",
              "body": "Added new shiny coin tiers!",
              "html_url": "https://github.com/2muxer2/CoinTossIdle/releases/tag/v1.1.0",
              "draft": false,
              "assets": [
                {
                  "name": "CoinTossIdle-v1.1.0.apk",
                  "size": 9123456,
                  "browser_download_url": "https://github.com/2muxer2/CoinTossIdle/releases/download/v1.1.0/CoinTossIdle-v1.1.0.apk"
                }
              ]
            }
        """.trimIndent()

        val result = GitHubReleaseParser.parseLatestRelease(json, "1.0.0")
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val info = (result as UpdateCheckResult.UpdateAvailable).info
        assertEquals("1.1.0", info.versionName)
        assertEquals("CoinTossIdle-v1.1.0.apk", info.apkFileName)
        assertEquals(9123456L, info.apkSizeBytes)
        assertEquals(
            "https://github.com/2muxer2/CoinTossIdle/releases/download/v1.1.0/CoinTossIdle-v1.1.0.apk",
            info.apkDownloadUrl,
        )
    }

    @Test
    fun `github release parser returns UpToDate when remote matches current`() {
        val json = """
            {
              "tag_name": "v1.0.0",
              "name": "Coin Toss Idle v1.0.0",
              "body": "Initial release",
              "html_url": "https://github.com/2muxer2/CoinTossIdle/releases/tag/v1.0.0",
              "draft": false,
              "assets": []
            }
        """.trimIndent()

        val result = GitHubReleaseParser.parseLatestRelease(json, "1.0.0")
        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun `github release parser handles missing apk asset and malformed json`() {
        val noApkJson = """
            {
              "tag_name": "v1.0.2",
              "html_url": "https://github.com/2muxer2/CoinTossIdle/releases/tag/v1.0.2",
              "assets": []
            }
        """.trimIndent()

        val res1 = GitHubReleaseParser.parseLatestRelease(noApkJson, "1.0.0")
        assertTrue(res1 is UpdateCheckResult.UpdateAvailable)
        assertNull((res1 as UpdateCheckResult.UpdateAvailable).info.apkDownloadUrl)

        val res2 = GitHubReleaseParser.parseLatestRelease("{not-json", "1.0.0")
        assertTrue(res2 is UpdateCheckResult.Error)
    }
}
