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

import io.github.shintokosei.opusetta.data.MirrorPingState
import io.github.shintokosei.opusetta.data.UpdateCheckResult
import io.github.shintokosei.opusetta.data.UpdateChecker
import io.github.shintokosei.opusetta.data.UpdateMirror
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

        val taggedSample = """
            {
              "tag_name": "v2.1.0",
              "html_url": "https://github.com/ShintoKosei/Opusetta/releases/tag/v2.1.0",
              "published_at": "2026-12-13T00:00:00Z",
              "body": "  [FORCE_UPDATE]\nCritical security patch  ",
              "assets": []
            }
        """.trimIndent()
        val tagged = UpdateChecker.parseReleaseJson(taggedSample, "2.0.6") as UpdateCheckResult.Available
        assertFalse(tagged.forceUpdate)
        assertEquals("[FORCE_UPDATE]\nCritical security patch", tagged.notes)
    }

    @Test
    fun mirrorSelectionRewriteAndSha256SumsParsing() {
        val pings = mapOf(
            UpdateMirror.GITHUB to MirrorPingState.Ready(410L),
            UpdateMirror.GHFAST to MirrorPingState.Ready(92L),
            UpdateMirror.GHPROXY_COM to MirrorPingState.Ready(185L),
            UpdateMirror.GHPROXY_NET to MirrorPingState.Failed,
        )
        assertEquals(UpdateMirror.GHFAST, UpdateChecker.selectFastestMirror(pings))
        assertEquals(UpdateMirror.GHFAST, UpdateChecker.resolveEffectiveMirror(UpdateMirror.AUTO, pings))
        assertEquals(UpdateMirror.GHPROXY_COM, UpdateChecker.resolveEffectiveMirror(UpdateMirror.GHPROXY_COM, pings))

        val rawUrl = "https://github.com/ShintoKosei/Opusetta/releases/download/v2.0.4/Opusetta-v2.0.4-release.apk"
        assertEquals(rawUrl, UpdateChecker.rewriteDownloadUrl(rawUrl, UpdateMirror.GITHUB))
        val proxied = UpdateChecker.rewriteDownloadUrl(rawUrl, UpdateMirror.GHFAST)
        assertEquals("https://ghfast.top/$rawUrl", proxied)
        assertEquals(
            "https://gh-proxy.com/$rawUrl",
            UpdateChecker.rewriteDownloadUrl(proxied, UpdateMirror.GHPROXY_COM),
        )

        val validHex = "a".repeat(64)
        val sums = "$validHex  Opusetta-v2.0.4-release.apk\n${"b".repeat(64)}  Opusetta-v2.0.4-debug.apk"
        assertEquals(validHex, UpdateChecker.parseSha256Sums(sums, "Opusetta-v2.0.4-release.apk"))
        assertNull(UpdateChecker.parseSha256Sums(sums, "missing.apk"))

        val html = """<a href="/ShintoKosei/Opusetta/releases/tag/v2.0.9">v2.0.9</a>"""
        val htmlRes = UpdateChecker.parseReleasesLatestHtml(html, "2.0.4")
        assertTrue(htmlRes is UpdateCheckResult.Available)
        assertEquals("v2.0.9", (htmlRes as UpdateCheckResult.Available).latestTag)
    }

    @Test
    fun officialDigestParsingDirectShaUrlAndCertDigestMatching() {
        val digestHex = "0123456789abcdef".repeat(4)
        val sample = """
            {
              "tag_name": "v2.1.1",
              "html_url": "https://github.com/ShintoKosei/Opusetta/releases/tag/v2.1.1",
              "published_at": "2026-12-13T00:00:00Z",
              "body": "Hardening",
              "assets": [
                {
                  "name": "Opusetta-v2.1.1-release.apk",
                  "browser_download_url": "https://github.com/ShintoKosei/Opusetta/releases/download/v2.1.1/Opusetta-v2.1.1-release.apk",
                  "digest": "sha256:$digestHex"
                }
              ]
            }
        """.trimIndent()
        val avail = UpdateChecker.parseReleaseJson(sample, "2.1.0") as UpdateCheckResult.Available
        assertEquals(digestHex, avail.officialSha256)

        val officialSha = "https://github.com/ShintoKosei/Opusetta/releases/download/v2.1.1/SHA256SUMS.txt"
        assertEquals(officialSha, UpdateChecker.directOfficialSha256Url(officialSha))
        assertEquals(officialSha, UpdateChecker.directOfficialSha256Url("https://ghfast.top/$officialSha"))
        assertNull(UpdateChecker.directOfficialSha256Url("https://evil.example.com/SHA256SUMS.txt"))

        assertTrue(UpdateChecker.hasMatchingCertDigest(setOf(digestHex), setOf(digestHex)))
        assertFalse(UpdateChecker.hasMatchingCertDigest(setOf(digestHex), setOf("f".repeat(64))))
        assertFalse(UpdateChecker.hasMatchingCertDigest(emptySet(), setOf(digestHex)))
    }

    @Test
    fun buildCandidateMirrorsPrefersReadyAndDomesticMirrorsBeforeGithub() {
        val emptyAuto = UpdateChecker.buildCandidateMirrors(UpdateMirror.AUTO, emptyMap())
        assertEquals(
            listOf(UpdateMirror.GHFAST, UpdateMirror.GHPROXY_COM, UpdateMirror.GHPROXY_NET, UpdateMirror.GITHUB),
            emptyAuto,
        )

        val withPings = UpdateChecker.buildCandidateMirrors(
            UpdateMirror.AUTO,
            mapOf(
                UpdateMirror.GHPROXY_NET to MirrorPingState.Ready(120L),
                UpdateMirror.GHFAST to MirrorPingState.Ready(350L),
                UpdateMirror.GITHUB to MirrorPingState.Failed,
            ),
        )
        assertEquals(UpdateMirror.GHPROXY_NET, withPings[0])
        assertEquals(UpdateMirror.GHFAST, withPings[1])
        assertEquals(UpdateMirror.GITHUB, withPings.last())

        val explicit = UpdateChecker.buildCandidateMirrors(
            UpdateMirror.GHPROXY_COM,
            mapOf(UpdateMirror.GHFAST to MirrorPingState.Ready(80L)),
        )
        assertEquals(UpdateMirror.GHPROXY_COM, explicit[0])
        assertEquals(UpdateMirror.GHFAST, explicit[1])
        assertEquals(4, explicit.size)
    }
}
