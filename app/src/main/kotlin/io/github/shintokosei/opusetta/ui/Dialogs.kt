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

package io.github.shintokosei.opusetta.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.model.AppOverride
import io.github.shintokosei.opusetta.model.BuildFingerprint
import io.github.shintokosei.opusetta.model.HookFeatures
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassTextField
import java.util.Locale

@Composable
fun DualModalDialog(
    engine: UiEngine,
    show: Boolean,
    title: String,
    summary: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        // Keep GlassDialog composed so glass hide animations complete cleanly.
        GlassDialog(
            onDismissRequest = onDismiss,
            show = show,
            backdrop = LocalGlassBackdrop.current,
            title = title,
            summary = summary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                content = content,
            )
        }
    } else if (show) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Column {
                    M3Text(title, style = MaterialTheme.typography.headlineSmall)
                    if (!summary.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        M3Text(
                            summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    content = content,
                )
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun DualFormInput(
    engine: UiEngine,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (engine == UiEngine.MIUIX) {
        val state = rememberTextFieldState(initialText = value)
        LaunchedEffect(value) {
            if (state.text.toString() != value) {
                state.edit { replace(0, length, value) }
            }
        }
        LaunchedEffect(state.text.toString()) {
            val cur = state.text.toString()
            if (cur != value) onValueChange(cur)
        }
        GlassTextField(
            state = state,
            label = label,
            useLabelAsPlaceholder = false,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { M3Text(label) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AllModuleDialogs(
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    val engine = config.uiEngine

    // 1. Region Inspector / Customizer / Creator
    RegionEditorDialog(engine = engine, config = config, controller = controller, s = s)

    // 2. Custom Device Editor
    DeviceEditorDialog(engine = engine, config = config, controller = controller, s = s)

    // 3. Custom ANDROID_ID Seed Dialog
    SeedEditorDialog(engine = engine, config = config, controller = controller, s = s)

    // 3b. Blocked Countries Editor Dialog
    GuardCountriesDialog(engine = engine, config = config, controller = controller, s = s)

    // 3c. Generated Nearby Wi-Fi Preview Dialog
    NearbyWifiPreviewDialog(engine = engine, config = config, controller = controller, s = s)

    // 4. Per-App Override Dialog
    AppOverrideDialog(engine = engine, config = config, controller = controller, s = s)

    // 5. Reset Confirm Dialog
    DualModalDialog(
        engine = engine,
        show = controller.showResetConfirm,
        title = s.resetConfigTitle,
        summary = s.resetConfigSummary,
        onDismiss = { controller.showResetConfirm = false },
    ) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DualActionButton(
                engine = engine,
                text = s.cancel,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = { controller.showResetConfirm = false },
            )
            DualActionButton(
                engine = engine,
                text = s.confirm,
                primary = true,
                modifier = Modifier.weight(1f),
                onClick = {
                    controller.resetConfig()
                    controller.showResetConfirm = false
                },
            )
        }
    }
}

@Composable
private fun RegionEditorDialog(
    engine: UiEngine,
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    val src = controller.editingRegion
    val isBuiltIn = src != null && config.isBuiltInRegion(src.id)
    val isModifiedBuiltIn = src != null && config.isRegionModified(src.id)
    val isCustomEdit = src != null && !isBuiltIn

    var label by remember(src, controller.showRegionDialog) {
        mutableStateOf(src?.displayLabel(s.isEn) ?: "")
    }
    var iso by remember(src, controller.showRegionDialog) { mutableStateOf(src?.iso ?: "us") }
    var locale by remember(src, controller.showRegionDialog) { mutableStateOf(src?.locale ?: "en_US") }
    var timezone by remember(src, controller.showRegionDialog) { mutableStateOf(src?.timezone ?: "America/New_York") }
    var carrier by remember(src, controller.showRegionDialog) { mutableStateOf(src?.carrier ?: "T-Mobile") }
    var mccMnc by remember(src, controller.showRegionDialog) { mutableStateOf(src?.mccMnc ?: "310260") }
    var city by remember(src, controller.showRegionDialog) { mutableStateOf(src?.city ?: "New York") }
    var latStr by remember(src, controller.showRegionDialog) { mutableStateOf((src?.lat ?: 40.7128).toString()) }
    var lonStr by remember(src, controller.showRegionDialog) { mutableStateOf((src?.lon ?: -74.0060).toString()) }

    val parsedLat = latStr.toDoubleOrNull()
    val parsedLon = lonStr.toDoubleOrNull()
    val isoTrim = iso.trim().uppercase(Locale.ROOT)
    val valid = label.isNotBlank() &&
        isoTrim.length == 2 &&
        mccMnc.trim().length in 5..6 &&
        parsedLat != null && parsedLat in -90.0..90.0 &&
        parsedLon != null && parsedLon in -180.0..180.0

    val dialogTitle = when {
        src == null -> s.t("新增自定义地区", "Add Custom Region")
        isBuiltIn -> s.t("查看 / 自定义预设地区", "Inspect / Customize Preset")
        else -> s.t("编辑自定义地区", "Edit Custom Region")
    }
    val dialogSummary = when {
        src == null -> null
        isModifiedBuiltIn -> s.t("当前预设已自定义，可继续修改或一键恢复内置默认值。", "This built-in preset has custom overrides; edit or restore default below.")
        isBuiltIn -> s.t("内置安全地区预设，可直接查看参数并自定义覆写。", "Built-in safe region preset. Inspect values or customize any field.")
        else -> s.t("自定义地区预设，修改后立即同步。", "Custom region preset. Changes sync immediately.")
    }

    DualModalDialog(
        engine = engine,
        show = controller.showRegionDialog,
        title = dialogTitle,
        summary = dialogSummary,
        onDismiss = { controller.showRegionDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isoTrim.length == 2) {
                DualBodyText(
                    engine = engine,
                    text = "${Identifiers.flagEmoji(isoTrim)} ${Identifiers.countryLabel(isoTrim, s.isEn)}",
                    secondary = true,
                )
            }
            DualFormInput(engine, s.t("名称 (如 瑞士 · 苏黎世)", "Label (e.g. Switzerland · Zurich)"), label, { label = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DualFormInput(engine, s.t("国家码 (2位)", "ISO (2-char)"), iso, { iso = it }, Modifier.weight(1f))
                DualFormInput(engine, "Locale", locale, { locale = it }, Modifier.weight(1f))
            }
            DualFormInput(engine, s.t("时区 (IANA)", "Timezone (IANA)"), timezone, { timezone = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DualFormInput(engine, s.t("运营商", "Carrier"), carrier, { carrier = it }, Modifier.weight(1f))
                DualFormInput(engine, "MCC/MNC", mccMnc, { mccMnc = it }, Modifier.weight(1f))
            }
            DualFormInput(engine, s.t("城市名", "City"), city, { city = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DualFormInput(engine, s.t("纬度 Lat", "Latitude"), latStr, { latStr = it }, Modifier.weight(1f))
                DualFormInput(engine, s.t("经度 Lon", "Longitude"), lonStr, { lonStr = it }, Modifier.weight(1f))
            }

            if (isModifiedBuiltIn) {
                DualActionButton(
                    engine = engine,
                    text = s.restorePresetDefault,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        controller.restoreBuiltInRegion(src.id)
                        controller.showRegionDialog = false
                    },
                )
            } else if (isCustomEdit) {
                DualActionButton(
                    engine = engine,
                    text = s.delete,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        controller.deleteCustomRegion(src.id)
                        controller.showRegionDialog = false
                    },
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.cancel,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.showRegionDialog = false },
                )
                DualActionButton(
                    engine = engine,
                    text = s.save,
                    primary = true,
                    enabled = valid,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val id = src?.id ?: "custom_${System.currentTimeMillis()}"
                        val labelTrim = label.trim()
                        val nextLabelZh = if (isBuiltIn && s.isEn) src.labelZh else labelTrim
                        val nextLabelEn = if (isBuiltIn && !s.isEn) src.labelEn else labelTrim
                        controller.saveRegionPreset(
                            RegionPreset(
                                id = id,
                                labelZh = nextLabelZh,
                                labelEn = nextLabelEn,
                                iso = isoTrim.lowercase(Locale.ROOT),
                                locale = locale.trim().ifBlank { "en_US" },
                                timezone = timezone.trim().ifBlank { "America/New_York" },
                                carrier = carrier.trim().ifBlank { "T-Mobile" },
                                mccMnc = mccMnc.trim(),
                                city = city.trim(),
                                lat = parsedLat ?: 40.7128,
                                lon = parsedLon ?: -74.006,
                                custom = !isBuiltIn,
                            ),
                        )
                        controller.showRegionDialog = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DeviceEditorDialog(
    engine: UiEngine,
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    val src = controller.editingDevice
    var displayName by remember(src, controller.showDeviceDialog) { mutableStateOf(src?.displayName ?: "") }
    var brand by remember(src, controller.showDeviceDialog) { mutableStateOf(src?.brand ?: "google") }
    var manufacturer by remember(src, controller.showDeviceDialog) { mutableStateOf(src?.manufacturer ?: "Google") }
    var model by remember(src, controller.showDeviceDialog) { mutableStateOf(src?.model ?: "Pixel 9") }
    var device by remember(src, controller.showDeviceDialog) { mutableStateOf(src?.device ?: "tokay") }
    var product by remember(src, controller.showDeviceDialog) { mutableStateOf(src?.product ?: "tokay") }

    val valid = brand.isNotBlank() && manufacturer.isNotBlank() && model.isNotBlank() && device.isNotBlank() && product.isNotBlank()

    DualModalDialog(
        engine = engine,
        show = controller.showDeviceDialog,
        title = s.customDeviceAdd,
        onDismiss = { controller.showDeviceDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DualFormInput(engine, s.t("展示名称", "Display Name"), displayName, { displayName = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DualFormInput(engine, "BRAND", brand, { brand = it }, Modifier.weight(1f))
                DualFormInput(engine, "MANUFACTURER", manufacturer, { manufacturer = it }, Modifier.weight(1f))
            }
            DualFormInput(engine, "MODEL", model, { model = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DualFormInput(engine, "DEVICE", device, { device = it }, Modifier.weight(1f))
                DualFormInput(engine, "PRODUCT", product, { product = it }, Modifier.weight(1f))
            }

            if (config.customDevices.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                DualBodyText(engine, s.t("已保存的自定义机型：", "Saved custom devices:"), secondary = true)
                config.customDevices.forEach { d ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DualBodyText(engine, "${d.displayName} (${d.model})", modifier = Modifier.weight(1f))
                        DualActionButton(
                            engine = engine,
                            text = s.delete,
                            primary = false,
                            onClick = { controller.deleteCustomDevice(d.id) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.cancel,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.showDeviceDialog = false },
                )
                DualActionButton(
                    engine = engine,
                    text = s.save,
                    primary = true,
                    enabled = valid,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val id = src?.id ?: "dev_${System.currentTimeMillis()}"
                        controller.saveCustomDevice(
                            BuildFingerprint(
                                id = id,
                                displayName = displayName.trim().ifBlank { "$brand $model" },
                                brand = brand.trim(),
                                manufacturer = manufacturer.trim(),
                                model = model.trim(),
                                device = device.trim(),
                                product = product.trim(),
                                custom = true,
                            ),
                        )
                        controller.showDeviceDialog = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SeedEditorDialog(
    engine: UiEngine,
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    var seed by remember(config.customAndroidIdSeed, controller.showSeedDialog) {
        mutableStateOf(config.customAndroidIdSeed)
    }
    val preview = if (seed.isBlank()) {
        val r = config.findRegion(config.activeRegionId)
        Identifiers.deriveAndroidId("${r.iso}_${r.locale}")
    } else {
        Identifiers.deriveAndroidId(seed.trim())
    }

    DualModalDialog(
        engine = engine,
        show = controller.showSeedDialog,
        title = s.androidIdSeedTitle,
        summary = s.t("留空则按 国家_语言 自动派生；填写任意文本可固定生成新 ID。", "Leave blank for automatic iso_locale seed; enter any string for a custom deterministic ID."),
        onDismiss = { controller.showSeedDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DualFormInput(engine, s.t("种子字符串 (留空=自动)", "Seed string (blank = auto)"), seed, { seed = it })
            DualBodyText(engine, "${s.envAndroidId}: $preview", secondary = true)
            DualActionButton(
                engine = engine,
                text = s.t("随机生成新 ID", "Generate Random ID"),
                primary = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { seed = Identifiers.generateRandomSeed("aid") },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.cancel,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.showSeedDialog = false },
                )
                DualActionButton(
                    engine = engine,
                    text = s.save,
                    primary = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        controller.setCustomAndroidIdSeed(seed)
                        controller.showSeedDialog = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AppOverrideDialog(
    engine: UiEngine,
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    val app = controller.editingAppPackage
    val pkg = app?.packageName.orEmpty()
    val existing = config.appOverrides[pkg]

    var enabled by remember(pkg, controller.showAppOverrideDialog) { mutableStateOf(existing?.enabled ?: true) }
    var inheritGlobal by remember(pkg, controller.showAppOverrideDialog) { mutableStateOf(existing?.inheritGlobal ?: true) }
    var regionId by remember(pkg, controller.showAppOverrideDialog) { mutableStateOf(existing?.regionId ?: config.activeRegionId) }
    var deviceId by remember(pkg, controller.showAppOverrideDialog) { mutableStateOf(existing?.deviceId ?: "") }
    var features by remember(pkg, controller.showAppOverrideDialog) { mutableStateOf(existing?.features ?: config.features) }
    var guard by remember(pkg, controller.showAppOverrideDialog) { mutableStateOf(existing?.guard ?: config.guard) }
    var guardCountriesRaw by remember(pkg, controller.showAppOverrideDialog) {
        mutableStateOf((existing?.guard ?: config.guard).blockedCountries.joinToString(", "))
    }
    val parsedGuardCountries = guardCountriesRaw.split(',', ' ', ';', '\n')
        .map { it.trim().uppercase(Locale.ROOT) }
        .filter { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
        .distinct()
    val isClaudeFamily = pkg in ModuleConfig.RECOMMENDED_PACKAGES

    val regions = config.allRegions
    val devices = config.allDevices
    val regionIdx = regions.indexOfFirst { it.id == regionId }.coerceAtLeast(0)
    val deviceIdx = if (deviceId.isBlank()) 0 else (devices.indexOfFirst { it.id == deviceId } + 1).coerceAtLeast(0)

    DualModalDialog(
        engine = engine,
        show = controller.showAppOverrideDialog && app != null,
        title = app?.label ?: "",
        summary = pkg,
        onDismiss = { controller.showAppOverrideDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DualSwitchRow(
                engine = engine,
                title = s.t("为此应用启用伪装", "Enable spoofing for this app"),
                checked = enabled,
                onCheckedChange = { enabled = it },
            )
            DualSwitchRow(
                engine = engine,
                title = s.t("继承全局配置", "Inherit global profile"),
                summary = s.t("关闭后可为此应用单独指定地区、机型与信号开关", "Turn off to customize region, device, and signals per app"),
                checked = inheritGlobal,
                enabled = enabled,
                onCheckedChange = { inheritGlobal = it },
            )

            if (enabled && !inheritGlobal) {
                DualDivider(engine = engine)
                DualDropdownRow(
                    engine = engine,
                    title = s.sectionRegions,
                    items = regions.map { "${Identifiers.safeFlagPrefix(it.iso)} ${it.displayLabel(s.isEn)}" },
                    selectedIndex = regionIdx,
                    wide = true,
                    onSelectedIndexChange = { idx -> regionId = regions[idx].id },
                )
                DualDropdownRow(
                    engine = engine,
                    title = s.envDeviceModel,
                    items = listOf(s.deviceAutoMatch) + devices.map { it.displayName },
                    selectedIndex = deviceIdx,
                    wide = true,
                    onSelectedIndexChange = { idx -> deviceId = if (idx <= 0) "" else devices[idx - 1].id },
                )
                DualDivider(engine = engine)
                DualSwitchRow(engine, s.hookTelephonyTitle, checked = features.telephony, onCheckedChange = { features = features.copy(telephony = it) })
                DualSwitchRow(engine, s.hookLocaleTitle, checked = features.localeTimezone, onCheckedChange = { features = features.copy(localeTimezone = it) })
                DualSwitchRow(engine, s.hookLocationTitle, checked = features.location, onCheckedChange = { features = features.copy(location = it) })
                DualSwitchRow(engine, s.hookDriftTitle, checked = features.gpsDrift, enabled = features.location, onCheckedChange = { features = features.copy(gpsDrift = it) })
                DualSwitchRow(engine, s.hookBuildTitle, checked = features.deviceBuild, onCheckedChange = { features = features.copy(deviceBuild = it) })
                DualSwitchRow(engine, s.hookAndroidIdTitle, checked = features.androidId, onCheckedChange = { features = features.copy(androidId = it) })
                DualSwitchRow(engine, s.hookWifiTitle, checked = features.wifiSanitize, onCheckedChange = { features = features.copy(wifiSanitize = it) })
                DualSwitchRow(engine, s.hookFakeWifiTitle, checked = features.fakeNearbyWifi, onCheckedChange = { features = features.copy(fakeNearbyWifi = it) })
                DualSwitchRow(engine, s.hookUnmeteredTitle, checked = features.unmeteredNetwork, onCheckedChange = { features = features.copy(unmeteredNetwork = it) })
                Spacer(Modifier.height(6.dp))
                DualBodyText(engine, s.sectionPreLaunchGuard, secondary = true)
                DualSwitchRow(engine, s.guardEnabledTitle, checked = guard.enabled, onCheckedChange = { guard = guard.copy(enabled = it) })
                DualSwitchRow(engine, s.guardSystemTitle, checked = guard.checkSystemSignals, enabled = guard.enabled, onCheckedChange = { guard = guard.copy(checkSystemSignals = it) })
                DualSwitchRow(engine, s.guardStrictRawTitle, checked = guard.strictRawSystem, enabled = guard.enabled, onCheckedChange = { guard = guard.copy(strictRawSystem = it) })
                DualSwitchRow(engine, s.guardExitIpTitle, checked = guard.checkExitIp, enabled = guard.enabled, onCheckedChange = { guard = guard.copy(checkExitIp = it) })
                DualSwitchRow(engine, s.guardRiskyIpTitle, checked = guard.blockRiskyIp, enabled = guard.enabled && guard.checkExitIp, onCheckedChange = { guard = guard.copy(blockRiskyIp = it) })
                DualSwitchRow(engine, s.guardMismatchIpTitle, checked = guard.blockMismatchIp, enabled = guard.enabled && guard.checkExitIp, onCheckedChange = { guard = guard.copy(blockMismatchIp = it) })
                DualSwitchRow(engine, s.guardNonTunProxyTitle, checked = guard.blockNonTunHttpProxy, enabled = guard.enabled, onCheckedChange = { guard = guard.copy(blockNonTunHttpProxy = it) })
                if (guard.enabled) {
                    Spacer(Modifier.height(4.dp))
                    DualFormInput(
                        engine = engine,
                        label = s.guardCountriesTitle,
                        value = guardCountriesRaw,
                        onValueChange = { guardCountriesRaw = it },
                    )
                    DualBodyText(
                        engine = engine,
                        text = if (parsedGuardCountries.isEmpty()) {
                            s.disabledLabel
                        } else {
                            Identifiers.formatCountryList(parsedGuardCountries, s.isEn)
                        },
                        secondary = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        DualActionButton(
                            engine = engine,
                            text = s.guardPresetCn3,
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = { guardCountriesRaw = "CN, HK, MO" },
                        )
                        DualActionButton(
                            engine = engine,
                            text = s.guardPresetUsJp,
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = { guardCountriesRaw = "US, JP, GB" },
                        )
                        DualActionButton(
                            engine = engine,
                            text = s.guardPresetClear,
                            primary = false,
                            modifier = Modifier.weight(0.75f),
                            onClick = { guardCountriesRaw = "" },
                        )
                    }
                    if (isClaudeFamily) {
                        DualBodyText(engine = engine, text = s.claudeGuardFixedNote, secondary = true)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.cancel,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.showAppOverrideDialog = false },
                )
                DualActionButton(
                    engine = engine,
                    text = s.save,
                    primary = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val nextGuard = guard.copy(blockedCountries = parsedGuardCountries)
                        val next = if (enabled && inheritGlobal) {
                            null
                        } else {
                            AppOverride(
                                packageName = pkg,
                                enabled = enabled,
                                inheritGlobal = inheritGlobal,
                                regionId = if (inheritGlobal) null else regionId,
                                deviceId = if (inheritGlobal) null else deviceId,
                                features = if (inheritGlobal) null else features,
                                guard = if (inheritGlobal) null else nextGuard,
                            )
                        }
                        controller.saveAppOverride(next)
                        controller.showAppOverrideDialog = false
                    },
                )
            }
        }
    }
}

@Composable
private fun GuardCountriesDialog(
    engine: UiEngine,
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    var raw by remember(config.guard.blockedCountries, controller.showGuardCountriesDialog) {
        mutableStateOf(config.guard.blockedCountries.joinToString(", "))
    }
    val parsed = raw.split(',', ' ', ';', '\n')
        .map { it.trim().uppercase(Locale.ROOT) }
        .filter { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
        .distinct()

    DualModalDialog(
        engine = engine,
        show = controller.showGuardCountriesDialog,
        title = s.guardCountriesTitle,
        summary = s.guardCountriesHint,
        onDismiss = { controller.showGuardCountriesDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DualFormInput(engine, "ISO (e.g. CN, HK, MO)", raw, { raw = it })
            DualBodyText(
                engine = engine,
                text = if (parsed.isEmpty()) s.disabledLabel else Identifiers.formatCountryList(parsed, s.isEn),
                secondary = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.guardPresetCn3,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { raw = "CN, HK, MO" },
                )
                DualActionButton(
                    engine = engine,
                    text = s.guardPresetStrict,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { raw = "CN, HK, MO, RU, BY, KP, IR, CU, SY" },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.cancel,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.showGuardCountriesDialog = false },
                )
                DualActionButton(
                    engine = engine,
                    text = s.save,
                    primary = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        controller.updateGuard { it.copy(blockedCountries = parsed) }
                        controller.showGuardCountriesDialog = false
                    },
                )
            }
        }
    }
}

@Composable
private fun NearbyWifiPreviewDialog(
    engine: UiEngine,
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    val eff = config.effectiveFor(ModuleConfig.RECOMMENDED_PACKAGE)
    val aps = remember(eff.region.iso, eff.region.city, eff.wifiSeed, eff.features.nearbyWifiCount) {
        Identifiers.generateNearbyWifi(
            eff.region.iso,
            eff.region.city,
            eff.wifiSeed,
            eff.features.nearbyWifiCount,
        )
    }

    DualModalDialog(
        engine = engine,
        show = controller.showDisableMasterConfirm,
        title = s.disableMasterTitle,
        summary = s.disableMasterMessage,
        onDismiss = { controller.showDisableMasterConfirm = false },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DualActionButton(
                engine = engine,
                text = s.cancel,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = { controller.showDisableMasterConfirm = false },
            )
            DualActionButton(
                engine = engine,
                text = s.disableMasterConfirm,
                primary = true,
                modifier = Modifier.weight(1f),
                onClick = {
                    controller.showDisableMasterConfirm = false
                    controller.setMasterEnabled(false)
                },
            )
        }
    }

    DualModalDialog(
        engine = engine,
        show = controller.showLicensesDialog,
        title = s.aboutLicensesTitle,
        summary = s.aboutLicensesSummary,
        onDismiss = { controller.showLicensesDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "libxposed API & Service" to "Apache License 2.0",
                "Miuix (KMP UI / Blur / Glass)" to "Apache License 2.0",
                "AndroidX Compose & Material 3" to "Apache License 2.0",
                "Material Kolor (HCT Spec2025)" to "MIT License",
                "Twemoji Mozilla (Flag Subset)" to "CC-BY 4.0 / Apache 2.0",
            ).forEach { (lib, lic) ->
                DualMetricTile(engine = engine, label = lic, value = lib, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(4.dp))
            DualActionButton(
                engine = engine,
                text = s.close,
                primary = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = { controller.showLicensesDialog = false },
            )
        }
    }

    DualModalDialog(
        engine = engine,
        show = controller.showWifiPreviewDialog,
        title = s.wifiPreviewTitle,
        summary = "${s.wifiPreviewSummary}\n${Identifiers.countryLabel(eff.region.iso, s.isEn)} · ${eff.region.city}",
        onDismiss = { controller.showWifiPreviewDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimatedContent(
                targetState = aps,
                transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(150))) },
                label = "nearbyWifiListTransition",
            ) { list ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { ap ->
                        val band = if (ap.frequency >= 5000) "5 GHz" else "2.4 GHz"
                        val sec = if (ap.capabilities.contains("SAE")) "WPA2/WPA3" else "WPA2"
                        DualMetricTile(
                            engine = engine,
                            label = "${ap.bssid} · $band (${ap.frequency} MHz)",
                            value = "${ap.ssid}  (${ap.level} dBm · $sec)",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DualActionButton(
                    engine = engine,
                    text = s.wifiRegenerateBatch,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.regenerateWifiSeed() },
                )
                DualActionButton(
                    engine = engine,
                    text = s.close,
                    primary = true,
                    modifier = Modifier.weight(1f),
                    onClick = { controller.showWifiPreviewDialog = false },
                )
            }
        }
    }
}
