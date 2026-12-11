package io.github.shintokosei.opusetta.data

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

data class TileKey(val provider: MapProvider, val z: Int, val x: Int, val y: Int)

data class PlaceSearchResult(
    val displayName: String,
    val shortName: String,
    val lat: Double,
    val lon: Double,
)

/**
 * Lightweight zero-API-key raster tile cache + Nominatim geocoder for pure Compose Canvas map rendering.
 * Avoids AndroidView/WebView completely so Android 16 libhwui LayerBackdrop never crashes.
 */
object MapTileLoader {
    private const val UA = "Opusetta/1.3 (Android; Contact github.com)"
    private val cache = object : LruCache<TileKey, ImageBitmap>(110) {}
    private val inFlight = ConcurrentHashMap.newKeySet<TileKey>()
    private val failedAt = ConcurrentHashMap<TileKey, Long>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pool = Executors.newFixedThreadPool(4) { r ->
        Thread(r, "Opusetta-map-tile").apply { isDaemon = true }
    }

    var revision by mutableIntStateOf(0)
        private set

    private fun bumpRevision() {
        mainHandler.post { revision++ }
    }

    fun getOrFetch(provider: MapProvider, z: Int, x: Int, y: Int): ImageBitmap? {
        val key = TileKey(provider, z, x, y)
        cache.get(key)?.let { return it }
        val lastFail = failedAt[key]
        if (lastFail != null && System.currentTimeMillis() - lastFail < 8_000L) return null
        if (!inFlight.add(key)) return null

        val urlStr = MapCoords.tileUrl(provider, z, x, y)
        if (urlStr == null) {
            inFlight.remove(key)
            return null
        }

        pool.execute {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", UA)
                    if (provider == MapProvider.BAIDU) {
                        setRequestProperty("Referer", "https://map.baidu.com/")
                    } else if (provider == MapProvider.AMAP) {
                        setRequestProperty("Referer", "https://ditu.amap.com/")
                    }
                }
                if (conn.responseCode in 200..299) {
                    val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    if (bmp != null) {
                        cache.put(key, bmp.asImageBitmap())
                        failedAt.remove(key)
                        bumpRevision()
                    } else {
                        failedAt[key] = System.currentTimeMillis()
                    }
                } else {
                    failedAt[key] = System.currentTimeMillis()
                }
            } catch (_: Throwable) {
                failedAt[key] = System.currentTimeMillis()
            } finally {
                conn?.disconnect()
                inFlight.remove(key)
            }
        }
        return null
    }

    fun clearFailures() {
        failedAt.clear()
        bumpRevision()
    }

    fun refreshAll() {
        cache.evictAll()
        failedAt.clear()
        bumpRevision()
    }

    fun searchPlace(query: String, isEn: Boolean): List<PlaceSearchResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        var conn: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val lang = if (isEn) "en" else "zh-CN,en"
            val url = "https://nominatim.openstreetmap.org/search?format=json&limit=5&accept-language=$lang&q=$encoded"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", UA)
            }
            if (conn.responseCode !in 200..299) return emptyList()
            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val lat = o.optString("lat").toDoubleOrNull() ?: continue
                    val lon = o.optString("lon").toDoubleOrNull() ?: continue
                    val full = o.optString("display_name", "").trim()
                    val short = o.optString("name", "").ifBlank { full.substringBefore(',') }.trim()
                    if (full.isNotBlank()) {
                        add(PlaceSearchResult(displayName = full, shortName = short, lat = lat, lon = lon))
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }
}
