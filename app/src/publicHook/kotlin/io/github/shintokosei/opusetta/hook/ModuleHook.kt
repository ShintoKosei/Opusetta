/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Additional permission under GNU GPL version 3 section 7:
 * If you modify this Program, or any covered work, by linking or combining it
 * with the proprietary \core-private\ module (and its native libraries) maintained
 * by ShintoKosei, containing parts covered by separate terms, the licensors of
 * this Program grant you additional permission to convey the resulting work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.shintokosei.opusetta.hook

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.model.ProcessGuard

/**
 * Open-source shell stub entrypoint.
 *
 * This public repository contains the manager UI, configuration codec, IP audit,
 * multi-source map picker, and LSPosed service monitor. Runtime environment consistency modules
 * live in the private overlay (`core-private/`) and replace this stub during private
 * release builds.
 */
class ModuleHook : XposedModule() {
    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (ProcessGuard.isIsolatedProcess()) return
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
