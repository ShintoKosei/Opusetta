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

import io.github.shintokosei.opusetta.data.CoordSystem
import io.github.shintokosei.opusetta.data.IpGeo
import io.github.shintokosei.opusetta.data.MapCoords
import io.github.shintokosei.opusetta.data.MapPingState
import io.github.shintokosei.opusetta.data.MapProvider
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.model.BuiltInDevices
import io.github.shintokosei.opusetta.model.Identifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class V13FeaturesTest {
    @Test
    fun gcj02AndBd09RoundTripInsideChinaAccurate() {
        val bjLat = 39.9042
        val bjLon = 116.4074

        val gcj = MapCoords.wgs84ToGcj02(bjLat, bjLon)
        assertTrue(abs(gcj.lat - bjLat) > 0.0005 || abs(gcj.lon - bjLon) > 0.0005)
        val backFromGcj = MapCoords.gcj02ToWgs84(gcj.lat, gcj.lon)
        assertEquals(bjLat, backFromGcj.lat, 1e-5)
        assertEquals(bjLon, backFromGcj.lon, 1e-5)

        val bd = MapCoords.wgs84ToBd09(bjLat, bjLon)
        val backFromBd = MapCoords.toWgs84(bd.lat, bd.lon, CoordSystem.BD09)
        assertEquals(bjLat, backFromBd.lat, 1e-4)
        assertEquals(bjLon, backFromBd.lon, 1e-4)
    }

    @Test
    fun outsideChinaWgs84EqualsGcj02() {
        val ny = MapCoords.wgs84ToGcj02(40.7128, -74.0060)
        assertEquals(40.7128, ny.lat, 1e-9)
        assertEquals(-74.0060, ny.lon, 1e-9)
    }

    @Test
    fun baiduProjectionAndTileUrlRoundTrip() {
        val (tx, ty) = MapCoords.wgs84ToWorldTileUnits(39.9042, 116.4074, 14, MapProvider.BAIDU)
        val back = MapCoords.worldTileUnitsToWgs84(tx, ty, 14, MapProvider.BAIDU)
        assertEquals(39.9042, back.lat, 1e-3)
        assertEquals(116.4074, back.lon, 1e-3)

        // Beijing at z=14 lies around Baidu tile x~3164, y~1177
        val gx = kotlin.math.floor(tx).toInt()
        val gy = kotlin.math.floor(ty).toInt()
        assertTrue("Expected gx near 3164, got $gx", gx in 3150..3180)
        val url = MapCoords.tileUrl(MapProvider.BAIDU, 14, gx, gy)
        assertNotNull(url)
        assertTrue(url!!.contains("maponline") && url.contains("z=14"))

        // Negative longitude (New York) produces M-prefixed Baidu X coordinate
        val nyUrl = MapCoords.tileUrl(MapProvider.BAIDU, 10, -120, -40)
        assertNotNull(nyUrl)
        assertTrue(nyUrl!!.contains("x=M120"))

        // Labeled AMap (webrd style=8) & HD Google tile flags verified
        val amapUrl = MapCoords.tileUrl(MapProvider.AMAP, 14, 13490, 6205)!!
        assertTrue(amapUrl.contains("webrd0") && amapUrl.contains("style=8"))
        assertTrue(MapCoords.tileUrl(MapProvider.GOOGLE, 14, 13490, 6205)!!.contains("scale=2"))
        // Beijing tile is inside China; New York tile is outside China (triggers AMap z>=10 global fallback)
        assertTrue(!MapCoords.isTileOutOfChina(13, 6745, 3102))
        assertTrue(MapCoords.isTileOutOfChina(13, 2412, 3080))
    }

    @Test
    fun chineseCarrierTranslationCoversBigFourAndLeavesForeignUntouched() {
        assertEquals("中国移动", IpGeo.translateChineseCarrier("China Mobile Communications Corporation", "AS9808"))
        assertEquals("中国电信", IpGeo.translateChineseCarrier("Chinanet", "AS4134"))
        assertEquals("中国联通", IpGeo.translateChineseCarrier("CHINA UNICOM China169 Backbone", "AS4837"))
        assertEquals("中国广电", IpGeo.translateChineseCarrier("China Broadcasting Network", "AS7641"))
        assertEquals("Leaseweb USA, Inc.", IpGeo.translateChineseCarrier("Leaseweb USA, Inc.", "AS7203"))
    }

    @Test
    fun nearbyWifiGeneratorAndRandomSeedAndExpandedDevices() {
        val aps = Identifiers.generateNearbyWifi("us", "San Jose", "seed_1", 6)
        assertEquals(6, aps.size)
        val macRegex = Regex("^([0-9a-f]{2}:){5}[0-9a-f]{2}$")
        aps.forEach { ap ->
            assertTrue(ap.ssid.isNotBlank())
            assertTrue("Invalid BSSID ${ap.bssid}", macRegex.matches(ap.bssid))
            assertTrue(ap.level in -90..-35)
        }
        val s1 = Identifiers.generateRandomSeed("aid")
        val s2 = Identifiers.generateRandomSeed("aid")
        assertNotEquals(s1, s2)
        assertNotEquals(Identifiers.deriveAndroidId(s1), Identifiers.deriveAndroidId(s2))
        assertTrue("Expected expanded device catalog >= 35", BuiltInDevices.DEVICES.size >= 35)
    }

    @Test
    fun selectFastestMapProviderPicksLowestReadyLatency() {
        val mixed = mapOf(
            MapProvider.AMAP to MapPingState.Ready(42L),
            MapProvider.BAIDU to MapPingState.Ready(88L),
            MapProvider.GOOGLE to MapPingState.Ready(110L),
            MapProvider.OSM to MapPingState.Testing,
        )
        assertEquals(MapProvider.AMAP, MapTileLoader.selectFastestProvider(mixed, preferGlobal = false))
        assertEquals(MapProvider.GOOGLE, MapTileLoader.selectFastestProvider(mixed, preferGlobal = true))

        val noneReady = mapOf(
            MapProvider.AMAP to MapPingState.Failed,
            MapProvider.OSM to MapPingState.Testing,
        )
        assertNull(MapTileLoader.selectFastestProvider(noneReady))

        MapProvider.entries.forEach { p ->
            assertNotNull("Expected valid probe URL for $p", MapTileLoader.probeUrl(p))
        }
    }
}
