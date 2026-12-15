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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

enum class UpdateMirror(
    val id: String,
    val displayHost: String,
    val proxyPrefix: String?,
) {
    AUTO("auto", "Auto", null),
    GITHUB("github", "github.com", null),
    GHFAST("ghfast", "ghfast.top", "https://ghfast.top/"),
    GHPROXY_COM("ghproxy_com", "gh-proxy.com", "https://gh-proxy.com/"),
    GHPROXY_NET("ghproxy_net", "ghproxy.net", "https://ghproxy.net/"),
    ;

    companion object {
        val concreteEntries: List<UpdateMirror> = listOf(GITHUB, GHFAST, GHPROXY_COM, GHPROXY_NET)

        fun fromId(id: String): UpdateMirror = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

sealed interface MirrorPingState {
    data object Testing : MirrorPingState
    data class Ready(val latencyMs: Long) : MirrorPingState
    data object Failed : MirrorPingState
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(
        val progress: Float?,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val mirror: UpdateMirror,
    ) : UpdateDownloadState

    data class Verifying(val mirror: UpdateMirror) : UpdateDownloadState
    data class ReadyToInstall(val file: File, val sha256Verified: Boolean) : UpdateDownloadState
    data class Failed(val message: String) : UpdateDownloadState
}

sealed interface UpdateCheckResult {
    data class Available(
        val latestTag: String,
        val currentVersion: String,
        val releaseUrl: String,
        val apkUrl: String?,
        val notes: String,
        val publishedDate: String,
        val sha256Url: String? = null,
        val forceUpdate: Boolean = false,
        val officialSha256: String? = null,
    ) : UpdateCheckResult

    data class UpToDate(
        val currentVersion: String,
        val latestTag: String,
    ) : UpdateCheckResult

    data class Error(val message: String) : UpdateCheckResult
}

object UpdateChecker {
    const val RELEASES_PAGE_URL = "https://github.com/ShintoKosei/Opusetta/releases"
    private const val LATEST_RELEASE_PAGE_URL = "$RELEASES_PAGE_URL/latest"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/ShintoKosei/Opusetta/releases/latest"
    private val RELEASE_TAG_REGEX = Regex("""/ShintoKosei/Opusetta/releases/tag/(v?[0-9A-Za-z.\-_]+)""")
    private val MARKDOWN_BODY_REGEX = Regex("""<div[^>]*class="[^"]*markdown-body[^"]*"[^>]*>(.*?)</div>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val DEFAULT_MIRROR_ORDER = listOf(
        UpdateMirror.GHFAST,
        UpdateMirror.GHPROXY_COM,
        UpdateMirror.GHPROXY_NET,
        UpdateMirror.GITHUB,
    )

    fun buildCandidateMirrors(
        preferred: UpdateMirror,
        pings: Map<UpdateMirror, MirrorPingState> = emptyMap(),
    ): List<UpdateMirror> {
        val readySorted = pings.entries
            .mapNotNull { (m, st) ->
                if (m == UpdateMirror.AUTO) null
                else (st as? MirrorPingState.Ready)?.let { m to it.latencyMs }
            }
            .sortedBy { it.second }
            .map { it.first }

        return buildList {
            if (preferred != UpdateMirror.AUTO) {
                add(preferred)
            }
            readySorted.forEach { if (it !in this) add(it) }
            DEFAULT_MIRROR_ORDER.forEach { if (it !in this) add(it) }
        }
    }

    fun check(
        currentVersion: String,
        preferredMirrorId: String = "auto",
        pings: Map<UpdateMirror, MirrorPingState> = emptyMap(),
    ): UpdateCheckResult {
        val preferred = UpdateMirror.fromId(preferredMirrorId)
        val candidates = buildCandidateMirrors(preferred, pings)
        if (preferred != UpdateMirror.AUTO) {
            if (preferred == UpdateMirror.GITHUB) {
                val apiRes = fetchApiLatest(currentVersion)
                if (apiRes !is UpdateCheckResult.Error) return apiRes
            }
            for (mirror in candidates) {
                val htmlRes = fetchHtmlLatest(currentVersion, mirror)
                if (htmlRes !is UpdateCheckResult.Error) return htmlRes
            }
            return fetchApiLatest(currentVersion)
        }

        // Happy Eyeballs: give GitHub API a 350ms head-start (rich notes + officialSha256 for proxied users),
        // then race all candidate mirrors concurrently; first valid Available/UpToDate wins.
        val pool = Executors.newCachedThreadPool { r ->
            Thread(r, "Opusetta-upd-race").apply { isDaemon = true }
        }
        val winner = AtomicReference<UpdateCheckResult?>(null)
        val lastError = AtomicReference<UpdateCheckResult.Error>(UpdateCheckResult.Error("Network error"))
        val apiDone = CountDownLatch(1)
        val mirrors = candidates.filter { it != UpdateMirror.GITHUB }
        val remaining = AtomicInteger(1 + mirrors.size)
        val allDone = CountDownLatch(1)

        fun finishOne(res: UpdateCheckResult) {
            if (res !is UpdateCheckResult.Error) {
                if (winner.compareAndSet(null, res)) {
                    allDone.countDown()
                }
            } else {
                lastError.set(res)
            }
            if (remaining.decrementAndGet() == 0) {
                allDone.countDown()
            }
        }

        val futures = mutableListOf<java.util.concurrent.Future<*>>()
        futures += pool.submit {
            try {
                val res = fetchApiLatest(currentVersion)
                finishOne(res)
            } finally {
                apiDone.countDown()
            }
        }

        try {
            apiDone.await(350L, TimeUnit.MILLISECONDS)
            winner.get()?.let { return it }

            for (mirror in mirrors) {
                if (winner.get() != null) break
                futures += pool.submit {
                    if (winner.get() != null) {
                        if (remaining.decrementAndGet() == 0) allDone.countDown()
                        return@submit
                    }
                    val res = fetchHtmlLatest(currentVersion, mirror)
                    finishOne(res)
                }
            }
            allDone.await(7_500L, TimeUnit.MILLISECONDS)
            return winner.get() ?: lastError.get()
        } finally {
            futures.forEach { it.cancel(true) }
            pool.shutdownNow()
        }
    }

    private fun fetchApiLatest(currentVersion: String): UpdateCheckResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_500
                readTimeout = 6_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Opusetta/$currentVersion")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
            if (code !in 200..299) {
                return UpdateCheckResult.Error("HTTP $code")
            }
            parseReleaseJson(body, currentVersion)
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchHtmlLatest(currentVersion: String, mirror: UpdateMirror): UpdateCheckResult {
        var conn: HttpURLConnection? = null
        return try {
            val target = rewriteDownloadUrl(LATEST_RELEASE_PAGE_URL, mirror)
            conn = (URL(target).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 6_000
                readTimeout = 7_000
                setRequestProperty("User-Agent", "Opusetta/$currentVersion")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return UpdateCheckResult.Error("HTTP $code")
            }
            val finalUrlTag = RELEASE_TAG_REGEX.find(conn.url?.toString().orEmpty())?.groupValues?.getOrNull(1)
            if (!finalUrlTag.isNullOrBlank()) {
                val extractedNotes = if (isNewerVersion(finalUrlTag, currentVersion)) {
                    runCatching {
                        val html = conn.inputStream?.use {
                            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
                        }.orEmpty()
                        extractHtmlReleaseNotes(html)
                    }.getOrDefault("")
                } else {
                    ""
                }
                return buildResultForTag(
                    tagName = finalUrlTag,
                    currentVersion = currentVersion,
                    htmlUrl = "https://github.com/ShintoKosei/Opusetta/releases/tag/$finalUrlTag",
                    apkUrl = "https://github.com/ShintoKosei/Opusetta/releases/download/$finalUrlTag/Opusetta-$finalUrlTag-release.apk",
                    sha256Url = "https://github.com/ShintoKosei/Opusetta/releases/download/$finalUrlTag/SHA256SUMS.txt",
                    notes = extractedNotes,
                    publishedDate = "",
                )
            }
            val html = conn.inputStream?.use {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            }.orEmpty()
            parseReleasesLatestHtml(html, currentVersion)
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    private fun extractHtmlReleaseNotes(html: String): String {
        val raw = MARKDOWN_BODY_REGEX.find(html)?.groupValues?.getOrNull(1) ?: return ""
        return raw
            .replace(Regex("""(?i)<br\s*/?>|</p>|</li>|</h[1-6]>"""), "\n")
            .replace(Regex("""(?i)<li[^>]*>"""), "• ")
            .replace(HTML_TAG_REGEX, "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .take(420)
            .trim()
    }

    fun probeMirror(mirror: UpdateMirror): MirrorPingState {
        if (mirror == UpdateMirror.AUTO) return MirrorPingState.Failed
        val url = rewriteDownloadUrl(RELEASES_PAGE_URL, mirror)
        val startMs = SystemClock.elapsedRealtime()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                connectTimeout = 3_000
                readTimeout = 3_000
                setRequestProperty("User-Agent", "Opusetta-Updater")
            }
            val code = conn.responseCode
            if (code in 200..399) {
                return MirrorPingState.Ready((SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L))
            }
            if (code != 405 && code != 403) {
                return MirrorPingState.Failed
            }
        } catch (_: Throwable) {
            return MirrorPingState.Failed
        } finally {
            conn?.disconnect()
        }
        // Fallback for reverse proxies rejecting HEAD with 405/403: lightweight Range GET
        var getConn: HttpURLConnection? = null
        val rangeStartMs = SystemClock.elapsedRealtime()
        return try {
            getConn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 3_000
                readTimeout = 3_000
                setRequestProperty("Range", "bytes=0-0")
                setRequestProperty("User-Agent", "Opusetta-Updater")
            }
            val code = getConn.responseCode
            if (code in 200..399) {
                MirrorPingState.Ready((SystemClock.elapsedRealtime() - rangeStartMs).coerceAtLeast(1L))
            } else {
                MirrorPingState.Failed
            }
        } catch (_: Throwable) {
            MirrorPingState.Failed
        } finally {
            getConn?.disconnect()
        }
    }

    fun selectFastestMirror(pings: Map<UpdateMirror, MirrorPingState>): UpdateMirror? =
        UpdateMirror.concreteEntries
            .mapNotNull { mirror ->
                val ready = pings[mirror] as? MirrorPingState.Ready ?: return@mapNotNull null
                mirror to ready.latencyMs
            }
            .minByOrNull { it.second }
            ?.first

    fun resolveEffectiveMirror(
        preferred: UpdateMirror,
        pings: Map<UpdateMirror, MirrorPingState>,
    ): UpdateMirror = if (preferred != UpdateMirror.AUTO) {
        preferred
    } else {
        selectFastestMirror(pings) ?: UpdateMirror.GITHUB
    }

    fun rewriteDownloadUrl(rawUrl: String, mirror: UpdateMirror): String {
        val cleaned = stripMirrorPrefix(rawUrl.trim())
        val prefix = mirror.proxyPrefix ?: return cleaned
        return if (cleaned.startsWith("https://", ignoreCase = true)) {
            prefix + cleaned
        } else {
            cleaned
        }
    }

    private fun stripMirrorPrefix(url: String): String {
        for (m in UpdateMirror.concreteEntries) {
            val p = m.proxyPrefix ?: continue
            if (url.startsWith(p, ignoreCase = true)) {
                return url.substring(p.length)
            }
        }
        return url
    }

    fun parseReleaseJson(raw: String, currentVersion: String): UpdateCheckResult = try {
        val json = JSONObject(raw)
        val tagName = json.optString("tag_name", "").trim()
        if (tagName.isBlank()) {
            UpdateCheckResult.Error("Missing tag_name")
        } else {
            val htmlUrl = json.optString("html_url", "").trim().ifBlank { RELEASES_PAGE_URL }
            val notes = json.optString("body", "").trim()
            val publishedDate = json.optString("published_at", "").trim().take(10)
            var releaseApkUrl: String? = null
            var sha256Url: String? = null
            var officialSha256: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val dl = asset.optString("browser_download_url", "").trim()
                    if (dl.isBlank()) continue
                    if (name.endsWith("-release.apk", ignoreCase = true) && releaseApkUrl == null) {
                        releaseApkUrl = dl
                        officialSha256 = parseOfficialAssetDigest(asset.optString("digest", ""))
                    } else if (name.equals("SHA256SUMS.txt", ignoreCase = true) && sha256Url == null) {
                        sha256Url = dl
                    }
                }
            }
            buildResultForTag(
                tagName = tagName,
                currentVersion = currentVersion,
                htmlUrl = htmlUrl,
                apkUrl = releaseApkUrl,
                sha256Url = sha256Url,
                notes = notes,
                publishedDate = publishedDate,
                officialSha256 = officialSha256,
            )
        }
    } catch (t: Throwable) {
        UpdateCheckResult.Error(t.message?.takeIf { it.isNotBlank() } ?: "Invalid JSON")
    }

    fun parseReleasesLatestHtml(html: String, currentVersion: String): UpdateCheckResult {
        val tag = RELEASE_TAG_REGEX.find(html)?.groupValues?.getOrNull(1)?.trim()
        if (tag.isNullOrBlank()) {
            return UpdateCheckResult.Error("Missing release tag")
        }
        return buildResultForTag(
            tagName = tag,
            currentVersion = currentVersion,
            htmlUrl = "https://github.com/ShintoKosei/Opusetta/releases/tag/$tag",
            apkUrl = "https://github.com/ShintoKosei/Opusetta/releases/download/$tag/Opusetta-$tag-release.apk",
            sha256Url = "https://github.com/ShintoKosei/Opusetta/releases/download/$tag/SHA256SUMS.txt",
            notes = "",
            publishedDate = "",
        )
    }

    private fun buildResultForTag(
        tagName: String,
        currentVersion: String,
        htmlUrl: String,
        apkUrl: String?,
        sha256Url: String?,
        notes: String,
        publishedDate: String,
        officialSha256: String? = null,
    ): UpdateCheckResult = if (isNewerVersion(tagName, currentVersion)) {
        val forceUpdate = notes.contains("[FORCE_UPDATE]", ignoreCase = true)
        val cleanNotes = notes.replace(Regex("""(?i)\[FORCE_UPDATE]"""), "").trim()
        UpdateCheckResult.Available(
            latestTag = tagName,
            currentVersion = currentVersion,
            releaseUrl = htmlUrl,
            apkUrl = apkUrl,
            notes = cleanNotes,
            publishedDate = publishedDate,
            sha256Url = sha256Url,
            forceUpdate = forceUpdate,
            officialSha256 = officialSha256,
        )
    } else {
        UpdateCheckResult.UpToDate(
            currentVersion = currentVersion,
            latestTag = tagName,
        )
    }

    fun parseSha256Sums(raw: String, expectedAssetFileName: String): String? {
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val parts = trimmed.split(Regex("""\s+"""), limit = 2)
            if (parts.size == 2) {
                val hash = parts[0].lowercase()
                val name = parts[1].removePrefix("*").substringAfterLast('/')
                if (hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' } &&
                    name.equals(expectedAssetFileName, ignoreCase = true)
                ) {
                    return hash
                }
            }
        }
        return null
    }

    fun parseOfficialAssetDigest(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        if (!s.startsWith("sha256:", ignoreCase = true)) return null
        val hex = s.substring(7).trim().lowercase()
        return if (hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' }) hex else null
    }

    /**
     * Only permit direct official github.com URLs for SHA256SUMS.txt; never fetch checksums via third-party mirrors.
     */
    fun directOfficialSha256Url(rawShaUrl: String?): String? {
        val cleaned = stripMirrorPrefix(rawShaUrl?.trim().orEmpty())
        if (!cleaned.startsWith("https://github.com/ShintoKosei/Opusetta/releases/download/", ignoreCase = true)) {
            return null
        }
        return cleaned
    }

    fun hasMatchingCertDigest(selfDigests: Set<String>, apkDigests: Set<String>): Boolean =
        selfDigests.isNotEmpty() && apkDigests.isNotEmpty() && selfDigests.any { it in apkDigests }

    fun verifyApkSignatureMatchesSelf(context: Context, apkFile: File): Boolean = runCatching {
        if (!apkFile.isFile) return@runCatching false
        val pm = context.packageManager
        val selfDigests = readPackageCertDigests(pm, context.packageName)
        val apkDigests = readArchiveCertDigests(pm, apkFile.absolutePath)
        hasMatchingCertDigest(selfDigests, apkDigests)
    }.getOrDefault(false)

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Suppress("DEPRECATION")
    private fun readPackageCertDigests(pm: android.content.pm.PackageManager, pkg: String): Set<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
            val si = info.signingInfo ?: return emptySet()
            val sigs = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
            sigs?.map { sha256Hex(it.toByteArray()) }?.toSet().orEmpty()
        } else {
            pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNATURES)
                .signatures?.map { sha256Hex(it.toByteArray()) }?.toSet().orEmpty()
        }
    }

    @Suppress("DEPRECATION")
    private fun readArchiveCertDigests(pm: android.content.pm.PackageManager, archivePath: String): Set<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageArchiveInfo(archivePath, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                ?: return emptySet()
            val si = info.signingInfo ?: return emptySet()
            val sigs = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
            sigs?.map { sha256Hex(it.toByteArray()) }?.toSet().orEmpty()
        } else {
            pm.getPackageArchiveInfo(archivePath, android.content.pm.PackageManager.GET_SIGNATURES)
                ?.signatures?.map { sha256Hex(it.toByteArray()) }?.toSet().orEmpty()
        }
    }

    fun downloadAndVerifyApkWithFailover(
        cacheDir: File,
        available: UpdateCheckResult.Available,
        candidates: List<UpdateMirror>,
        context: Context? = null,
        onState: (UpdateDownloadState) -> Unit,
    ): UpdateDownloadState {
        val list = candidates.filter { it != UpdateMirror.AUTO }.ifEmpty { DEFAULT_MIRROR_ORDER }
        var lastFailed: UpdateDownloadState.Failed = UpdateDownloadState.Failed("Download failed")
        for (mirror in list) {
            val res = downloadAndVerifyApk(
                cacheDir = cacheDir,
                available = available,
                mirror = mirror,
                context = context,
                onState = { st ->
                    if (st !is UpdateDownloadState.Failed) onState(st)
                },
            )
            if (res is UpdateDownloadState.ReadyToInstall) {
                return res
            }
            if (res is UpdateDownloadState.Failed) {
                lastFailed = res
                if (res.message == "SIGNATURE_MISMATCH") {
                    return res.also(onState)
                }
            }
        }
        return lastFailed.also(onState)
    }

    fun downloadAndVerifyApk(
        cacheDir: File,
        available: UpdateCheckResult.Available,
        mirror: UpdateMirror,
        context: Context? = null,
        onState: (UpdateDownloadState) -> Unit,
    ): UpdateDownloadState {
        val rawApkUrl = available.apkUrl ?: return UpdateDownloadState.Failed("No release APK URL")
        val targetUrl = rewriteDownloadUrl(rawApkUrl, mirror)
        val updatesDir = File(cacheDir, "updates").apply { mkdirs() }
        val partFile = File(updatesDir, "Opusetta-update.apk.part")
        val finalFile = File(updatesDir, "Opusetta-update.apk")

        var conn: HttpURLConnection? = null
        return try {
            onState(UpdateDownloadState.Downloading(progress = null, downloadedBytes = 0L, totalBytes = -1L, mirror = mirror))
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "Opusetta-Updater")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return UpdateDownloadState.Failed("HTTP $code").also(onState)
            }
            val total = conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReportMs = 0L

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        output.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        downloaded += read
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastReportMs >= 90L) {
                            lastReportMs = now
                            val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                            onState(UpdateDownloadState.Downloading(frac, downloaded, total, mirror))
                        }
                    }
                }
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            var shaVerified = false
            onState(UpdateDownloadState.Verifying(mirror))
            val expectedAssetName = rawApkUrl.substringAfterLast('/')
            val expectedHash = available.officialSha256 ?: directOfficialSha256Url(available.sha256Url)?.let { officialUrl ->
                fetchSmallText(officialUrl)?.let { parseSha256Sums(it, expectedAssetName) }
            }
            if (expectedHash != null) {
                if (!expectedHash.equals(actualSha, ignoreCase = true)) {
                    partFile.delete()
                    return UpdateDownloadState.Failed("SHA256_MISMATCH").also(onState)
                }
                shaVerified = true
            }
            if (context != null && !verifyApkSignatureMatchesSelf(context, partFile)) {
                partFile.delete()
                return UpdateDownloadState.Failed("SIGNATURE_MISMATCH").also(onState)
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            UpdateDownloadState.ReadyToInstall(finalFile, shaVerified).also(onState)
        } catch (t: Throwable) {
            partFile.delete()
            UpdateDownloadState.Failed(t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName).also(onState)
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchSmallText(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 2_000
                readTimeout = 2_000
                setRequestProperty("User-Agent", "Opusetta-Updater")
            }
            if (conn.responseCode !in 200..299) return null
            conn.inputStream?.use {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    enum class InstallLaunchOutcome {
        LAUNCHED_INSTALLER,
        REQUESTED_PERMISSION,
        SIGNATURE_MISMATCH,
        FAILED,
    }

    fun installApk(context: Context, apkFile: File): InstallLaunchOutcome {
        if (!apkFile.exists()) return InstallLaunchOutcome.FAILED
        if (!verifyApkSignatureMatchesSelf(context, apkFile)) {
            apkFile.delete()
            return InstallLaunchOutcome.SIGNATURE_MISMATCH
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permOk = runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            return if (permOk) InstallLaunchOutcome.REQUESTED_PERMISSION else InstallLaunchOutcome.FAILED
        }
        val launched = runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        return if (launched) InstallLaunchOutcome.LAUNCHED_INSTALLER else InstallLaunchOutcome.FAILED
    }

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latest = parseVersion(latestTag)
        val current = parseVersion(currentVersion)
        val maxLen = maxOf(latest.parts.size, current.parts.size)
        for (i in 0 until maxLen) {
            val l = latest.parts.getOrElse(i) { 0 }
            val c = current.parts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        // Stable release (no pre-release suffix) is newer than a pre-release of the same core version.
        return !latest.preRelease && current.preRelease
    }

    private data class ParsedVersion(val parts: List<Int>, val preRelease: Boolean)

    private fun parseVersion(raw: String): ParsedVersion {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val dashIdx = cleaned.indexOf('-')
        val core = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
        val pre = dashIdx >= 0 && dashIdx < cleaned.lastIndex
        val parts = core.split('.').map { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
        return ParsedVersion(parts = parts, preRelease = pre)
    }
}
