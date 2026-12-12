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
import android.graphics.Bitmap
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class TileKey(val provider: MapProvider, val z: Int, val x: Int, val y: Int)

data class PlaceSearchResult(
    val displayName: String,
    val shortName: String,
    val lat: Double,
    val lon: Double,
)

sealed interface MapPingState {
    data object Idle : MapPingState
    data object Testing : MapPingState
    data class Ready(val latencyMs: Long) : MapPingState
    data object Failed : MapPingState
}

/**
 * Two-tier (L1 memory + L2 disk) priority-scheduled raster tile loader & provider ping prober
 * for pure Compose Canvas map rendering (zero AndroidView/WebView).
 */
object MapTileLoader {
    private const val UA = "Opusetta/1.9 (Android; Contact github.com)"
    private const val MAX_DISK_CACHE_BYTES = 32L * 1024L * 1024L
    private const val FAIL_BACKOFF_MS = 4_000L

    private val cache = object : LruCache<TileKey, ImageBitmap>(180) {}
    private val inFlight = ConcurrentHashMap.newKeySet<TileKey>()
    private val failedAt = ConcurrentHashMap<TileKey, Long>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val revisionScheduled = AtomicBoolean(false)
    private val viewportGen = AtomicInteger(0)
    private val taskSeq = AtomicLong(0L)
    private val diskWrites = AtomicInteger(0)

    @Volatile
    private var diskCacheDir: File? = null

    private val lastProbeMs = ConcurrentHashMap<MapProvider, Long>()

    private val diskPool = Executors.newFixedThreadPool(4) { r ->
        Thread(r, "Opusetta-tile-disk").apply { isDaemon = true }
    }

    private val netPool = ThreadPoolExecutor(
        8,
        8,
        30L,
        TimeUnit.SECONDS,
        PriorityBlockingQueue(),
        { r -> Thread(r, "Opusetta-tile-net").apply { isDaemon = true } },
    ).apply { allowCoreThreadTimeOut(true) }

