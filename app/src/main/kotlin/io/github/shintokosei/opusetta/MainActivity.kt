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

package io.github.shintokosei.opusetta

import android.graphics.Color
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.shintokosei.opusetta.data.AppLogger
import io.github.shintokosei.opusetta.data.ConfigRepository
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.hook.RemoteGate
import io.github.shintokosei.opusetta.ui.OpusettaDualTheme
import io.github.shintokosei.opusetta.ui.MainShell
import io.github.shintokosei.opusetta.ui.Strings
import io.github.shintokosei.opusetta.ui.rememberAppController
import kotlin.system.exitProcess

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var gateChecking by remember {
                mutableStateOf(RemoteGate.isLocallyLocked(this@MainActivity))
            }
            var forceUpdateLock by remember { mutableStateOf(false) }
            val config by ConfigRepository.config.collectAsState()
            val hookState by HookStatus.state.collectAsState()
            var resolvedDark by remember { mutableStateOf(false) }

            LaunchedEffect(resolvedDark) {
                val style = if (resolvedDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            var snackMessage by remember { mutableStateOf<String?>(null) }
            val controller = rememberAppController(onToast = { snackMessage = it })
            val ioScope = rememberCoroutineScope()

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) {
                    ioScope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            runCatching {
                                contentResolver.openOutputStream(uri)?.use { os ->
                                    os.write(ConfigRepository.exportJson(pretty = true).toByteArray(Charsets.UTF_8))
                                }
                                true
                            }.getOrDefault(false)
                        }
                        val s = Strings.of(this@MainActivity, config)
                        AppLogger.append(
                            this@MainActivity,
                            config.enableFileLogging,
                            "Config",
                            "Export ${if (ok) "succeeded" else "failed"}",
                        )
                        snackMessage = if (ok) s.exportedMsg else s.exportFailedMsg
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    ioScope.launch {
                        val raw = withContext(Dispatchers.IO) {
                            runCatching {
                                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            }.getOrNull()
                        }
                        if (raw != null) {
                            controller.importConfig(raw)
                        } else {
                            snackMessage = Strings.of(this@MainActivity, config).importFailedMsg
                        }
                    }
                }
            }

            val exportLogsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/plain"),
            ) { uri ->
                if (uri != null) {
                    ioScope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            runCatching {
                                contentResolver.openOutputStream(uri)?.use { os ->
                                    os.write(AppLogger.exportContent(this@MainActivity).toByteArray(Charsets.UTF_8))
                                }
                                true
                            }.getOrDefault(false)
                        }
                        val s = Strings.of(this@MainActivity, config)
                        snackMessage = if (ok) s.exportedLogsMsg else s.exportFailedMsg
                    }
                }
            }

            LaunchedEffect(Unit) {
                var gateForced = false
                RemoteGate.checkOnAppResume(this@MainActivity, BuildConfig.VERSION_CODE) { blocked, forceUpdate ->
                    if (blocked) {
                        Process.killProcess(Process.myPid())
                        exitProcess(0)
                    }
                    if (forceUpdate) {
                        gateForced = true
                        forceUpdateLock = true
                        controller.requireForceUpdate()
                    }
                    gateChecking = false
                }
                HookStatus.init(this@MainActivity)
                HookStatus.refreshScopeAndTargets()
                controller.refreshIpIfStale()
                controller.loadInstalledApps()
                if (config.autoCheckUpdates && !gateForced) {
                    controller.checkForUpdates(force = false, openDialogOnAvailable = true)
                }
            }

            if (gateChecking) return@setContent

            LaunchedEffect(hookState.isActive, hookState.settled, hookState.scope) {
                controller.ensureTargetFamilyScoped(hookState)
            }

            OpusettaDualTheme(
                config = config,
                onResolvedDarkChange = { resolvedDark = it },
            ) { isDark ->
                MainShell(
                    config = config,
                    hookState = hookState,
                    controller = controller,
                    isDark = isDark,
                    snackMessage = snackMessage,
                    forceUpdateLocked = forceUpdateLock || controller.forceUpdateRequired,
                    onClearSnack = { snackMessage = null },
                    onExportClick = { exportLauncher.launch("opusetta-config.json") },
                    onImportClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onExportLogsClick = { exportLogsLauncher.launch("opusetta-log.txt") },
                    onExitApp = { finishAffinity() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HookStatus.init(this)
        HookStatus.setForegroundActive(true)
    }

    override fun onPause() {
        HookStatus.setForegroundActive(false)
        super.onPause()
    }
}
