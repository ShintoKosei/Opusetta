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

import io.github.shintokosei.opusetta.data.IpGeo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IpGeoParseTest {
    @Test
    fun parsesCloudflareTrace() {
        val raw = """
            fl=21f100
            h=www.cloudflare.com
            ip=203.0.113.42
            colo=NRT
            loc=JP
        """.trimIndent()
        val res = IpGeo.parseCloudflareTrace(raw)
        assertNotNull(res)
        assertEquals("203.0.113.42", res!!.ip)
        assertEquals("JP", res.country)
        assertEquals("NRT", res.colo)
    }

    @Test
    fun parsesIpApiReputation() {
        val json = """
            {"status":"success","countryCode":"US","isp":"DigitalOcean, LLC","org":"DigitalOcean","as":"AS14061","hosting":true,"proxy":false,"mobile":false}
        """.trimIndent()
        val res = IpGeo.parseIpApiReputation("198.51.100.5", json)
        assertNotNull(res)
        assertEquals("US", res!!.country)
        assertTrue(res.hosting)
        assertTrue(res.risky)
        assertFalse(res.mobile)
    }

    @Test
    fun parsesIpWhoIsFallback() {
        val json = """
            {"ip":"198.51.100.8","success":true,"country_code":"GB","connection":{"asn":5089,"org":"Virgin Media","isp":"Virgin Media Limited"}}
        """.trimIndent()
        val res = IpGeo.parseIpWhoIs(json)
        assertNotNull(res)
        assertEquals("GB", res!!.country)
        assertEquals("AS5089", res.asn)
        assertFalse(res.hosting)

        assertNull(IpGeo.parseIpWhoIs("""{"success":false}"""))
    }
}
