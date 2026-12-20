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

import io.github.shintokosei.opusetta.model.BuiltInDevices
import io.github.shintokosei.opusetta.model.Identifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class ConsistencyUpgradeTest {

    @Test
    fun publicAndUlaIpv6AndFakeIpAreStrippedWhileLanAndLinkLocalPreserved() {
        // Global Unicast IPv6 (2000::/3 — including China ISP 2408/2409/240e and global 2606)
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("2408:8207:1234::1")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("2409:8a00:abcd::42")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("240e:390:1234::99")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("240e::1")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("2606:4700:4700::1111")))
        // ULA IPv6 (fc00::/7)
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("fc00::1")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("fd12:3456:789a::1")))
        // TUN Fake-IP / tunnel ranges / RFC 6598 CGNAT (100.64.0.0/10) / Public unicast IPv4
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("198.18.0.1")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("198.19.255.254")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("172.18.0.1")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("172.19.0.1")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("100.64.12.34")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("100.127.255.254")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("36.110.12.34")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("8.8.8.8")))
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("203.0.113.5")))

        // Clean LAN IPv4 (RFC 1918 excl. 172.18-19), loopback, link-local, unspecified (default route), and fe80:: stay intact
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("192.168.1.5")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("192.168.1.100")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("10.0.0.2")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("10.0.0.15")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("172.16.0.5")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("172.20.10.2")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("169.254.1.1")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("0.0.0.0")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("127.0.0.1")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("::1")))
        assertFalse(Identifiers.isLeakyLocalAddress(InetAddress.getByName("fe80::1a2b:3c4d:5e6f:7081")))

        // IPv4-mapped IPv6 (::ffff:a.b.c.d) — both Java literal conversion and raw 16-byte Inet6Address
        assertTrue(Identifiers.isLeakyLocalAddress(InetAddress.getByName("::ffff:100.64.1.2")))
        assertTrue(
            Identifiers.isLeakyLocalAddress(
                java.net.Inet6Address.getByAddress(
                    null,
                    byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, 100, 64, 1, 2),
                    0,
                ),
            ),
        )
        assertTrue(
            Identifiers.isLeakyLocalAddress(
                java.net.Inet6Address.getByAddress(
                    null,
                    byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, 36, 110, 12, 34),
                    0,
                ),
            ),
        )
        assertFalse(
            Identifiers.isLeakyLocalAddress(
                java.net.Inet6Address.getByAddress(
                    null,
                    byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -64, -88, 1, 5), // 192.168.1.5
                    0,
                ),
            ),
        )
        assertFalse(
            Identifiers.isLeakyLocalAddress(
                java.net.Inet6Address.getByAddress(
                    null,
                    byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, 10, 0, 0, 2),
                    0,
                ),
            ),
        )

        // Stream filter helper preserves only non-leaky local addresses
        val streamOut = Identifiers.filterLocalAddressStream(
            listOf(
                InetAddress.getByName("100.64.12.34"),
                InetAddress.getByName("240e::1"),
                InetAddress.getByName("36.110.12.34"),
                InetAddress.getByName("192.168.1.5"),
                InetAddress.getByName("10.0.0.2"),
            ).stream(),
        ).toList()
        assertEquals(2, streamOut.size)
        assertEquals(
            listOf("192.168.1.5", "10.0.0.2"),
            streamOut.map { (it as InetAddress).hostAddress },
        )
    }

    @Test
    fun virtualInterfacesTunnelDnsAndProxyKeysAreDetected() {
        assertTrue(Identifiers.isVirtualInterfaceName("tun0"))
        assertTrue(Identifiers.isVirtualInterfaceName("utun3"))
        assertTrue(Identifiers.isVirtualInterfaceName("wg0"))
        assertTrue(Identifiers.isVirtualInterfaceName("ppp0"))
        assertFalse(Identifiers.isVirtualInterfaceName("wlan0"))
        assertFalse(Identifiers.isVirtualInterfaceName("rmnet_data0"))

        assertTrue(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("198.18.0.2"), "us"))
        assertTrue(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("172.19.0.2"), "us"))
        assertTrue(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("100.64.0.1"), "us"))
        assertTrue(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("240e::1"), "us"))
        assertTrue(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("223.5.5.5"), "us"))
        assertFalse(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("223.5.5.5"), "cn"))
        assertFalse(Identifiers.isTunnelOrLeakyDns(InetAddress.getByName("8.8.8.8"), "us"))
        assertEquals(2, Identifiers.regionalPublicDns("us").size)

        assertTrue(Identifiers.isProxySystemPropertyKey("http.proxyHost"))
        assertTrue(Identifiers.isProxySystemPropertyKey("HTTPS.PROXYPORT"))
        assertTrue(Identifiers.isProxySystemPropertyKey("socksProxyHost"))
        assertTrue(Identifiers.isProxySystemPropertyKey("socks.proxyPort"))
        assertTrue(Identifiers.isProxySystemPropertyKey("ftp.proxyHost"))
        assertTrue(Identifiers.isProxySystemPropertyKey("httpProxyHost"))
        assertFalse(Identifiers.isProxySystemPropertyKey("http.agent"))

        assertTrue(Identifiers.isProxySettingsKey("http_proxy"))
        assertTrue(Identifiers.isProxySettingsKey("global_http_proxy_host"))
        assertTrue(Identifiers.isProxySettingsKey("socks_proxy"))
        assertFalse(Identifiers.isProxySettingsKey("android_id"))
    }

    @Test
    fun aospCarrierIdTableAndSingleSimPropSanitizationAreAccurate() {
        val expected = mapOf(
            "310260" to 1,     // T-Mobile US
            "310410" to 1187,  // AT&T
            "311480" to 1839,  // Verizon
            "302720" to 1435,  // Rogers
            "23430" to 1345,   // EE
            "23415" to 28,     // Vodafone UK
            "26202" to 29,     // Vodafone DE
            "26201" to 1952,   // Telekom DE
            "20801" to 32,     // Orange FR
            "44010" to 2402,   // NTT docomo
            "44020" to 1790,   // SoftBank
            "44051" to 2120,   // KDDI
            "45005" to 1890,   // SKT
            "52501" to 1492,   // Singtel
            "46692" to 1499,   // Chunghwa
            "50501" to 1346,   // Telstra
        )
        for ((mccMnc, cid) in expected) {
            assertEquals("Mismatch for $mccMnc", cid, Identifiers.deriveCarrierId(mccMnc))
        }

        assertEquals("us", Identifiers.sanitizeSingleSimPropValue("us,cn"))
        assertEquals("cn", Identifiers.sanitizeSingleSimPropValue(",cn"))
        assertEquals("46000", Identifiers.sanitizeSingleSimPropValue("46000,"))
        assertEquals("310260", Identifiers.sanitizeSingleSimPropValue("310260"))
    }

    @Test
    fun scopedUuidV4AndMediaDrmDeriveDeterministicallyAndRotateOnReinstallOrSeedChange() {
        val uuidRegex = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")

        val appSet1 = Identifiers.deriveScopedUuidV4("seed_a", 1_700_000_000_000L, "appset")
        val appSet2 = Identifiers.deriveScopedUuidV4("seed_a", 1_700_000_000_000L, "appset")
        val adId1 = Identifiers.deriveScopedUuidV4("seed_a", 1_700_000_000_000L, "adid")
        val appSetReinstalled = Identifiers.deriveScopedUuidV4("seed_a", 1_700_000_099_999L, "appset")
        val appSetRotatedSeed = Identifiers.deriveScopedUuidV4("seed_b", 1_700_000_000_000L, "appset")

        assertTrue("Invalid RFC 4122 v4 UUID: $appSet1", uuidRegex.matches(appSet1))
        assertTrue("Invalid RFC 4122 v4 UUID: $adId1", uuidRegex.matches(adId1))
        assertEquals(appSet1, appSet2)
        assertNotEquals(appSet1, adId1)
        assertNotEquals(appSet1, appSetReinstalled)
        assertNotEquals(appSet1, appSetRotatedSeed)

        val drm1 = Identifiers.deriveMediaDrmDeviceUniqueId("seed_a", 1_700_000_000_000L)
        val drm2 = Identifiers.deriveMediaDrmDeviceUniqueId("seed_a", 1_700_000_000_000L)
        val drmDiff = Identifiers.deriveMediaDrmDeviceUniqueId("seed_b", 1_700_000_000_000L)
        assertEquals(32, drm1.size)
        assertTrue(drm1.contentEquals(drm2))
        assertFalse(drm1.contentEquals(drmDiff))
    }

    @Test
    fun deviceHardwareSynthesizerAlignsFirmwareBasebandTacMmsUaAndEsim() {
        val pixelHw = Identifiers.deriveDeviceHardware(BuiltInDevices.PIXEL_9_PRO, "15")
        assertEquals("caiman", pixelHw.board)
        assertEquals("Google", pixelHw.strongboxManufacturer)
        assertEquals("Titan M2", pixelHw.strongboxModel)
        assertEquals(8, pixelHw.tac8.length)
        assertTrue(pixelHw.tac8.all(Char::isDigit))
        assertTrue(pixelHw.mmsUserAgent.contains("Pixel 9 Pro"))
        assertTrue(pixelHw.supportsEsim)
        assertTrue(pixelHw.radioVersion.startsWith("g5400q"))

        val imei = Identifiers.deriveImei("310260", pixelHw.tac8)
        assertEquals(15, imei.length)
        assertTrue(imei.startsWith(pixelHw.tac8))
        assertEquals(imei.last() - '0', Identifiers.luhnDigit(imei.dropLast(1)))

        val s25u = Identifiers.deriveDeviceHardware(BuiltInDevices.GALAXY_S25_ULTRA, "15")
        assertEquals("SM-S938B", s25u.sku)
        assertEquals("SM8750", s25u.socModel)
        assertTrue(s25u.mmsUserAgent.contains("SM-S938B"))
        assertTrue(s25u.supportsEsim)
    }

    @Test
    fun loopbackHostLiteralCoversStandardAbbreviatedOctalHexDecimalAndIpv4MappedIpv6() {
        val loopbacks = listOf(
            "localhost",
            "LOCALHOST.",
            "sub.localhost",
            "127.0.0.1",
            "127.255.255.254",
            "127.1",
            "127.0.1",
            "0x7f000001",
            "0X7F000001",
            "0x7f.0x0.0x0.0x1",
            "0177.0.0.1",
            "0177.1",
            "2130706432",
            "2130706433",
            "2147483647",
            "::1",
            "[::1]",
            "0:0:0:0:0:0:0:1",
            "::ffff:127.0.0.1",
            "[::ffff:127.0.0.1]",
            "::ffff:127.42.0.9",
            "::ffff:7f00:1",
            "[::ffff:7f00:1]",
            "0:0:0:0:0:ffff:7f00:0001",
        )
        for (h in loopbacks) {
            assertTrue("Expected loopback for $h", Identifiers.isLoopbackHostLiteral(h))
        }

        val nonLoopbacks = listOf(
            "",
            "api.example.com",
            "1.1.1.1",
            "128.0.0.1",
            "2147483648",
            "2130706431",
            "0x80000001",
            "08.0.0.1",
            "::ffff:8.8.8.8",
            "[::ffff:0808:0808]",
            "2001:db8::1",
        )
        for (h in nonLoopbacks) {
            assertFalse("Expected non-loopback for $h", Identifiers.isLoopbackHostLiteral(h))
        }
    }
}
