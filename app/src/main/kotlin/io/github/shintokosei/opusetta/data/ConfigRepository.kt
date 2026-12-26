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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import io.github.shintokosei.opusetta.SCNC_BYTECODE_NOTICE
import io.github.shintokosei.opusetta.ScncLicenseGuard
import io.github.shintokosei.opusetta.hook.ConfigSyncBridge
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.RegionSpotRandomizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@ScncLicenseGuard(SCNC_BYTECODE_NOTICE)
object ConfigRepository {
    private const val TAG = "Opusetta"

    private val _config = MutableStateFlow(ModuleConfig())
    val config: StateFlow<ModuleConfig> = _config.asStateFlow()

    @Volatile private var initialized = false
    private val syncExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "Opusetta-cfg-sync").apply { isDaemon = true }
    }
    @Volatile private var pendingSyncContext: Context? = null
    private val syncPending = AtomicBoolean(false)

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
            val withSeeds = if (decoded.customAndroidIdSeed.isBlank() || decoded.wifiSeed.isBlank()) {
                decoded.copy(
                    customAndroidIdSeed = decoded.customAndroidIdSeed.ifBlank { io.github.shintokosei.opusetta.model.Identifiers.randomHex(16) },
                    wifiSeed = decoded.wifiSeed.ifBlank { io.github.shintokosei.opusetta.model.Identifiers.randomHex(12) },
                )
            } else {
                decoded
            }
            val migrated = RegionSpotRandomizer.ensureActiveSpots(withSeeds)
            _config.value = migrated
            if (migrated != decoded) {
                persistLocal(context, migrated)
                syncToXposedAsync(context, migrated)
            }
        } else {
            val initial = RegionSpotRandomizer.ensureActiveSpots(
                ModuleConfig(
                    customAndroidIdSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(16),
                    wifiSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(12),
                ),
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
        val fresh = RegionSpotRandomizer.ensureActiveSpots(
            ModuleConfig(
                customAndroidIdSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(16),
                wifiSeed = io.github.shintokosei.opusetta.model.Identifiers.randomHex(12),
                uiEngine = cur.uiEngine,
                glassBlurEnabled = cur.glassBlurEnabled,
                monetEnabled = cur.monetEnabled,
                seedColorIndex = cur.seedColorIndex,
                themeMode = cur.themeMode,
                language = cur.language,
            ),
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
        pendingSyncContext = context.applicationContext ?: context
        if (syncPending.compareAndSet(false, true)) {
            syncExecutor.execute {
                while (syncPending.getAndSet(false)) {
                    val ctx = pendingSyncContext ?: continue
                    runCatching { syncToXposed(ctx, _config.value) }
                }
            }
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