    var revision by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        val root = context.applicationContext.cacheDir
        val dir = File(root, "map_tiles_v2")
        if (!dir.exists()) dir.mkdirs()
        diskCacheDir = dir
        // Clean up legacy v1 tile cache (which cached no-label / blank AMap tiles).
        val legacy = File(root, "map_tiles")
        if (legacy.exists()) {
            diskPool.execute {
                try {
                    legacy.deleteRecursively()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun nextViewportGeneration(): Int = viewportGen.incrementAndGet()

    private fun scheduleRevisionBump() {
        if (revisionScheduled.compareAndSet(false, true)) {
            mainHandler.postDelayed({
                revisionScheduled.set(false)
                revision++
            }, 16L)
        }
    }

    fun getCached(provider: MapProvider, z: Int, x: Int, y: Int): ImageBitmap? =
        cache.get(TileKey(provider, z, x, y))

    fun getOrFetch(
        provider: MapProvider,
        z: Int,
        x: Int,
        y: Int,
        priorityScore: Int = 0,
        generation: Int = viewportGen.get(),
    ): ImageBitmap? {
        val key = TileKey(provider, z, x, y)
        cache.get(key)?.let { return it }
        val lastFail = failedAt[key]
        if (lastFail != null && System.currentTimeMillis() - lastFail < FAIL_BACKOFF_MS) return null
        if (!inFlight.add(key)) return null

        val urlStr = MapCoords.tileUrl(provider, z, x, y)
        if (urlStr == null) {
            inFlight.remove(key)
            return null
        }

        val diskFile = tileCacheFile(key)
        if (diskFile != null && diskFile.isFile && diskFile.length() > 0L) {
            diskPool.execute {
                try {
                    val bmp = decodeTileFile(diskFile)
                    if (bmp != null) {
                        cache.put(key, bmp.asImageBitmap())
                        failedAt.remove(key)
                        diskFile.setLastModified(System.currentTimeMillis())
                        scheduleRevisionBump()
                        return@execute
                    } else {
                        diskFile.delete()
                    }
                } catch (_: Throwable) {
                    // Fall through to network fetch.
                }
                enqueueNetworkFetch(key, urlStr, diskFile, priorityScore, generation)
            }
            return null
        }

        enqueueNetworkFetch(key, urlStr, diskFile, priorityScore, generation)
        return null
    }

    private fun resolveFetchCandidates(key: TileKey): List<Pair<MapProvider, String>> {
        // AMap public raster tiles only cover overseas regions up to z=9 (returning 179B blank tiles at z>=10).
        // Outside China, AMap & Google/OSM share identical Web Mercator tile coordinates, so seamlessly fall back.
        if (key.provider == MapProvider.AMAP && key.z >= 10 && MapCoords.isTileOutOfChina(key.z, key.x, key.y)) {
            val googleMs = lastProbeMs[MapProvider.GOOGLE]
            val osmMs = lastProbeMs[MapProvider.OSM]
            val order = if (osmMs != null && (googleMs == null || osmMs < googleMs)) {
                listOf(MapProvider.OSM, MapProvider.GOOGLE)
            } else {
                listOf(MapProvider.GOOGLE, MapProvider.OSM)
            }
            return order.mapNotNull { p -> MapCoords.tileUrl(p, key.z, key.x, key.y)?.let { p to it } }
        }
        val primary = MapCoords.tileUrl(key.provider, key.z, key.x, key.y) ?: return emptyList()
        return listOf(key.provider to primary)
    }

    private fun enqueueNetworkFetch(
        key: TileKey,
        urlStr: String,
        diskFile: File?,
        priorityScore: Int,
        generation: Int,
    ) {
        val candidates = resolveFetchCandidates(key).ifEmpty { listOf(key.provider to urlStr) }
        val task = PrioritizedTileTask(
            generation = generation,
            priorityScore = priorityScore,
            seq = taskSeq.incrementAndGet(),
        ) {
            // Skip stale off-screen requests when user has already panned/zoomed further.
            if (viewportGen.get() - generation > 4) {
                inFlight.remove(key)
                return@PrioritizedTileTask
            }
            var loaded = false
            try {
                for ((fetchProvider, fetchUrl) in candidates) {
                    var conn: HttpURLConnection? = null
                    try {
                        conn = openTileConnection(fetchUrl, fetchProvider, connectMs = 4_000, readMs = 5_000)
                        if (conn.responseCode in 200..299) {
                            val bytes = conn.inputStream.use { input ->
                                val out = ByteArrayOutputStream(16_384)
                                val buf = ByteArray(8_192)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    out.write(buf, 0, n)
                                }
                                out.toByteArray()
                            }
                            val bmp = decodeTileBytes(bytes)
                            if (bmp != null) {
                                cache.put(key, bmp.asImageBitmap())
                                failedAt.remove(key)
                                scheduleRevisionBump()
                                if (diskFile != null && bytes.isNotEmpty()) {
                                    writeDiskCacheAsync(diskFile, bytes)
                                }
                                loaded = true
                                break
                            }
                        }
                    } catch (_: Throwable) {
                        // Try next fallback candidate if available.
                    } finally {
                        conn?.disconnect()
                    }
                }
                if (!loaded) {
                    failedAt[key] = System.currentTimeMillis()
                }
            } finally {
                inFlight.remove(key)
            }
        }
        netPool.execute(task)
    }

    private fun openTileConnection(
        urlStr: String,
        provider: MapProvider,
        connectMs: Int,
        readMs: Int,
    ): HttpURLConnection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
        connectTimeout = connectMs
        readTimeout = readMs
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", UA)
        setRequestProperty("Accept", "image/webp,image/png,image/*,*/*;q=0.8")
        setRequestProperty("Accept-Encoding", "identity")
        setRequestProperty("Connection", "keep-alive")
        if (provider == MapProvider.BAIDU) {
            setRequestProperty("Referer", "https://map.baidu.com/")
        } else if (provider == MapProvider.AMAP) {
            setRequestProperty("Referer", "https://ditu.amap.com/")
        }
    }

    private fun decodeTileBytes(bytes: ByteArray): Bitmap? {
        if (bytes.isEmpty()) return null
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeTileFile(file: File): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun tileCacheFile(key: TileKey): File? {
        val dir = diskCacheDir ?: return null
        return File(dir, "${key.provider.name.lowercase()}_${key.z}_${key.x}_${key.y}.tile")
    }

    private fun writeDiskCacheAsync(target: File, bytes: ByteArray) {
        diskPool.execute {
            try {
                target.parentFile?.mkdirs()
                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(target)) {
                    target.writeBytes(bytes)
                    tmp.delete()
                }
                if (diskWrites.incrementAndGet() % 40 == 0) {
                    trimDiskCacheIfNeeded()
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun trimDiskCacheIfNeeded() {
        val dir = diskCacheDir ?: return
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_CACHE_BYTES) return
        val targetBytes = (MAX_DISK_CACHE_BYTES * 3L) / 4L
        for (f in files.sortedBy { it.lastModified() }) {
            if (total <= targetBytes) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    /**
     * Measures real end-to-end RTT (ms) against a tiny z=4 tile on [provider].
     * Returns latency in milliseconds on HTTP 2xx, or null if unreachable/timeout.
     */
    fun probeProviderPing(provider: MapProvider): Long? {
        val urlStr = probeUrl(provider) ?: return null
        var conn: HttpURLConnection? = null
        return try {
            val startNs = System.nanoTime()
            conn = openTileConnection(urlStr, provider, connectMs = 3_500, readMs = 3_500)
            val code = conn.responseCode
            // Drain tiny response to keep connection reusable & confirm body readability.
            try {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.use { s ->
                    val buf = ByteArray(2048)
                    while (s.read(buf) > 0) {
                        // discard
                    }
                }
            } catch (_: Throwable) {
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            if (code in 200..299) {
                lastProbeMs[provider] = elapsedMs
                elapsedMs
            } else {
                lastProbeMs.remove(provider)
                null
            }
        } catch (_: Throwable) {
            lastProbeMs.remove(provider)
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun probeUrl(provider: MapProvider): String? {
        val (tx, ty) = MapCoords.wgs84ToWorldTileUnits(35.0, 110.0, 4, provider)
        return MapCoords.tileUrl(provider, 4, kotlin.math.floor(tx).toInt(), kotlin.math.floor(ty).toInt())
    }

    fun selectFastestProvider(
        pings: Map<MapProvider, MapPingState>,
        preferGlobal: Boolean = false,
    ): MapProvider? {
        if (preferGlobal) {
            val globalBest = listOf(MapProvider.GOOGLE, MapProvider.OSM)
                .mapNotNull { p -> (pings[p] as? MapPingState.Ready)?.let { p to it.latencyMs } }
                .minByOrNull { it.second }
                ?.first
            if (globalBest != null) return globalBest
        }
        return pings.entries
            .mapNotNull { (provider, state) ->
                (state as? MapPingState.Ready)?.let { provider to it.latencyMs }
            }
            .minByOrNull { it.second }
            ?.first
    }

    fun clearFailures() {
        failedAt.clear()
        scheduleRevisionBump()
    }

    fun refreshAll() {
        cache.evictAll()
        failedAt.clear()
        diskPool.execute {
            try {
                diskCacheDir?.listFiles()?.forEach { it.delete() }
            } catch (_: Throwable) {
            }
        }
        scheduleRevisionBump()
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
                connectTimeout = 5_000
                readTimeout = 5_000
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

    private class PrioritizedTileTask(
        val generation: Int,
        val priorityScore: Int,
        val seq: Long,
        private val action: () -> Unit,
    ) : Runnable, Comparable<PrioritizedTileTask> {
        override fun run() = action()

        override fun compareTo(other: PrioritizedTileTask): Int {
            // Newer viewport generations always run before older ones; within the same viewport, closer to center first.
            val genCmp = other.generation.compareTo(this.generation)
            if (genCmp != 0) return genCmp
            val prioCmp = this.priorityScore.compareTo(other.priorityScore)
            if (prioCmp != 0) return prioCmp
            return this.seq.compareTo(other.seq)
        }
    }
}
