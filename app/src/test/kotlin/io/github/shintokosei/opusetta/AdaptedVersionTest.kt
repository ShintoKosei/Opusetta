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

import io.github.shintokosei.opusetta.model.ModuleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptedVersionTest {

    @Test
    fun adaptedConstantsMatchOfficialPackages() {
        assertEquals("1.261225.19", ModuleConfig.adaptedVersionFor(ModuleConfig.RECOMMENDED_PACKAGE))
        assertEquals("1.261225.17", ModuleConfig.adaptedVersionFor(ModuleConfig.RECOMMENDED_DUET_PACKAGE))
        assertNull(ModuleConfig.adaptedVersionFor("com.example.unrelated"))
    }

    @Test
    fun detectsOnlyStrictlyNewerVersionsForAdaptedTargets() {
        // Claude
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261225.19"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261225.18"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261225.0"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261224.19"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261225.19-beta"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, ""))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, null))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "unknown"))
        assertTrue(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261225.20"))
        assertTrue(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261226.0"))
        assertTrue(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "1.261226.0-beta"))
        assertTrue(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_PACKAGE, "2.0.0"))

        // Claude Duet
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261225.17"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261225.16"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261224.99"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261223.17"))
        assertFalse(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261225.17-beta"))
        assertTrue(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261225.18"))
        assertTrue(ModuleConfig.isVersionNewerThanAdapted(ModuleConfig.RECOMMENDED_DUET_PACKAGE, "1.261226.1"))

        // Unrelated package is never flagged
        assertFalse(ModuleConfig.isVersionNewerThanAdapted("com.example.other", "99.99.99"))
    }
}
