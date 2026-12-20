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

package io.github.shintokosei.opusetta.hook

import android.app.Activity
import android.content.Context

internal object RemoteGate {
    fun isLocallyLocked(context: Context): Boolean = false

    fun isBlocked(): Boolean = false

    fun checkOnAppResume(
        activity: Activity,
        currentVersionCode: Int,
        onResult: (blocked: Boolean, forceUpdate: Boolean) -> Unit,
    ) {
        onResult(false, false)
    }

    fun runBackgroundHeartbeat(context: Context, currentVersionCode: Int): String = "noop"

    fun probeInTargetAsync(currentVersionCode: Int) = Unit
}
