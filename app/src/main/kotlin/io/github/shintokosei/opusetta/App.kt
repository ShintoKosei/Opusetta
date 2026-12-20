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

import android.app.Application
import android.content.Context
import android.util.Log
import io.github.shintokosei.opusetta.data.ConfigRepository
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.hook.ConfigSyncBridge

@ScncLicenseGuard(SCNC_BYTECODE_NOTICE)
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        ConfigRepository.init(this)
        HookStatus.init(this)
        MapTileLoader.init(this)
        ConfigSyncBridge.migrateOnStartup(this)
        Log.i("Opusetta", "App initialized (pkg=$packageName)")
    }

    companion object {
        @Volatile
        var appContext: Context? = null
            private set
    }
}
