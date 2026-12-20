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

package io.github.shintokosei.opusetta.model

import android.os.Process

/**
 * Guards module initialization against Android isolated sandbox processes
 * (`android:isolatedProcess="true"`, e.g. WebView / Chromium / PDF renderers).
 */
object ProcessGuard {
    private const val PER_USER_RANGE = 100_000
    private const val FIRST_ISOLATED_APP_ID = 90_000
    private const val LAST_ISOLATED_APP_ID = 99_999

    fun isIsolatedUid(uid: Int): Boolean {
        if (uid < 0) return false
        val appId = uid % PER_USER_RANGE
        return appId in FIRST_ISOLATED_APP_ID..LAST_ISOLATED_APP_ID
    }

    fun isIsolatedProcess(
        platformIsolated: () -> Boolean = { Process.isIsolated() },
        uidProvider: () -> Int = { Process.myUid() },
    ): Boolean {
        val byApi = try {
            platformIsolated()
        } catch (_: Throwable) {
            false
        }
        if (byApi) return true
        val uid = try {
            uidProvider()
        } catch (_: Throwable) {
            return false
        }
        return isIsolatedUid(uid)
    }
}
