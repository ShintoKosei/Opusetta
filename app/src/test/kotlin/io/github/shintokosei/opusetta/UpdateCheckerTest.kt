/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Additional permission under GNU GPL version 3 section 7:
 * If you modify this Program, or any covered work, by linking or combining it
 * with the proprietary \core-private\ module (and its native libraries) maintained
 * by ShintoKosei, containing parts covered by separate terms, the licensors of
 * this Program grant you additional permission to convey the resulting work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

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
