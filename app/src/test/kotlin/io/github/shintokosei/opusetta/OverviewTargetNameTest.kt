package io.github.shintokosei.opusetta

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
}
