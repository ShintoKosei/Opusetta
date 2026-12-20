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

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.SCNC_BYTECODE_NOTICE
import io.github.shintokosei.opusetta.ScncLicenseGuard
import io.github.shintokosei.opusetta.model.ProcessGuard

/**
 * Open-source shell stub entrypoint.
 *
 * This public repository contains the manager UI, configuration codec, IP audit,
 * multi-source map picker, and LSPosed service monitor. Runtime environment consistency modules
 * live in the private overlay (`core-private/`) and replace this stub during private
 * release builds.
 */
@ScncLicenseGuard(SCNC_BYTECODE_NOTICE)
class ModuleHook : XposedModule() {
    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (ProcessGuard.isIsolatedProcess()) return
        if (!param.isFirstPackage) return
        val pkg = param.packageName
        if (pkg == BuildConfig.APPLICATION_ID || pkg == "android") return
        log(
            Log.INFO,
            TAG,
            "Open-source shell loaded for $pkg (v${BuildConfig.VERSION_NAME}, privateCore=${BuildConfig.HAS_PRIVATE_CORE}); no hooks installed",
        )
    }

    override fun onHotReloading(param: XposedModuleInterface.HotReloadingParam): Boolean = false

    override fun onHotReloaded(param: XposedModuleInterface.HotReloadedParam) {
        if (ProcessGuard.isIsolatedProcess()) return
        param.oldHookHandles.forEach { handle ->
            try { handle.unhook() } catch (_: Throwable) {}
        }
        log(Log.INFO, TAG, "Open-source shell hot-reloaded (${param.oldHookHandles.size} old hooks cleared)")
    }

    companion object {
        private const val TAG = "Opusetta"
    }
}
