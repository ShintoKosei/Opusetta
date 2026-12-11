package io.github.shintokosei.opusetta.data

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class Available(
        val latestTag: String,
        val currentVersion: String,
        val releaseUrl: String,
        val apkUrl: String?,
        val notes: String,
        val publishedDate: String,
    ) : UpdateCheckResult

    data class UpToDate(
        val currentVersion: String,
        val latestTag: String,
    ) : UpdateCheckResult

    data class Error(val message: String) : UpdateCheckResult
}

object UpdateChecker {
    const val RELEASES_PAGE_URL = "https://github.com/ShintoKosei/Opusetta/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/ShintoKosei/Opusetta/releases/latest"

    fun check(currentVersion: String): UpdateCheckResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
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
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val dl = asset.optString("browser_download_url", "").trim()
                    if (name.endsWith("-release.apk", ignoreCase = true) && dl.isNotBlank()) {
                        releaseApkUrl = dl
                        break
                    }
                }
            }
            if (isNewerVersion(tagName, currentVersion)) {
                UpdateCheckResult.Available(
                    latestTag = tagName,
                    currentVersion = currentVersion,
                    releaseUrl = htmlUrl,
                    apkUrl = releaseApkUrl,
                    notes = notes,
                    publishedDate = publishedDate,
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestTag = tagName,
                )
            }
        }
    } catch (t: Throwable) {
        UpdateCheckResult.Error(t.message?.takeIf { it.isNotBlank() } ?: "Invalid JSON")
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
