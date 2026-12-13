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
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

data class TileKey(val provider: MapProvider, val z: Int, val x: Int, val y: Int)

data class PlaceSearchResult(
    val displayName: String,
    val shortName: String,
    val lat: Double,
    val lon: Double,
    val badge: String = "",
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
    private const val UA = "Opusetta/2.1 (Android; Contact github.com)"
    private const val MAX_DISK_CACHE_BYTES = 32L * 1024L * 1024L
    private const val FAIL_BACKOFF_MS = 4_000L
    private const val GEO_TIMEOUT_MS = 3_000
    private const val GMS_GEOCODER_TIMEOUT_MS = 2_500L
    private val COORD_QUERY_REGEX = Regex("^\\s*([+-]?\\d{1,2}(?:\\.\\d+)?)\\s*[,，;\\s]+\\s*([+-]?\\d{1,3}(?:\\.\\d+)?)\\s*$")

    private val geoPool = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "Opusetta-geo").apply { isDaemon = true }
    }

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

    fun searchPlace(query: String, isEn: Boolean): List<PlaceSearchResult> =
        searchPlace(
            context = null,
            query = query,
            provider = MapProvider.OSM,
            biasLat = 0.0,
            biasLon = 0.0,
            isEn = isEn,
            limit = 12,
        )

    /**
     * Keyless multi-candidate geocoding aligned to the active [MapProvider] with deterministic
     * fallbacks. All results store pure WGS-84 coordinates (ArcGIS wkid:4326 is already WGS-84
     * and must NEVER be reverse-shifted via gcj02ToWgs84).
     */
    fun searchPlace(
        context: Context?,
        query: String,
        provider: MapProvider,
        biasLat: Double,
        biasLon: Double,
        isEn: Boolean,
        limit: Int = 12,
    ): List<PlaceSearchResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val safeLimit = limit.coerceIn(1, 15)
        return when (provider) {
            MapProvider.OSM -> firstNonEmpty(
                { fetchPhoton(trimmed, biasLat, biasLon, isEn, safeLimit) },
                { fetchNominatim(trimmed, isEn, safeLimit) },
                { fetchArcGis(trimmed, biasLat, biasLon, isEn, safeLimit) },
            )
            MapProvider.GOOGLE -> firstNonEmpty(
                {
                    if (context != null && isGmsGeocoderAvailable(context)) {
                        fetchAndroidGeocoder(context, trimmed, isEn, safeLimit)
                    } else {
                        emptyList()
                    }
                },
                { fetchArcGis(trimmed, biasLat, biasLon, isEn, safeLimit) },
                { fetchPhoton(trimmed, biasLat, biasLon, isEn, safeLimit) },
                { fetchNominatim(trimmed, isEn, safeLimit) },
            )
            MapProvider.AMAP -> firstNonEmpty(
                { fetchArcGis(trimmed, biasLat, biasLon, isEn, safeLimit) },
                { fetchPhoton(trimmed, biasLat, biasLon, isEn, safeLimit) },
                { fetchNominatim(trimmed, isEn, safeLimit) },
                { fetchOpenMeteo(trimmed, isEn, safeLimit) },
            )
            MapProvider.BAIDU -> {
                val primary = fetchArcGis(trimmed, biasLat, biasLon, isEn, safeLimit)
                val expanded = if (primary.size < 3) {
                    val suTerms = fetchBaiduSuggest(trimmed)
                    val topTerm = suTerms.firstOrNull { !it.equals(trimmed, ignoreCase = true) }
                    if (topTerm != null) {
                        val extra = fetchArcGis(topTerm, biasLat, biasLon, isEn, safeLimit)
                        mergeAndDeduplicateResults(null, emptyList(), primary + extra, maxResults = safeLimit)
                    } else {
                        primary
                    }
                } else {
                    primary
                }
                if (expanded.isNotEmpty()) {
                    expanded
                } else {
                    firstNonEmpty(
                        { fetchPhoton(trimmed, biasLat, biasLon, isEn, safeLimit) },
                        { fetchNominatim(trimmed, isEn, safeLimit) },
                        { fetchOpenMeteo(trimmed, isEn, safeLimit) },
                    )
                }
            }
        }
    }

    internal fun firstNonEmpty(vararg providers: () -> List<PlaceSearchResult>): List<PlaceSearchResult> {
        for (p in providers) {
            val hits = try {
                p()
            } catch (_: Throwable) {
                emptyList()
            }
            if (hits.isNotEmpty()) return hits
        }
        return emptyList()
    }

    internal fun parseCoordinateQuery(query: String): PlaceSearchResult? {
        val m = COORD_QUERY_REGEX.matchEntire(query.trim()) ?: return null
        val lat = m.groupValues[1].toDoubleOrNull() ?: return null
        val lon = m.groupValues[2].toDoubleOrNull() ?: return null
        if (lat !in -85.0..85.0 || lon !in -180.0..180.0) return null
        val formatted = String.format(Locale.ROOT, "%.5f, %.5f", lat, lon)
        return PlaceSearchResult(
            displayName = formatted,
            shortName = formatted,
            lat = lat,
            lon = lon,
            badge = "WGS-84",
        )
    }

    internal fun parsePhotonResponse(body: String, limit: Int = 12): List<PlaceSearchResult> {
        if (body.isBlank()) return emptyList()
        return try {
            val features = JSONObject(body).optJSONArray("features") ?: return emptyList()
            buildList {
                for (i in 0 until features.length()) {
                    if (size >= limit) break
                    val feat = features.optJSONObject(i) ?: continue
                    val coords = feat.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                    if (coords.length() < 2) continue
                    // GeoJSON coordinates order is strictly [lon, lat] (WGS-84)
                    val lon = coords.optDouble(0, Double.NaN)
                    val lat = coords.optDouble(1, Double.NaN)
                    if (!lat.isFinite() || !lon.isFinite() || lat !in -85.0..85.0 || lon !in -180.0..180.0) continue
                    val props = feat.optJSONObject("properties") ?: continue
                    val name = props.optString("name", "").trim()
                    val street = props.optString("street", "").trim()
                    val house = props.optString("housenumber", "").trim()
                    val streetFull = listOf(street, house).filter { it.isNotEmpty() }.joinToString(" ")
                    val district = props.optString("district", "").trim()
                        .ifBlank { props.optString("locality", "").trim() }
                    val city = props.optString("city", "").trim()
                        .ifBlank { props.optString("county", "").trim() }
                    val state = props.optString("state", "").trim()
                    val country = props.optString("country", "").trim()
                    val short = name.ifBlank { streetFull.ifBlank { city.ifBlank { state.ifBlank { country } } } }
                    if (short.isBlank()) continue
                    val detailParts = listOf(streetFull, district, city, state, country)
                        .filter { it.isNotBlank() && !it.equals(short, ignoreCase = true) }
                        .distinct()
                    val full = if (detailParts.isNotEmpty()) detailParts.joinToString(", ") else short
                    add(PlaceSearchResult(displayName = full, shortName = short, lat = lat, lon = lon, badge = "Photon"))
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    internal fun parseNominatimResponse(body: String, limit: Int = 12): List<PlaceSearchResult> {
        if (body.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    if (size >= limit) break
                    val o = arr.optJSONObject(i) ?: continue
                    val lat = o.optString("lat").toDoubleOrNull() ?: continue
                    val lon = o.optString("lon").toDoubleOrNull() ?: continue
                    if (lat !in -85.0..85.0 || lon !in -180.0..180.0) continue
                    val full = o.optString("display_name", "").trim()
                    val short = o.optString("name", "").ifBlank { full.substringBefore(',') }.trim()
                    if (short.isNotBlank() && full.isNotBlank()) {
                        add(PlaceSearchResult(displayName = full, shortName = short, lat = lat, lon = lon, badge = "OSM"))
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /**
     * Parses ArcGIS World Geocoding `findAddressCandidates` response.
     * ArcGIS returns spatialReference wkid=4326 (true WGS-84, x=lon, y=lat); never shift via gcj02ToWgs84.
     */
    internal fun parseArcGisResponse(body: String, limit: Int = 12): List<PlaceSearchResult> {
        if (body.isBlank()) return emptyList()
        return try {
            val candidates = JSONObject(body).optJSONArray("candidates") ?: return emptyList()
            buildList {
                for (i in 0 until candidates.length()) {
                    if (size >= limit) break
                    val item = candidates.optJSONObject(i) ?: continue
                    val loc = item.optJSONObject("location") ?: continue
                    val lon = loc.optDouble("x", Double.NaN)
                    val lat = loc.optDouble("y", Double.NaN)
                    if (!lat.isFinite() || !lon.isFinite() || lat !in -85.0..85.0 || lon !in -180.0..180.0) continue
                    val attrs = item.optJSONObject("attributes")
                    val address = item.optString("address", "").trim()
                    val placeName = attrs?.optString("PlaceName", "")?.trim().orEmpty()
                    val shortLabel = attrs?.optString("ShortLabel", "")?.trim().orEmpty()
                    val longLabel = attrs?.optString("LongLabel", "")?.trim().orEmpty()
                    val placeAddr = attrs?.optString("Place_addr", "")?.trim().orEmpty()
                    val city = attrs?.optString("City", "")?.trim().orEmpty()
                    val region = attrs?.optString("Region", "")?.trim().orEmpty()
                    val country = attrs?.optString("Country", "")?.trim().orEmpty()
                    val short = placeName.ifBlank { shortLabel.ifBlank { address.substringBefore(',').trim() } }
                    if (short.isBlank()) continue
                    val fallbackLine = listOf(city, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                    val full = longLabel.ifBlank { placeAddr.ifBlank { address.ifBlank { fallbackLine.ifBlank { short } } } }
                    add(PlaceSearchResult(displayName = full, shortName = short, lat = lat, lon = lon, badge = "ArcGIS"))
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /**
     * Parses Baidu `map.baidu.com/su` JSON `s` array (`city$district$$poi$...`) into clean expanded query strings.
     */
    internal fun parseBaiduSuggestResponse(body: String, limit: Int = 10): List<String> {
        if (body.isBlank()) return emptyList()
        return try {
            val arr = JSONObject(body).optJSONArray("s") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    if (size >= limit) break
                    val raw = arr.optString(i, "").trim()
                    if (raw.isEmpty()) continue
                    val tokens = raw.split('$')
                        .take(4)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.all(Char::isDigit) }
                        .distinct()
                    if (tokens.isNotEmpty()) {
                        add(tokens.joinToString(" "))
                    }
                }
            }.distinct()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    internal fun parseOpenMeteoResponse(body: String, limit: Int = 12): List<PlaceSearchResult> {
        if (body.isBlank()) return emptyList()
        return try {
            val arr = JSONObject(body).optJSONArray("results") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    if (size >= limit) break
                    val o = arr.optJSONObject(i) ?: continue
                    val lat = o.optDouble("latitude", Double.NaN)
                    val lon = o.optDouble("longitude", Double.NaN)
                    if (!lat.isFinite() || !lon.isFinite() || lat !in -85.0..85.0 || lon !in -180.0..180.0) continue
                    val name = o.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val admin2 = o.optString("admin2", "").trim()
                    val admin1 = o.optString("admin1", "").trim()
                    val country = o.optString("country", "").trim()
                    val full = listOf(name, admin2, admin1, country)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    add(PlaceSearchResult(displayName = full, shortName = name, lat = lat, lon = lon, badge = "Open-Meteo"))
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    internal fun mergeAndDeduplicateResults(
        coordHit: PlaceSearchResult?,
        presetHits: List<PlaceSearchResult>,
        remoteHits: List<PlaceSearchResult>,
        maxResults: Int = 15,
    ): List<PlaceSearchResult> {
        val out = ArrayList<PlaceSearchResult>(maxResults)
        val seenCells = HashSet<String>()
        val seenTitleCells = HashSet<String>()

        fun tryAdd(item: PlaceSearchResult) {
            if (out.size >= maxResults) return
            // ~74m spatial grid dedup + normalized title within ~220m cell dedup
            val fineCell = "${(item.lat * 1500.0).roundToInt()},${(item.lon * 1500.0).roundToInt()}"
            val normTitle = item.shortName.trim().lowercase(Locale.ROOT)
            val coarseCell = "$normTitle@${(item.lat * 500.0).roundToInt()},${(item.lon * 500.0).roundToInt()}"
            if (fineCell in seenCells || coarseCell in seenTitleCells) return
            seenCells.add(fineCell)
            seenTitleCells.add(coarseCell)
            out.add(item)
        }

        if (coordHit != null) tryAdd(coordHit)
        presetHits.take(4).forEach(::tryAdd)
        remoteHits.forEach(::tryAdd)
        return out
    }

    private fun fetchHttpText(url: String, referer: String? = null): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = GEO_TIMEOUT_MS
                readTimeout = GEO_TIMEOUT_MS
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/json")
                if (!referer.isNullOrBlank()) {
                    setRequestProperty("Referer", referer)
                }
            }
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchPhoton(query: String, biasLat: Double, biasLon: Double, isEn: Boolean, limit: Int): List<PlaceSearchResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val lang = if (isEn) "en" else "default"
        val bias = if (biasLat != 0.0 || biasLon != 0.0) {
            String.format(Locale.ROOT, "&lat=%.5f&lon=%.5f", biasLat, biasLon)
        } else {
            ""
        }
        val body = fetchHttpText("https://photon.komoot.io/api/?q=$encoded&limit=$limit$bias&lang=$lang") ?: return emptyList()
        return parsePhotonResponse(body, limit)
    }

    private fun fetchNominatim(query: String, isEn: Boolean, limit: Int): List<PlaceSearchResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val lang = if (isEn) "en" else "zh-CN,en"
        val body = fetchHttpText(
            "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=$limit&accept-language=$lang&q=$encoded",
        ) ?: return emptyList()
        return parseNominatimResponse(body, limit)
    }

    private fun fetchArcGis(query: String, biasLat: Double, biasLon: Double, isEn: Boolean, limit: Int): List<PlaceSearchResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val langCode = if (isEn) "EN" else "ZH"
        val bias = if (biasLat != 0.0 || biasLon != 0.0) {
            String.format(Locale.ROOT, "&location=%.5f,%.5f", biasLon, biasLat)
        } else {
            ""
        }
        val url = "https://geocode.arcgis.com/arcgis/rest/services/World/GeocodeServer/findAddressCandidates" +
            "?f=json&SingleLine=$encoded$bias&maxLocations=$limit" +
            "&outFields=PlaceName,LongLabel,ShortLabel,Place_addr,City,Region,Country&langCode=$langCode"
        val body = fetchHttpText(url) ?: return emptyList()
        return parseArcGisResponse(body, limit)
    }

    private fun fetchBaiduSuggest(query: String): List<String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = fetchHttpText(
            url = "https://map.baidu.com/su?wd=$encoded&cid=1&type=0&newmap=1",
            referer = "https://map.baidu.com/",
        ) ?: return emptyList()
        return parseBaiduSuggestResponse(body, limit = 10)
    }

    private fun fetchOpenMeteo(query: String, isEn: Boolean, limit: Int): List<PlaceSearchResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val lang = if (isEn) "en" else "zh"
        val body = fetchHttpText(
            "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=$limit&language=$lang&format=json",
        ) ?: return emptyList()
        return parseOpenMeteoResponse(body, limit)
    }

    private fun isGmsGeocoderAvailable(context: Context): Boolean {
        if (!Geocoder.isPresent()) return false
        return try {
            context.packageManager.getPackageInfo("com.google.android.gms", 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun fetchAndroidGeocoder(context: Context, query: String, isEn: Boolean, limit: Int): List<PlaceSearchResult> {
        val locale = if (isEn) Locale.ENGLISH else Locale.SIMPLIFIED_CHINESE
        val geocoder = Geocoder(context.applicationContext ?: context, locale)
        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val latch = CountDownLatch(1)
            val resultRef = java.util.concurrent.atomic.AtomicReference<List<Address>>(emptyList())
            try {
                geocoder.getFromLocationName(
                    query,
                    limit,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addrs: MutableList<Address>) {
                            resultRef.set(addrs)
                            latch.countDown()
                        }

                        override fun onError(errorMessage: String?) {
                            latch.countDown()
                        }
                    },
                )
                latch.await(GMS_GEOCODER_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                resultRef.get()
            } catch (_: Throwable) {
                emptyList()
            }
        } else {
            val future = geoPool.submit(Callable {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, limit).orEmpty()
            })
            try {
                future.get(GMS_GEOCODER_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            } catch (_: Throwable) {
                future.cancel(true)
                emptyList()
            }
        }
        return buildList {
            for (addr in addresses) {
                if (size >= limit) break
                if (!addr.hasLatitude() || !addr.hasLongitude()) continue
                val lat = addr.latitude
                val lon = addr.longitude
                if (lat !in -85.0..85.0 || lon !in -180.0..180.0) continue
                val line0 = if (addr.maxAddressLineIndex >= 0) addr.getAddressLine(0).orEmpty().trim() else ""
                val short = addr.featureName?.trim().orEmpty()
                    .ifBlank { addr.locality?.trim().orEmpty() }
                    .ifBlank { addr.adminArea?.trim().orEmpty() }
                    .ifBlank { line0.substringBefore(',').trim() }
                if (short.isBlank()) continue
                val full = line0.ifBlank {
                    listOfNotNull(addr.subLocality, addr.locality, addr.adminArea, addr.countryName)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .joinToString(", ")
                        .ifBlank { short }
                }
                add(PlaceSearchResult(displayName = full, shortName = short, lat = lat, lon = lon, badge = "Google"))
            }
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
