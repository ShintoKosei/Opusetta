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

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt

enum class MapProvider {
    AMAP,
    BAIDU,
    GOOGLE,
    OSM;

    val minZoom: Int get() = if (this == BAIDU) 3 else 2
    val maxZoom: Int get() = when (this) {
        AMAP, BAIDU -> 18
        GOOGLE -> 19
        OSM -> 18
    }

    fun crsTag(): String = when (this) {
        AMAP -> "GCJ-02"
        BAIDU -> "BD-09"
        GOOGLE -> "WGS-84 / GCJ-02"
        OSM -> "WGS-84"
    }
}

enum class CoordSystem { WGS84, GCJ02, BD09 }

data class LatLon(val lat: Double, val lon: Double)

/**
 * Pure Kotlin coordinate converter & tile projection engine supporting:
 * - WGS-84 (standard GPS & OpenStreetMap)
 * - GCJ-02 (AMap & Google Maps mainland China street tiles)
 * - BD-09 & BD-09MC (Baidu Maps tile projection)
 */
object MapCoords {
    private const val A = 6378245.0
    private const val EE = 0.00669342162296594323
    private const val X_PI = PI * 3000.0 / 180.0

    fun isOutOfChina(lat: Double, lon: Double): Boolean =
        lon < 72.004 || lon > 137.8347 || lat < 0.8293 || lat > 55.8271

    fun wgs84ToGcj02(lat: Double, lon: Double): LatLon {
        if (isOutOfChina(lat, lon)) return LatLon(lat, lon)
        var dLat = transformLat(lon - 105.0, lat - 35.0)
        var dLon = transformLon(lon - 105.0, lat - 35.0)
        val radLat = lat / 180.0 * PI
        var magic = sin(radLat)
        magic = 1.0 - EE * magic * magic
        val sqrtMagic = sqrt(magic)
        dLat = (dLat * 180.0) / ((A * (1.0 - EE)) / (magic * sqrtMagic) * PI)
        dLon = (dLon * 180.0) / (A / sqrtMagic * cos(radLat) * PI)
        return LatLon(lat + dLat, lon + dLon)
    }

    /** High-precision iterative GCJ-02 -> WGS-84 inversion (< 0.1m residual error). */
    fun gcj02ToWgs84(gcjLat: Double, gcjLon: Double): LatLon {
        if (isOutOfChina(gcjLat, gcjLon)) return LatLon(gcjLat, gcjLon)
        var wLat = gcjLat
        var wLon = gcjLon
        repeat(6) {
            val projected = wgs84ToGcj02(wLat, wLon)
            val dLat = projected.lat - gcjLat
            val dLon = projected.lon - gcjLon
            wLat -= dLat
            wLon -= dLon
            if (abs(dLat) < 1e-8 && abs(dLon) < 1e-8) return LatLon(wLat, wLon)
        }
        return LatLon(wLat, wLon)
    }

    fun gcj02ToBd09(gcjLat: Double, gcjLon: Double): LatLon {
        val z = sqrt(gcjLon * gcjLon + gcjLat * gcjLat) + 0.00002 * sin(gcjLat * X_PI)
        val theta = atan2(gcjLat, gcjLon) + 0.000003 * cos(gcjLon * X_PI)
        val bdLon = z * cos(theta) + 0.0065
        val bdLat = z * sin(theta) + 0.006
        return LatLon(bdLat, bdLon)
    }

    fun bd09ToGcj02(bdLat: Double, bdLon: Double): LatLon {
        val x = bdLon - 0.0065
        val y = bdLat - 0.006
        val z = sqrt(x * x + y * y) - 0.00002 * sin(y * X_PI)
        val theta = atan2(y, x) - 0.000003 * cos(x * X_PI)
        return LatLon(z * sin(theta), z * cos(theta))
    }

    fun wgs84ToBd09(lat: Double, lon: Double): LatLon {
        val gcj = wgs84ToGcj02(lat, lon)
        return gcj02ToBd09(gcj.lat, gcj.lon)
    }

    fun bd09ToWgs84(bdLat: Double, bdLon: Double): LatLon {
        val gcj = bd09ToGcj02(bdLat, bdLon)
        return gcj02ToWgs84(gcj.lat, gcj.lon)
    }

    fun toWgs84(lat: Double, lon: Double, from: CoordSystem): LatLon = when (from) {
        CoordSystem.WGS84 -> LatLon(lat, lon)
        CoordSystem.GCJ02 -> gcj02ToWgs84(lat, lon)
        CoordSystem.BD09 -> bd09ToWgs84(lat, lon)
    }

