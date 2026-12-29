package app.aural.music

import app.aural.music.util.UpdateCheckResult
import app.aural.music.util.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun versionComparisonHandlesPrefixesAndSuffixes() {
        assertTrue(UpdateChecker.isNewerVersion("v2.3.0", "2.2.0"))
        assertTrue(UpdateChecker.isNewerVersion("2.2.1", "v2.2.0-debug"))
        assertTrue(UpdateChecker.isNewerVersion("3.0", "2.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("v2.2.0", "2.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.9", "2.2.0"))
    }

    @Test
    fun parsesAvailableReleaseWithApkAsset() {
        val sampleJson = """
            {
              "tag_name": "v2.3.0",
              "name": "Aural v2.3.0",
              "body": "• Red & Black minimal redesign",
              "html_url": "https://github.com/rachitsharma029/Aural/releases/tag/v2.3.0",
              "assets": [
                {
                  "browser_download_url": "https://github.com/rachitsharma029/Aural/releases/download/v2.3.0/Aural-v2.3.0.apk"
                }
              ]
            }
        """.trimIndent()

        val result = UpdateChecker.parseLatestReleaseResponse(sampleJson, "2.2.0-debug")
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val avail = result as UpdateCheckResult.UpdateAvailable
        assertEquals("2.3.0", avail.latestVersion)
        assertEquals("2.2.0", avail.currentVersion)
        assertTrue(avail.downloadUrl.endsWith(".apk"))
    }

    @Test
    fun reportsUpToDateWhenVersionMatches() {
        val sampleJson = """
            {
              "tag_name": "v2.2.0",
              "name": "Aural v2.2.0",
              "body": "Latest",
              "html_url": "https://github.com/rachitsharma029/Aural/releases/tag/v2.2.0",
              "assets": []
            }
        """.trimIndent()

        val result = UpdateChecker.parseLatestReleaseResponse(sampleJson, "2.2.0")
        assertTrue(result is UpdateCheckResult.UpToDate)
    }
}
