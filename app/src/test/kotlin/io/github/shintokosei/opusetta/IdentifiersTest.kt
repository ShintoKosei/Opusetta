package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.model.GpsDrift
import io.github.shintokosei.opusetta.model.Identifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class IdentifiersTest {
    @Test
    fun androidIdIsDeterministic16Hex() {
        val id1 = Identifiers.deriveAndroidId("us_en_US")
        val id2 = Identifiers.deriveAndroidId("us_en_US")
        assertEquals(id1, id2)
        assertEquals(16, id1.length)
        assertTrue(id1.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun imeiAndIccidPassLuhnValidation() {
        val imei = Identifiers.deriveImei("310260")
        assertEquals(15, imei.length)
        assertTrue(imei.startsWith("35"))
        assertEquals(imei.last() - '0', Identifiers.luhnDigit(imei.dropLast(1)))

        val iccid = Identifiers.deriveIccid("310260")
        assertEquals(19, iccid.length)
        assertTrue(iccid.startsWith("89310260"))
        assertEquals(iccid.last() - '0', Identifiers.luhnDigit(iccid.dropLast(1)))
    }

    @Test
    fun imsiHasExpectedPrefixAndLength() {
        val imsi = Identifiers.deriveImsi("44010")
        assertTrue(imsi.startsWith("44010"))
        assertEquals(14, imsi.length)
    }

    @Test
    fun normalizeLocaleAndFlagEmoji() {
        assertEquals("en-US", Identifiers.normalizeLocaleTag("en_US"))
        assertEquals("en-US", Identifiers.normalizeLocaleTag("   "))
        assertEquals("\uD83C\uDDFA\uD83C\uDDF8", Identifiers.flagEmoji("us"))
        assertEquals("\uD83C\uDF10", Identifiers.flagEmoji("invalid"))
    }

    @Test
    fun countryLabelAndListFormatIncludeNameAndIso() {
        assertEquals("中国大陆 (CN)", Identifiers.countryLabel("cn", isEn = false))
        assertEquals("United States (US)", Identifiers.countryLabel("us", isEn = true))
        assertEquals(
            "中国大陆 (CN)、中国香港 (HK)、中国澳门 (MO)",
            Identifiers.formatCountryList(listOf("cn", "HK", "mo", "CN"), isEn = false),
        )
        assertEquals(
            "China (CN), Hong Kong (HK), Macau (MO)",
            Identifiers.formatCountryList(listOf("CN", "HK", "MO"), isEn = true),
        )
    }

    @Test
    fun gpsDriftRespectsTickAndBounds() {
        var clock = 1000L
        val drift = GpsDrift(clockMs = { clock }, rnd = Random(42L))
        val first = drift.offsetMeters()
        clock = 2000L
        assertEquals(first, drift.offsetMeters())

        repeat(200) {
            clock += 3500L
            val (latOff, lonOff) = drift.offsetMeters()
            assertTrue(latOff in -5.0..5.0)
            assertTrue(lonOff in -5.0..5.0)
        }
    }
}
