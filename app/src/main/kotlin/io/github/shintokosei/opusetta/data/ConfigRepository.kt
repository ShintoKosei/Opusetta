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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import io.github.shintokosei.opusetta.hook.ConfigSyncBridge
import io.github.shintokosei.opusetta.model.ModuleConfig

object ConfigRepository {
    private const val TAG = "Opusetta"

    private val _config = MutableStateFlow(ModuleConfig())
    val config: StateFlow<ModuleConfig> = _config.asStateFlow()

    @Volatile private var initialized = false

    fun dePrefs(context: Context): SharedPreferences =
        context.createDeviceProtectedStorageContext()
            .getSharedPreferences(ModuleConfig.PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val raw = dePrefs(context).getString(ModuleConfig.CONFIG_KEY, null)
        val decoded = ConfigCodec.decode(raw)
        if (decoded != null) {
            val migrated = if (decoded.customAndroidIdSeed.isBlank() || decoded.wifiSeed.isBlank()) {
                decoded.copy(
                    customAndroidIdSeed = decoded.customAndroidIdSeed.ifBlank { io.github.shintokosei.opusetta.model.Identifiers.randomHex(16) },
                    wifiSeed = decoded.wifiSeed.ifBlank { io.github.shintokosei.opusetta.model.Identifiers.randomHex(12) },
                )
            } else {
                decoded
            }
            _config.value = migrated
            if (migrated != decoded) persistLocal(context, migrated)
        } else {
            val initial = ModuleConfig(
                customAndroidIdSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(16),
                wifiSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(12),
            )
            _config.value = initial
            persistLocal(context, initial)
        }
    }

    fun update(context: Context, transform: (ModuleConfig) -> ModuleConfig): ModuleConfig {
        val next = transform(_config.value)
        _config.value = next
        persistLocal(context, next)
        syncToXposedAsync(context, next)
        return next
    }

    fun exportJson(pretty: Boolean = true): String = ConfigCodec.encode(_config.value, pretty = pretty)

    fun importJson(context: Context, raw: String, isEn: Boolean = false): Result<ModuleConfig> {
        val outcome = ConfigCodec.decodeDetailed(raw, isEn = isEn)
        val decoded = outcome.config
        if (decoded == null || outcome.errors.isNotEmpty()) {
            val msg = outcome.errors.joinToString("; ")
                .ifBlank { if (isEn) "Invalid Opusetta JSON configuration" else "配置 JSON 无效" }
            return Result.failure(IllegalArgumentException(msg))
        }
        _config.value = decoded
        persistLocal(context, decoded)
        syncToXposedAsync(context, decoded)
        return Result.success(decoded)
    }

    fun reset(context: Context): ModuleConfig {
        val cur = _config.value
        val fresh = ModuleConfig(
            customAndroidIdSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(16),
            wifiSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(12),
            uiEngine = cur.uiEngine,
            glassBlurEnabled = cur.glassBlurEnabled,
            monetEnabled = cur.monetEnabled,
            seedColorIndex = cur.seedColorIndex,
            themeMode = cur.themeMode,
            language = cur.language,
        )
        _config.value = fresh
        persistLocal(context, fresh)
        syncToXposedAsync(context, fresh)
        return fresh
    }

    private fun persistLocal(context: Context, cfg: ModuleConfig) {
        val json = ConfigCodec.encode(cfg, pretty = false)
        dePrefs(context).edit().putString(ModuleConfig.CONFIG_KEY, json).apply()
    }

    private fun syncToXposedAsync(context: Context, cfg: ModuleConfig) {
        val appCtx = context.applicationContext
        Thread { syncToXposed(appCtx, cfg) }.apply {
            isDaemon = true
            start()
        }
    }

    fun syncToXposed(context: Context, cfg: ModuleConfig = _config.value): Boolean {
        val svc = HookStatus.currentService()
        if (svc == null) {
            Log.w(TAG, "ConfigRepository: XposedService not bound, skipping remote sync")
            return false
        }
        val json = ConfigCodec.encode(cfg, pretty = false)
        return ConfigSyncBridge.writeRemoteSync(context, svc, json)
    }
}
