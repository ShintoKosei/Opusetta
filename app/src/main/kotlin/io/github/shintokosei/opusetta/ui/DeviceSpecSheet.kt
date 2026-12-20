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

package io.github.shintokosei.opusetta.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import io.github.shintokosei.opusetta.model.BuildFingerprint
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassBottomSheet

@Composable
internal fun DeviceSpecGridContent(
    engine: UiEngine,
    device: BuildFingerprint,
    s: Strings,
    secondaryColor: Color,
    primaryTextColor: Color,
    showMediaDrm: Boolean,
    context: Context,
    installSalt: String = "",
) {
    val rel = Identifiers.resolveAlignedAndroidRelease(Build.VERSION.RELEASE.orEmpty(), device.androidRelease, fallback = "")
    val patch = device.securityPatch.ifBlank { Build.VERSION.SECURITY_PATCH.orEmpty() }
    val hw = remember(device, rel, installSalt) { Identifiers.deriveDeviceHardware(device, rel, installSalt) }
    val previewFingerprint = remember(device, rel, installSalt) {
        Identifiers.deriveBuildFingerprint(
            fp = device,
            release = rel,
            buildId = Build.ID.orEmpty(),
            incremental = Build.VERSION.INCREMENTAL.orEmpty(),
            installSalt = installSalt,
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpecCell("Build.BRAND", device.brand, secondaryColor, primaryTextColor, Modifier.weight(1f))
        SpecCell("Build.MANUFACTURER", device.manufacturer, secondaryColor, primaryTextColor, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpecCell("Build.MODEL", device.model, secondaryColor, primaryTextColor, Modifier.weight(1f))
        SpecCell("Build.DEVICE", device.device, secondaryColor, primaryTextColor, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpecCell("Build.PRODUCT", device.product, secondaryColor, primaryTextColor, Modifier.weight(1f))
        SpecCell("Android / Patch", if (patch.isNotBlank()) "$rel · $patch" else rel, secondaryColor, primaryTextColor, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpecCell("Baseband", hw.radioVersion, secondaryColor, primaryTextColor, Modifier.weight(1f))
        SpecCell("Bootloader", hw.bootloader, secondaryColor, primaryTextColor, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpecCell("TAC", hw.tac8, secondaryColor, primaryTextColor, Modifier.weight(1f))
        if (showMediaDrm) {
            SpecCell("Widevine / HDCP", "L1 · HDCP 2.3", secondaryColor, primaryTextColor, Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
    }

    val fpBg = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(fpBg)
            .clickable {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("fingerprint", previewFingerprint))
                Toast.makeText(context, s.fingerprintCopiedMsg, Toast.LENGTH_SHORT).show()
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (engine == UiEngine.MIUIX) {
                Text(text = "Build.FINGERPRINT", style = MiuixTheme.textStyles.footnote1, color = secondaryColor)
                Text(text = s.tapToCopyHint, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.primary)
            } else {
                M3Text(text = "Build.FINGERPRINT", style = MaterialTheme.typography.labelSmall, color = secondaryColor)
                M3Text(text = s.tapToCopyHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (engine == UiEngine.MIUIX) {
            Text(
                text = previewFingerprint,
                style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
                color = primaryTextColor,
            )
        } else {
            M3Text(
                text = previewFingerprint,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = primaryTextColor,
            )
        }
    }
}

@Composable
private fun SpecCell(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        M3Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        M3Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeviceDetailBottomSheet(
    show: Boolean,
    engine: UiEngine,
    device: BuildFingerprint,
    modeTag: String,
    s: Strings,
    onDismiss: () -> Unit,
    installSalt: String = "",
) {
    val context = LocalContext.current
    val secondaryColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryTextColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
    val badgeBg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
    val badgeFg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer

    @Composable
    fun SheetBody(innerPad: PaddingValues) {
        val baseMod = Modifier.fillMaxWidth().heightIn(max = 540.dp)
        val scrollMod = if (engine == UiEngine.MIUIX) {
            baseMod
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = innerPad.calculateTopPadding() + 8.dp, bottom = innerPad.calculateBottomPadding() + 24.dp)
        } else {
            baseMod
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)
        }
        Column(modifier = scrollMod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DualBadge(engine = engine, text = modeTag, containerColor = badgeBg, contentColor = badgeFg)
            DeviceSpecGridContent(
                engine = engine,
                device = device,
                s = s,
                secondaryColor = secondaryColor,
                primaryTextColor = primaryTextColor,
                showMediaDrm = true,
                context = context,
                installSalt = installSalt,
            )
        }
    }

    if (engine == UiEngine.MIUIX) {
        GlassBottomSheet(
            onDismissRequest = onDismiss,
            show = show,
            backdrop = LocalGlassBackdrop.current,
            progressiveBlur = true,
            title = device.displayName,
        ) { innerPad ->
            SheetBody(innerPad)
        }
    } else if (show) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            M3Text(
                text = device.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            SheetBody(PaddingValues())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WirelessDetailBottomSheet(
    show: Boolean,
    engine: UiEngine,
    regionIso: String,
    wifiSanitize: Boolean,
    unmeteredNetwork: Boolean,
    masterEnabled: Boolean,
    s: Strings,
    onDismiss: () -> Unit,
) {
    val secondaryColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryTextColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
    val wifiActive = masterEnabled && wifiSanitize
    val netActive = masterEnabled && unmeteredNetwork

    @Composable
    fun SheetBody(innerPad: PaddingValues) {
        val scrollMod = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (engine == UiEngine.MIUIX) innerPad.calculateTopPadding() + 8.dp else 4.dp,
                bottom = if (engine == UiEngine.MIUIX) innerPad.calculateBottomPadding() + 24.dp else 24.dp,
            )
        Column(modifier = scrollMod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecCell(
                    label = if (s.isEn) "Wi-Fi Standard" else "Wi-Fi 协议标准",
                    value = if (wifiActive) "Wi-Fi 6 (802.11ax)" else s.envPassthrough,
                    labelColor = secondaryColor,
                    valueColor = primaryTextColor,
                    modifier = Modifier.weight(1f),
                )
                SpecCell(
                    label = if (s.isEn) "WAPI Isolation" else "WAPI 隔离",
                    value = if (wifiActive) (if (s.isEn) "Disabled (Hidden)" else "已关闭 · 隐藏") else s.envPassthrough,
                    labelColor = secondaryColor,
                    valueColor = primaryTextColor,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecCell(
                    label = if (s.isEn) "Wi-Fi Country" else "Wi-Fi 国家码",
                    value = if (wifiActive) regionIso.uppercase() else s.envPassthrough,
                    labelColor = secondaryColor,
                    valueColor = primaryTextColor,
                    modifier = Modifier.weight(1f),
                )
                SpecCell(
                    label = if (s.isEn) "Proxy Concealment" else "系统代理隐藏",
                    value = if (netActive) (if (s.isEn) "Hidden (Direct)" else "已隐藏 · 直连态") else s.envPassthrough,
                    labelColor = secondaryColor,
                    valueColor = primaryTextColor,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SpecCell(
                    label = if (s.isEn) "IPv6 Sanitization" else "IPv6 链路净化",
                    value = if (netActive) (if (s.isEn) "Sanitized (IPv4 Only)" else "已净化 · 仅 IPv4") else s.envPassthrough,
                    labelColor = secondaryColor,
                    valueColor = primaryTextColor,
                    modifier = Modifier.weight(1f),
                )
                SpecCell(
                    label = if (s.isEn) "Network Transport" else "网络传输特征",
                    value = if (netActive) (if (s.isEn) "Unmetered · VPN Masked" else "非计费 · 隐藏 VPN") else s.envPassthrough,
                    labelColor = secondaryColor,
                    valueColor = primaryTextColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (engine == UiEngine.MIUIX) {
        GlassBottomSheet(
            onDismissRequest = onDismiss,
            show = show,
            backdrop = LocalGlassBackdrop.current,
            progressiveBlur = true,
            title = s.envWirelessNetwork,
        ) { innerPad ->
            SheetBody(innerPad)
        }
    } else if (show) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            M3Text(
                text = s.envWirelessNetwork,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            SheetBody(PaddingValues())
        }
    }
}
