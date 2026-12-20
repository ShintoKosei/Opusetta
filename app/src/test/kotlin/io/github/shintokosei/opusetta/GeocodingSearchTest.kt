/*
 * SPDX-License-Identifier: LicenseRef-SCNC-1.0
 *
 * Copyright (c) 2026 ShintoKosei (NL8526)
 *
 * Licensed under the Strong Copyleft + No Claude License, Version 1.0 (SCNC-1.0).
 * Derivatives must disclose Corresponding Source under SCNC-1.0.
 * Zero rights granted to Anthropic, PBC or Claude models/tools (Sections 2.1-2.6;
 * no personal-tool/IDE exception, and verbal author waivers are void; see LICENSE).
 */

package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.data.MapCoords
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.data.PlaceSearchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GeocodingSearchTest {

    @Test
    fun parseArcGisResponseKeepsTrueWgs84WithoutDoubleGcjShift() {
        val json = """
            {
              "spatialReference": { "wkid": 4326, "latestWkid": 4326 },
              "candidates": [
                {
                  "address": "天安门广场, 东城区, 北京市, 中国",
                  "location": { "x": 116.397428, "y": 39.909230 },
                  "score": 100,
                  "attributes": {
                    "PlaceName": "天安门广场",
                    "ShortLabel": "天安门广场",
                    "LongLabel": "天安门广场, 东城区, 北京市, CHN",
                    "Place_addr": "东城区东长安街, 北京市",
                    "City": "北京市",
                    "Region": "北京市",
                    "Country": "CHN"
                  }
                }
              ]
            }
        """.trimIndent()

        val hits = MapTileLoader.parseArcGisResponse(json, limit = 12)
        assertEquals(1, hits.size)
        val first = hits.first()
        assertEquals("天安门广场", first.shortName)
        assertEquals("天安门广场, 东城区, 北京市, CHN", first.displayName)
        assertEquals("ArcGIS", first.badge)
        // Must remain exact WGS-84 (never apply gcj02ToWgs84, which would shift by ~0.006 deg / ~500m)
        assertEquals(39.909230, first.lat, 1e-6)
        assertEquals(116.397428, first.lon, 1e-6)
        val accidentalShift = MapCoords.gcj02ToWgs84(39.909230, 116.397428)
        assertTrue(abs(first.lon - accidentalShift.lon) > 0.003)
    }

    @Test
    fun parsePhotonResponseReadsGeoJsonLonLatOrder() {
        val json = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "geometry": { "type": "Point", "coordinates": [139.69171, 35.68950] },
                  "properties": {
                    "name": "Shinjuku",
                    "district": "Shinjuku City",
                    "city": "Tokyo",
                    "country": "Japan"
                  }
                }
              ]
            }
        """.trimIndent()

        val hits = MapTileLoader.parsePhotonResponse(json, limit = 12)
        assertEquals(1, hits.size)
        assertEquals("Shinjuku", hits[0].shortName)
        assertEquals("Shinjuku City, Tokyo, Japan", hits[0].displayName)
        assertEquals(35.68950, hits[0].lat, 1e-6)
        assertEquals(139.69171, hits[0].lon, 1e-6)
        assertEquals("Photon", hits[0].badge)
    }

    @Test
    fun parseNominatimAndOpenMeteoResponsesWork() {
        val nomJson = """
            [
              {
                "lat": "37.7749295",
                "lon": "-122.4194155",
                "name": "San Francisco",
                "display_name": "San Francisco, California, United States"
              }
            ]
        """.trimIndent()
        val nomHits = MapTileLoader.parseNominatimResponse(nomJson, limit = 12)
        assertEquals(1, nomHits.size)
        assertEquals("San Francisco", nomHits[0].shortName)
        assertEquals(37.7749295, nomHits[0].lat, 1e-6)
        assertEquals(-122.4194155, nomHits[0].lon, 1e-6)
        assertEquals("OSM", nomHits[0].badge)

        val omJson = """
            {
              "results": [
                {
                  "name": "Zurich",
                  "latitude": 47.36667,
                  "longitude": 8.55,
                  "admin1": "Zurich",
                  "country": "Switzerland"
                }
              ]
            }
        """.trimIndent()
        val omHits = MapTileLoader.parseOpenMeteoResponse(omJson, limit = 12)
        assertEquals(1, omHits.size)
        assertEquals("Zurich", omHits[0].shortName)
        assertEquals("Zurich, Switzerland", omHits[0].displayName)
        assertEquals(47.36667, omHits[0].lat, 1e-6)
        assertEquals("Open-Meteo", omHits[0].badge)
    }

    @Test
    fun parseBaiduSuggestExtractsCleanExpandedTerms() {
        val json = """
            {
              "s": [
                "北京市${'$'}朝阳区${'$'}${'$'}三里屯太古里${'$'}0${'$'}123456",
                "上海市${'$'}浦东新区${'$'}陆家嘴${'$'}东方明珠${'$'}1${'$'}987654"
              ]
            }
        """.trimIndent()
        val terms = MapTileLoader.parseBaiduSuggestResponse(json, limit = 10)
        assertEquals(
            listOf("北京市 朝阳区 三里屯太古里", "上海市 浦东新区 陆家嘴 东方明珠"),
            terms,
        )
    }

    @Test
    fun parseCoordinateQuerySupportsDirectPasteAndRejectsInvalid() {
        val std = MapTileLoader.parseCoordinateQuery("35.6895, 139.6917")
        assertNotNull(std)
        assertEquals(35.6895, std!!.lat, 1e-6)
        assertEquals(139.6917, std.lon, 1e-6)
        assertEquals("WGS-84", std.badge)

        val cnComma = MapTileLoader.parseCoordinateQuery("  -33.8688，151.2093 ")
        assertNotNull(cnComma)
        assertEquals(-33.8688, cnComma!!.lat, 1e-6)
        assertEquals(151.2093, cnComma.lon, 1e-6)

        assertNull(MapTileLoader.parseCoordinateQuery("95.0, 120.0"))
        assertNull(MapTileLoader.parseCoordinateQuery("Tokyo Station"))
    }

    @Test
    fun mergeDeduplicateAndFallbackChainBehaveDeterministically() {
        val coord = MapTileLoader.parseCoordinateQuery("35.6895, 139.6917")
        val presets = listOf(
            PlaceSearchResult("Tokyo (JP)", "Tokyo", 35.68951, 139.69171, "🇯🇵"),
            PlaceSearchResult("Osaka (JP)", "Osaka", 34.6937, 135.5023, "🇯🇵"),
            PlaceSearchResult("Seoul (KR)", "Seoul", 37.5665, 126.9780, "🇰🇷"),
            PlaceSearchResult("Singapore (SG)", "Singapore", 1.3521, 103.8198, "🇸🇬"),
            PlaceSearchResult("London (GB)", "London", 51.5074, -0.1278, "🇬🇧"),
        )
        val remotes = (1..15).map { idx ->
            PlaceSearchResult("POI #$idx, District", "POI #$idx", 35.0 + idx * 0.05, 139.0 + idx * 0.05, "ArcGIS")
        }

        val merged = MapTileLoader.mergeAndDeduplicateResults(coord, presets, remotes, maxResults = 15)
        assertEquals(15, merged.size)
        // Direct pasted coord is strictly first; near-duplicate Tokyo preset within ~2m is deduplicated
        assertEquals("WGS-84", merged[0].badge)
        assertEquals("Osaka", merged[1].shortName)
        // 5th preset (London) must be capped by the 4-preset limit
        assertTrue(merged.none { it.shortName == "London" })

        val fallback = MapTileLoader.firstNonEmpty(
            { error("simulated timeout") },
            { emptyList() },
            { listOf(PlaceSearchResult("Recovered", "Recovered", 1.0, 2.0, "OSM")) },
        )
        assertEquals(1, fallback.size)
        assertEquals("Recovered", fallback.first().shortName)
    }
}
