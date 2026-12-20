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

import io.github.shintokosei.opusetta.model.ProcessGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessGuardTest {

    @Test
    fun isolatedUidBoundariesAndMultiUser() {
        assertFalse(ProcessGuard.isIsolatedUid(-1))
        assertFalse(ProcessGuard.isIsolatedUid(0))
        assertFalse(ProcessGuard.isIsolatedUid(1000))
        assertFalse(ProcessGuard.isIsolatedUid(10256))
        assertFalse(ProcessGuard.isIsolatedUid(89_999))
        assertTrue(ProcessGuard.isIsolatedUid(90_000))
        assertTrue(ProcessGuard.isIsolatedUid(99_000))
        assertTrue(ProcessGuard.isIsolatedUid(99_999))
        assertFalse(ProcessGuard.isIsolatedUid(100_000))
        assertFalse(ProcessGuard.isIsolatedUid(1_010_256))
        assertTrue(ProcessGuard.isIsolatedUid(1_090_000))
        assertTrue(ProcessGuard.isIsolatedUid(1_099_042))
    }

    @Test
    fun isolatedProcessApiAndUidFallback() {
        assertTrue(ProcessGuard.isIsolatedProcess(platformIsolated = { true }, uidProvider = { 10256 }))
        assertTrue(ProcessGuard.isIsolatedProcess(platformIsolated = { false }, uidProvider = { 99_012 }))
        assertTrue(
            ProcessGuard.isIsolatedProcess(
                platformIsolated = { throw NoSuchMethodError("mock") },
                uidProvider = { 1_099_005 },
            ),
        )
        assertFalse(ProcessGuard.isIsolatedProcess(platformIsolated = { false }, uidProvider = { 10256 }))
        assertFalse(
            ProcessGuard.isIsolatedProcess(
                platformIsolated = { throw SecurityException("denied") },
                uidProvider = { throw SecurityException("denied") },
            ),
        )
    }
}
