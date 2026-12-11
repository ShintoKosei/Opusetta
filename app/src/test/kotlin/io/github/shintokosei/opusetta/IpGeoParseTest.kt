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
