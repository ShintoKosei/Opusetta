package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.data.UpdateCheckResult
import io.github.shintokosei.opusetta.data.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun versionComparisonHandlesSemverAndPreRelease() {
        assertTrue(UpdateChecker.isNewerVersion("v1.8.1", "1.8.0"))
        assertTrue(UpdateChecker.isNewerVersion("v1.10.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewerVersion("2.0", "1.8.1"))
        assertTrue(UpdateChecker.isNewerVersion("v1.8.1", "1.8.1-beta.1"))

        assertFalse(UpdateChecker.isNewerVersion("v1.8.1", "1.8.1"))
        assertFalse(UpdateChecker.isNewerVersion("v1.8.0", "1.8.1"))
        assertFalse(UpdateChecker.isNewerVersion("v1.8.1-rc1", "1.8.1"))
    }

    @Test
    fun parseReleaseJsonExtractsAvailableUpdateAndApk() {
        val sample = """
            {
              "tag_name": "v1.9.0",
              "html_url": "https://github.com/ShintoKosei/Opusetta/releases/tag/v1.9.0",
              "published_at": "2026-12-12T05:00:00Z",
              "body": "## Changes\n- New features",
              "assets": [
                {"name": "Opusetta-v1.9.0-debug.apk", "browser_download_url": "https://example.com/debug.apk"},
                {"name": "Opusetta-v1.9.0-release.apk", "browser_download_url": "https://example.com/release.apk"}
              ]
            }
        """.trimIndent()

        val avail = UpdateChecker.parseReleaseJson(sample, "1.8.1")
        assertTrue(avail is UpdateCheckResult.Available)
        avail as UpdateCheckResult.Available
        assertEquals("v1.9.0", avail.latestTag)
        assertEquals("https://example.com/release.apk", avail.apkUrl)
        assertEquals("2026-12-12", avail.publishedDate)

        val upToDate = UpdateChecker.parseReleaseJson(sample, "1.9.0")
        assertTrue(upToDate is UpdateCheckResult.UpToDate)

        val err = UpdateChecker.parseReleaseJson("not-json", "1.8.1")
        assertTrue(err is UpdateCheckResult.Error)
    }
}
