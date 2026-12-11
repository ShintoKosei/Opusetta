package io.github.shintokosei.opusetta

import android.graphics.Color
import android.os.Bundle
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
import io.github.shintokosei.opusetta.ui.OpusettaDualTheme
import io.github.shintokosei.opusetta.ui.MainShell
import io.github.shintokosei.opusetta.ui.Strings
import io.github.shintokosei.opusetta.ui.rememberAppController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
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
                        val s = Strings.of(config.language)
                        snackMessage = if (ok) s.exportedMsg else "Export failed"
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
                            snackMessage = Strings.of(config.language).importFailedMsg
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
                        val s = Strings.of(config.language)
                        snackMessage = if (ok) s.exportedLogsMsg else "Export failed"
                    }
                }
            }

            LaunchedEffect(Unit) {
                HookStatus.init(this@MainActivity)
                HookStatus.refreshScopeAndTargets()
                controller.refreshIpIfStale()
                controller.loadInstalledApps()
            }

            LaunchedEffect(hookState.isActive, hookState.settled, hookState.scope) {
                controller.ensureTargetAppFamilyScoped(hookState)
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
                    onClearSnack = { snackMessage = null },
                    onExportClick = { exportLauncher.launch("Opusetta-config.json") },
                    onImportClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onExportLogsClick = { exportLogsLauncher.launch("Opusetta-log.txt") },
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
