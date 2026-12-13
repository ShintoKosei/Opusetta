package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.ui.maskIpAddress
import io.github.shintokosei.opusetta.ui.resolveTargetDisplayName
import org.junit.Assert.assertEquals
import org.junit.Test

class OverviewTargetNameTest {
    @Test
    fun prefersResolvedApplicationLabelOverPackageName() {
        assertEquals("Saily", resolveTargetDisplayName("com.saily.android", "Saily"))
        assertEquals("X", resolveTargetDisplayName("com.twitter.android", "X"))
    }

    @Test
    fun neverTruncatesDotAndroidSuffixToAndroidWhenLabelUnavailable() {
        assertEquals("Saily", resolveTargetDisplayName("com.saily.android", null))
        assertEquals("Saily", resolveTargetDisplayName("com.saily.android", "com.saily.android"))
        assertEquals("Twitter", resolveTargetDisplayName("com.twitter.android", ""))
        assertEquals("Example", resolveTargetDisplayName("io.github.example.mobile.android", null))
    }

    @Test
    fun keepsFullPackageWhenNoDistinctiveSegmentRemains() {
        assertEquals("com.android.app", resolveTargetDisplayName("com.android.app", null))
        assertEquals("com.android", resolveTargetDisplayName("com.android", null))
    }

    @Test
    fun masksIpv4AndIpv6AddressesCleanly() {
        assertEquals("108.***.***.208", maskIpAddress("108.62.161.208"))
        assertEquals("1.***.***.1", maskIpAddress("1.1.1.1"))
        assertEquals("2605:****:****:a8b", maskIpAddress("2605:fe80:2b:111:1c00:1aff:fe00:a8b"))
        assertEquals("2606:****:****:1111", maskIpAddress("2606:4700::1111"))
        assertEquals("2001:****:****:1", maskIpAddress("2001:db8::1"))
        assertEquals("****", maskIpAddress("::1"))
    }
}