    private fun transformLat(x: Double, y: Double): Double {
        var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(y * PI) + 40.0 * sin(y / 3.0 * PI)) * 2.0 / 3.0
        ret += (160.0 * sin(y / 12.0 * PI) + 320.0 * sin(y * PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLon(x: Double, y: Double): Double {
        var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(x * PI) + 40.0 * sin(x / 3.0 * PI)) * 2.0 / 3.0
        ret += (150.0 * sin(x / 12.0 * PI) + 300.0 * sin(x / 30.0 * PI)) * 2.0 / 3.0
        return ret
    }

    // -------------------------------------------------------------------------
    // Baidu BD-09 <-> BD-09MC (Baidu Mercator) 6-band polynomial projection
    // -------------------------------------------------------------------------
    private val LLBAND = doubleArrayOf(75.0, 60.0, 45.0, 30.0, 15.0, 0.0)
    private val MCBAND = doubleArrayOf(12890594.86, 8362377.87, 5591021.0, 3481989.83, 1678043.12, 0.0)

    private val LL2MC = arrayOf(
        doubleArrayOf(-0.0015702102444, 111320.7020616939, 1704480524535203.0, -10338987376042340.0, 26112667856603880.0, -35149669176653700.0, 26595700718403920.0, -10725012454188240.0, 1800819912950474.0, 82.5),
        doubleArrayOf(8.277824516172526e-4, 111320.7020463578, 647795574.6671607, -4082003173.641316, 10774905663.51142, -15171875531.51559, 12053065338.62167, -5124939663.577472, 913311935.9512032, 67.5),
        doubleArrayOf(0.00337398766765, 111320.7020202162, 4481351.045890365, -23393751.19931662, 79682215.47186455, -115964993.2797253, 97236711.15602145, -43661946.33752821, 8477230.501135234, 52.5),
        doubleArrayOf(0.00220636496208, 111320.7020209128, 51751.86112841131, 3796837.749470245, 992013.7397791013, -1221952.21711287, 1340652.697009075, -620943.6990984312, 144416.9293806241, 37.5),
        doubleArrayOf(-3.441963504368392e-4, 111320.7020576856, 278.2353980772752, 2485758.690035394, 6070.750963243378, 54821.18345352118, 9540.606633304236, -2710.55326746645, 1405.483844121726, 22.5),
        doubleArrayOf(-3.218135878613132e-4, 111320.7020701615, 0.00369383431289, 823725.6402795718, 0.46104986909093, 2351.343141331292, 1.58060784298199, 8.77738589078284, 0.37238884252424, 7.45),
    )

    private val MC2LL = arrayOf(
        doubleArrayOf(1.410526172116255e-8, 8.98305509648872e-6, -1.9939833816331, 200.9824383106796, -187.2403703815547, 91.6087516669843, -23.38765649603339, 2.57121317296198, -0.03801003308653, 17337981.2),
        doubleArrayOf(-7.435856389565537e-9, 8.983055097726239e-6, -0.78625201886289, 96.32687599759846, -1.85204757529826, -59.36935905485877, 47.40033549296737, -16.50741931063887, 2.28786674699375, 10260144.86),
        doubleArrayOf(-3.030883460898826e-8, 8.98305509983578e-6, 0.30071316287616, 59.74293618442277, 7.357984074871, -25.38371002664745, 13.45380521110908, -3.29883767235584, 0.32710905363475, 6856817.37),
        doubleArrayOf(-1.981981304930552e-8, 8.983055099779535e-6, 0.03278182852591, 40.31678527705744, 0.65659298677277, -4.44255534477492, 0.85341911805263, 0.12923347998204, -0.04625736007561, 4482777.06),
        doubleArrayOf(3.09191371068437e-9, 8.983055096812155e-6, 6.995724062e-5, 23.10934304144901, -2.3663490511e-4, -0.6321817810242, -0.00663494467273, 0.03430082397953, -0.00466043876332, 2555164.4),
        doubleArrayOf(2.890871144776878e-9, 8.983055095805407e-6, -3.068298e-8, 7.47137025468032, -3.53937994e-6, -0.02145144861037, -1.234426596e-5, 1.0322952773e-4, -3.23890364e-6, 826088.5),
    )

    private fun evalBaiduPoly(x: Double, y: Double, c: DoubleArray): Pair<Double, Double> {
        val outX = c[0] + c[1] * abs(x)
        val cC = abs(y) / c[9]
        val outY = c[2] + c[3] * cC + c[4] * cC * cC + c[5] * cC.pow(3) +
            c[6] * cC.pow(4) + c[7] * cC.pow(5) + c[8] * cC.pow(6)
        return (if (x < 0) -outX else outX) to (if (y < 0) -outY else outY)
    }

    fun bd09ToMercator(bdLat: Double, bdLon: Double): Pair<Double, Double> {
        val lon = ((bdLon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        val lat = bdLat.coerceIn(-74.0, 74.0)
        val absLat = abs(lat)
        var coef = LL2MC.last()
        for (i in LLBAND.indices) {
            if (absLat >= LLBAND[i]) {
                coef = LL2MC[i]
                break
            }
        }
        return evalBaiduPoly(lon, lat, coef)
    }

    fun mercatorToBd09(mcX: Double, mcY: Double): LatLon {
        val absY = abs(mcY)
        var coef = MC2LL.last()
        for (i in MCBAND.indices) {
            if (absY >= MCBAND[i]) {
                coef = MC2LL[i]
                break
            }
        }
        val (lon, lat) = evalBaiduPoly(mcX, mcY, coef)
        return LatLon(lat.coerceIn(-85.0, 85.0), ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0)
    }

    // -------------------------------------------------------------------------
    // Unified world-pixel <-> WGS-84 projection across all 4 providers
    // -------------------------------------------------------------------------
    fun wgs84ToWorldTileUnits(wgsLat: Double, wgsLon: Double, zoom: Int, provider: MapProvider): Pair<Double, Double> {
        return when (provider) {
            MapProvider.BAIDU -> {
                val bd = wgs84ToBd09(wgsLat, wgsLon)
                val (mcX, mcY) = bd09ToMercator(bd.lat, bd.lon)
                val tileSpan = 256.0 * 2.0.pow(18 - zoom)
                // Y inverted for screen-down Canvas coordinates
                (mcX / tileSpan) to (-mcY / tileSpan)
            }
            MapProvider.AMAP, MapProvider.GOOGLE -> {
                val gcj = wgs84ToGcj02(wgsLat, wgsLon)
                webMercatorToTileUnits(gcj.lat, gcj.lon, zoom)
            }
            MapProvider.OSM -> webMercatorToTileUnits(wgsLat, wgsLon, zoom)
        }
    }

    fun worldTileUnitsToWgs84(tx: Double, ty: Double, zoom: Int, provider: MapProvider): LatLon {
        return when (provider) {
            MapProvider.BAIDU -> {
                val tileSpan = 256.0 * 2.0.pow(18 - zoom)
                val bd = mercatorToBd09(tx * tileSpan, -ty * tileSpan)
                bd09ToWgs84(bd.lat, bd.lon)
            }
            MapProvider.AMAP, MapProvider.GOOGLE -> {
                val gcj = tileUnitsToWebMercator(tx, ty, zoom)
                gcj02ToWgs84(gcj.lat, gcj.lon)
            }
            MapProvider.OSM -> tileUnitsToWebMercator(tx, ty, zoom)
        }
    }

    private fun webMercatorToTileUnits(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val n = 2.0.pow(zoom)
        val x = (lon + 180.0) / 360.0 * n
        val latRad = clampedLat * PI / 180.0
        val y = (1.0 - ln(kotlin.math.tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
        return x to y
    }

    private fun tileUnitsToWebMercator(tx: Double, ty: Double, zoom: Int): LatLon {
        val n = 2.0.pow(zoom)
        val wrappedX = ((tx % n) + n) % n
        val clampedY = ty.coerceIn(0.0, n)
        val lon = wrappedX / n * 360.0 - 180.0
        val latRad = atan(sinh(PI * (1.0 - 2.0 * clampedY / n)))
        val lat = latRad * 180.0 / PI
        return LatLon(lat.coerceIn(-85.0511, 85.0511), lon)
    }

    fun isTileOutOfChina(zoom: Int, gridX: Int, gridY: Int): Boolean {
        val n = 1 shl zoom
        if (gridY < 0 || gridY >= n) return true
        val wrappedX = ((gridX % n) + n) % n
        val center = tileUnitsToWebMercator(wrappedX + 0.5, gridY + 0.5, zoom)
        return isOutOfChina(center.lat, center.lon)
    }

    /**
     * Converts a Canvas tile grid index `(gridX, gridY)` (where `gridY` increases downward)
     * into the provider's tile URL, or null if out of vertical bounds.
     */
    fun tileUrl(provider: MapProvider, zoom: Int, gridX: Int, gridY: Int): String? {
        if (provider == MapProvider.BAIDU) {
            // Baidu Y goes north: screen gridY in [y, y+1] corresponds to Baidu tileY = -gridY - 1
            val baiduX = gridX
            val baiduY = -gridY - 1
            val sub = abs(baiduX + baiduY) % 4
            val fx = if (baiduX < 0) "M${-baiduX}" else "$baiduX"
            val fy = if (baiduY < 0) "M${-baiduY}" else "$baiduY"
            return "https://maponline$sub.bdimg.com/tile/?qt=vtile&x=$fx&y=$fy&z=$zoom&styles=pl&scaler=2&udt=20240101"
        }
        val n = 1 shl zoom
        if (gridY < 0 || gridY >= n) return null
        val x = ((gridX % n) + n) % n
        val y = gridY
        return when (provider) {
            MapProvider.AMAP -> {
                val sub = (abs(x + y) % 4) + 1
                // webrd0x + style=8 includes full Chinese street/POI/metro labels (wprd + scl=2 strips all labels)
                "https://webrd0$sub.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x=$x&y=$y&z=$zoom"
            }
            MapProvider.GOOGLE -> {
                val sub = abs(x + y) % 4
                // scale=2 returns crisp 512x512 HD Retina tiles (verified HTTP 200 image/png)
                "https://mt$sub.google.com/vt/lyrs=m&hl=zh-CN&scale=2&x=$x&y=$y&z=$zoom"
            }
            MapProvider.OSM -> "https://tile.openstreetmap.org/$zoom/$x/$y.png"
            MapProvider.BAIDU -> null
        }
    }
}
