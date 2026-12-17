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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.IpGeo
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

@Composable
fun OverviewTab(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    s: Strings,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val engine = config.uiEngine
    val statusColors = LocalStatusColors.current
    val effective = config.effectiveFor(ModuleConfig.RECOMMENDED_PACKAGE)
    val activeRegion = effective.region
    val ip = controller.ipResult

    val pinnedQuick = config.sortedRegions.filter { config.isRegionPinned(it.id) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        // 1A. LSPosed / KernelSU Style Hero Status Card + Dual Stat Row (InstallerX Revived style)
        item(key = "lsp_hero_card") {
            Spacer(Modifier.height(6.dp))
            ModuleStatusHeroCard(
                engine = engine,
                config = config,
                hookState = hookState,
                s = s,
            )
            OverviewQuickStatsRow(
                engine = engine,
                scopedCount = hookState.scope.size,
                activeFeaturesCount = if (config.masterEnabled) config.features.activeGroupCount() else 0,
                s = s,
                onClickScoped = { controller.requestedTabIndex = 2 },
                onClickFeatures = { controller.requestedTabIndex = 3 },
            )
        }

        // 1B. Exit IP Card (marquee IP, newline Region + ID, refresh top-right, Local IP Check bottom-right)
        item(key = "exit_ip_card") {
            DualGroupCard(
                engine = engine,
                insideMargin = PaddingValues(16.dp),
            ) {
                // Header row: label left, Refresh button top-right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DualBodyText(engine = engine, text = s.exitIp, secondary = true)
                    if (engine == UiEngine.MIUIX) {
                        IconButton(
                            onClick = { controller.refreshIp() },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
                                contentDescription = s.refresh,
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    } else {
                        M3IconButton(
                            onClick = { controller.refreshIp() },
                            modifier = Modifier.size(34.dp),
                        ) {
                            M3Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = s.refresh,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Line 1: IP address (masked by default; tap toggles masked <-> full IP)
                var revealExitIp by rememberSaveable { mutableStateOf(false) }
                val ipLineText = when {
                    controller.ipBusy && ip == null -> s.checking
                    ip != null -> if (revealExitIp) ip.ip else maskIpAddress(ip.ip)
                    controller.ipError != null -> s.checkFailedRetry
                    else -> s.tapToCheck
                }
                var ipFontSizeSp by remember(ipLineText) { mutableFloatStateOf(20f) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            if (ip != null) {
                                revealExitIp = !revealExitIp
                            } else {
                                controller.refreshIp()
                            }
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            text = ipLineText,
                            style = MiuixTheme.textStyles.title3.copy(fontSize = ipFontSizeSp.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            onTextLayout = { res ->
                                if (res.didOverflowWidth && ipFontSizeSp > 10f) {
                                    ipFontSizeSp = (ipFontSizeSp - 1f).coerceAtLeast(10f)
                                }
                            },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (ip != null) {
                            Icon(
                                painter = rememberSymbolPainter(
                                    if (revealExitIp) MiuixIcons.Symbol.Show else MiuixIcons.Symbol.Hide,
                                ),
                                contentDescription = s.exitIpMaskToggleDesc,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        M3Text(
                            text = ipLineText,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = ipFontSizeSp.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            onTextLayout = { res ->
                                if (res.didOverflowWidth && ipFontSizeSp > 10f) {
                                    ipFontSizeSp = (ipFontSizeSp - 1f).coerceAtLeast(10f)
                                }
                            },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (ip != null) {
                            M3Icon(
                                imageVector = if (revealExitIp) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = s.exitIpMaskToggleDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Line 2: Newline showing Flag + Region/City + ASN/Colo ID
                if (ip != null) {
                    Spacer(Modifier.height(6.dp))
                    val displayIsp = ip.displayIsp(s.isEn)
                    val regionAndId = listOfNotNull(
                        ip.country.takeIf { it.isNotBlank() }?.let { Identifiers.countryLabel(it, s.isEn) },
                        ip.city.takeIf { it.isNotBlank() },
                        displayIsp.takeIf { it.isNotBlank() },
                        ip.asn.takeIf { it.isNotBlank() } ?: ip.colo.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (ip.country.isNotBlank()) {
                            DualFlagBadge(engine = engine, iso = ip.country)
                        }
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = regionAndId.ifBlank { "-" },
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            M3Text(
                                text = regionAndId.ifBlank { "-" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Bottom row: Left = IP type badge, Right = 本机IP体检
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (ip != null) {
                            val homeScore = ip.effectiveRiskScore()
                            val reportMatchesIp = controller.ipAuditReport != null &&
                                (io.github.shintokosei.opusetta.data.IpAudit.lastAuditIp.isBlank() ||
                                    io.github.shintokosei.opusetta.data.IpAudit.lastAuditIp == ip.ip)
                            val manualScore = if (reportMatchesIp) {
                                controller.ipAuditReport?.riskScore ?: homeScore
                            } else {
                                homeScore
                            }
                            val kindText = ip.kindLabel(s.isEn)
                            val badgeText = "$kindText · ${s.ipRiskScoreLabel(manualScore)}"
                            val isDanger = ip.risky || manualScore >= 50
                            val dangerFg = if (engine == UiEngine.MIUIX) Color(0xFFD93025) else MaterialTheme.colorScheme.error
                            val dangerBg = if (engine == UiEngine.MIUIX) Color(0x26D93025) else MaterialTheme.colorScheme.errorContainer
                            DualBadge(
                                engine = engine,
                                text = badgeText,
                                containerColor = if (isDanger) dangerBg else statusColors.okContainer,
                                contentColor = if (isDanger) dangerFg else statusColors.ok,
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    DualActionButton(
                        engine = engine,
                        text = s.ipAuditAction,
                        primary = true,
                        onClick = {
                            controller.showIpAuditSheet = true
                            controller.runIpAudit(config, hookState)
                        },
                    )
                }

                // Optional sync action on its own row so it never gets squeezed by the badge / audit button
                val matched = ip?.let { config.findRegionByIso(it.country) }
                if (matched != null && !matched.iso.equals(activeRegion.iso, ignoreCase = true)) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DualActionButton(
                            engine = engine,
                            text = s.applyMatchedRegion,
                            primary = false,
                            onClick = { controller.selectRegion(matched.id) },
                        )
                    }
                }

                if (ip != null && ip.isHostingEffective()) {
                    Spacer(Modifier.height(10.dp))
                    DualBannerNote(engine, s.ipDatacenterWarn, statusColors.warn, statusColors.warnContainer)
                } else if (ip != null && ip.isProxyEffective()) {
                    Spacer(Modifier.height(10.dp))
                    DualBannerNote(engine, s.ipProxyWarn, statusColors.warn, statusColors.warnContainer)
                }

                if (ip != null && ip.country.isNotBlank() && !ip.country.equals(activeRegion.iso, ignoreCase = true)) {
                    Spacer(Modifier.height(8.dp))
                    DualBannerNote(
                        engine = engine,
                        text = s.ipMismatchWarn(
                            Identifiers.countryLabel(ip.country, s.isEn),
                            Identifiers.countryLabel(activeRegion.iso, s.isEn),
                        ),
                        accentColor = statusColors.warn,
                        containerColor = statusColors.warnContainer,
                    )
                }
            }
        }

        // 2. Spoof Region Selector Entry (Tap to open full Region Explorer; Long-press to customize)
        item(key = "regions_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DualSectionTitle(engine = engine, text = s.sectionRegions)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            controller.editingRegion = null
                            controller.showRegionDialog = true
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (engine == UiEngine.MIUIX) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Add),
                            contentDescription = s.addCustomRegion,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = s.addCustomRegion,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    } else {
                        M3Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = s.addCustomRegion,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        M3Text(
                            text = s.addCustomRegion,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        item(key = "active_region_entry") {
            ActiveRegionEntryCard(
                engine = engine,
                preset = activeRegion,
                totalCount = config.allRegions.size,
                modified = config.isRegionModified(activeRegion.id),
                s = s,
                onOpenPicker = { controller.showRegionPickerSheet = true },
                onLongPressInspect = {
                    controller.editingRegion = activeRegion
                    controller.showRegionDialog = true
                },
            )
        }

        // 3. Home displays ONLY favorited/pinned regions (clean hint card if empty)
        if (pinnedQuick.isEmpty()) {
            item(key = "pinned_empty_hint") {
                val hintBg = if (engine == UiEngine.MIUIX) {
                    MiuixTheme.colorScheme.surfaceContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (engine == UiEngine.MIUIX) 12.dp else 16.dp)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(hintBg)
                        .clickable { controller.showRegionPickerSheet = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DualBodyText(engine = engine, text = s.pinnedHomeEmptyTitle)
                        DualBodyText(engine = engine, text = s.pinnedHomeEmptySummary, secondary = true)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (engine == UiEngine.MIUIX) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Favorites),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        M3Icon(
                            imageVector = Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else {
            item(key = "pinned_home_hdr") {
                DualSectionTitle(
                    engine = engine,
                    text = "${s.pinnedRegionsSection} (${pinnedQuick.size})",
                )
            }
            val rows = pinnedQuick.chunked(2)
            items(rows.size, key = { idx -> "quick_region_row_${rows[idx].first().id}" }) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (engine == UiEngine.MIUIX) 12.dp else 16.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { preset ->
                        RegionQuickTile(
                            engine = engine,
                            preset = preset,
                            selected = preset.id == config.activeRegionId,
                            pinned = true,
                            modified = config.isRegionModified(preset.id),
                            s = s,
                            onSelect = { controller.selectRegion(preset.id) },
                            onTogglePin = { controller.togglePinRegion(preset.id) },
                            onLongPress = {
                                controller.editingRegion = preset
                                controller.showRegionDialog = true
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. Core Switches (divider-free modern card)
        item(key = "quick_switches") {
            Spacer(Modifier.height(2.dp))
            DualGroupCard(engine = engine) {
                DualSwitchRow(
                    engine = engine,
                    title = s.masterSwitchTitle,
                    summary = s.masterSwitchSummary,
                    checked = config.masterEnabled,
                    onCheckedChange = controller::requestMasterToggle,
                )
                DualSwitchRow(
                    engine = engine,
                    title = s.ipLinkTitle,
                    summary = s.ipLinkSummary,
                    checked = config.ipAutoLink,
                    onCheckedChange = controller::setIpAutoLink,
                )
                DualSwitchRow(
                    engine = engine,
                    title = s.guardEnabledTitle,
                    summary = s.guardEnabledSummary,
                    checked = config.guard.enabled,
                    onCheckedChange = { v -> controller.updateGuard { it.copy(enabled = v) } },
                )
            }
        }

        // 5. Effective Environment Preview (Symmetric 50/50 + Full-Width Aligned Grid)
        item(key = "env_preview") {
            DualSectionTitle(engine = engine, text = s.sectionEnvPreview)
            DualGroupCard(
                engine = engine,
                insideMargin = PaddingValues(12.dp),
            ) {
                val locStr = String.format(Locale.ROOT, "%.4f, %.4f", activeRegion.lat, activeRegion.lon) +
                    if (config.features.gpsDrift) s.driftOnFormat(config.features.gpsDriftSeconds, config.features.gpsDriftMeters) else ""
                val enabledCount = config.features.activeGroupCount()
                val guardCountrySummary = Identifiers.formatCountryList(config.guard.normalizedBlockedCountries, s.isEn)
                val nearbyWifiPreview = if (config.features.wifiSanitize && config.features.fakeNearbyWifi) {
                    val aps = Identifiers.generateNearbyWifi(activeRegion.iso, activeRegion.city, effective.wifiSeed, config.features.nearbyWifiCount)
                    val head = aps.firstOrNull()
                    if (head != null) "${head.ssid} (${head.bssid}) · ${aps.size} APs" else "${aps.size} APs"
                } else {
                    null
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        DualMetricTile(
                            engine = engine,
                            label = s.envCountryCarrier,
                            value = "${Identifiers.countryLabel(activeRegion.iso, s.isEn)} · ${activeRegion.carrier}",
                            highlight = true,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        DualMetricTile(
                            engine = engine,
                            label = s.envMccMnc,
                            value = activeRegion.mccMnc,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    var showDeviceDetailSheet by remember { mutableStateOf(false) }
    var showWirelessDetailSheet by remember { mutableStateOf(false) }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        DualMetricTile(
                            engine = engine,
                            label = s.envLocaleTz,
                            value = "${activeRegion.locale}\n${activeRegion.timezone}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        val deviceSpoofActive = config.masterEnabled && config.features.deviceBuild
                        val previewDevice = if (deviceSpoofActive) {
                            effective.device
                        } else {
                            remember {
                                io.github.shintokosei.opusetta.model.BuildFingerprint(
                                    id = "real_device",
                                    displayName = "${android.os.Build.BRAND} ${android.os.Build.MODEL}",
                                    brand = android.os.Build.BRAND.orEmpty(),
                                    manufacturer = android.os.Build.MANUFACTURER.orEmpty(),
                                    model = android.os.Build.MODEL.orEmpty(),
                                    device = android.os.Build.DEVICE.orEmpty(),
                                    product = android.os.Build.PRODUCT.orEmpty(),
                                    androidRelease = android.os.Build.VERSION.RELEASE.orEmpty(),
                                    securityPatch = android.os.Build.VERSION.SECURITY_PATCH.orEmpty(),
                                    baseband = runCatching { android.os.Build.getRadioVersion().orEmpty() }.getOrDefault(""),
                                    bootloader = android.os.Build.BOOTLOADER.orEmpty(),
                                    fingerprint = android.os.Build.FINGERPRINT.orEmpty(),
                                )
                            }
                        }
                        DualMetricTile(
                            engine = engine,
                            label = s.envDeviceModel,
                            value = "${previewDevice.brand}\n${previewDevice.model}",
                            actionHint = s.tapToViewDevice,
                            onClick = { showDeviceDetailSheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        DualMetricTile(
                            engine = engine,
                            label = s.envAndroidId,
                            value = if (config.features.androidId) Identifiers.deriveAndroidId(effective.androidIdSeed) else s.disabledLabel,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        DualMetricTile(
                            engine = engine,
                            label = s.envSignals,
                            value = if (config.masterEnabled) "$enabledCount / ${io.github.shintokosei.opusetta.model.HookFeatures.TOTAL_GROUPS}" else s.disabledLabel,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        val wirelessLine1 = if (config.masterEnabled && config.features.wifiSanitize) s.envWifi6WapiOff else s.envPassthrough
                        val wirelessLine2 = if (config.masterEnabled && config.features.unmeteredNetwork) s.envProxyHiddenIpv6 else s.envPassthrough
                        val mediaLine1 = if (config.masterEnabled && config.features.deviceBuild) s.envPlayStore else s.envPassthrough
                        val mediaLine2 = if (config.masterEnabled && config.features.androidId) s.envWidevineDrm else s.envPassthrough
                        DualMetricTile(
                            engine = engine,
                            label = s.envWirelessNetwork,
                            value = "$wirelessLine1\n$wirelessLine2",
                            actionHint = s.tapToViewDevice,
                            onClick = { showWirelessDetailSheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        DualMetricTile(
                            engine = engine,
                            label = s.envInstallerMedia,
                            value = "$mediaLine1\n$mediaLine2",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    val deviceSpoofOn = config.masterEnabled && config.features.deviceBuild
                    val sheetDevice = if (deviceSpoofOn) {
                        effective.device
                    } else {
                        remember {
                            io.github.shintokosei.opusetta.model.BuildFingerprint(
                                id = "real_device",
                                displayName = "${android.os.Build.BRAND} ${android.os.Build.MODEL}",
                                brand = android.os.Build.BRAND.orEmpty(),
                                manufacturer = android.os.Build.MANUFACTURER.orEmpty(),
                                model = android.os.Build.MODEL.orEmpty(),
                                device = android.os.Build.DEVICE.orEmpty(),
                                product = android.os.Build.PRODUCT.orEmpty(),
                                androidRelease = android.os.Build.VERSION.RELEASE.orEmpty(),
                                securityPatch = android.os.Build.VERSION.SECURITY_PATCH.orEmpty(),
                                baseband = runCatching { android.os.Build.getRadioVersion().orEmpty() }.getOrDefault(""),
                                bootloader = android.os.Build.BOOTLOADER.orEmpty(),
                                fingerprint = android.os.Build.FINGERPRINT.orEmpty(),
                            )
                        }
                    }
                    DeviceDetailBottomSheet(
                        show = showDeviceDetailSheet,
                        engine = engine,
                        device = sheetDevice,
                        modeTag = when {
                            !deviceSpoofOn -> if (s.isEn) "Real Device · ${s.envPassthrough}" else "真实设备 · ${s.envPassthrough}"
                            config.activeDeviceId.isBlank() -> "${s.deviceAutoMatch} · ${activeRegion.displayLabel(s.isEn)}"
                            else -> effective.device.displayName
                        },
                        s = s,
                        onDismiss = { showDeviceDetailSheet = false },
                        installSalt = if (deviceSpoofOn) config.customAndroidIdSeed else "",
                    )
                    WirelessDetailBottomSheet(
                        show = showWirelessDetailSheet,
                        engine = engine,
                        regionIso = activeRegion.iso,
                        wifiSanitize = config.features.wifiSanitize,
                        unmeteredNetwork = config.features.unmeteredNetwork,
                        masterEnabled = config.masterEnabled,
                        s = s,
                        onDismiss = { showWirelessDetailSheet = false },
                    )
                    DualMetricTile(
                        engine = engine,
                        label = s.envLocation,
                        value = if (config.features.location) "${activeRegion.city} ($locStr)" else s.disabledLabel,
                        actionHint = if (config.features.location) s.tapToPickLocation else null,
                        onClick = if (config.features.location) ({ controller.requestedTabIndex = 1 }) else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AnimatedVisibility(
                        visible = nearbyWifiPreview != null,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                    ) {
                        DualMetricTile(
                            engine = engine,
                            label = s.envNearbyWifi,
                            value = nearbyWifiPreview.orEmpty(),
                            actionHint = s.tapToViewWifi,
                            onClick = { controller.showWifiPreviewDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    DualMetricTile(
                        engine = engine,
                        label = s.envGuard,
                        value = if (config.guard.enabled) {
                            "${s.enabledLabel} · ${guardCountrySummary.ifBlank { s.disabledLabel }}"
                        } else {
                            s.disabledLabel
                        },
                        highlight = config.guard.enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Bottom spacer without footer disclaimer/version
        item(key = "home_bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OverviewQuickStatsRow(
    engine: UiEngine,
    scopedCount: Int,
    activeFeaturesCount: Int,
    s: Strings,
    onClickScoped: () -> Unit,
    onClickFeatures: () -> Unit,
) {
    val hPad = if (engine == UiEngine.MIUIX) 12.dp else 16.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad)
            .padding(bottom = 12.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        @Composable
        fun StatTile(title: String, count: Int, onClick: () -> Unit, modifier: Modifier) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val hovered by interaction.collectIsHoveredAsState()
            val scale by animateFloatAsState(
                targetValue = when {
                    pressed -> 0.95f
                    hovered -> 1.02f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "statCardHover",
            )
            val cardModifier = modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            if (engine == UiEngine.MIUIX) {
                Card(
                    modifier = cardModifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    ),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = count.toString(),
                        style = MiuixTheme.textStyles.title2,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onBackground,
                    )
                }
            } else {
                M3Surface(
                    modifier = cardModifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick,
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        M3Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        M3Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        StatTile(s.statScopedTitle, scopedCount, onClickScoped, Modifier.weight(1f))
        StatTile(s.statFeaturesTitle, activeFeaturesCount, onClickFeatures, Modifier.weight(1f))
    }
}

private val GENERIC_PKG_PREFIXES = setOf(
    "com", "org", "net", "io", "app", "cn", "co", "me", "tv", "gg", "jp", "uk", "de", "fr",
    "gov", "edu", "dev", "xyz", "top", "github", "gitlab",
)
private val GENERIC_PKG_SUFFIXES = setOf(
    "android", "app", "mobile", "client", "main", "lite", "pro", "global", "intl",
    "beta", "debug", "release", "official", "phone", "tablet", "google", "play",
)

internal fun resolveTargetDisplayName(
    packageName: String,
    resolvedLabel: String? = null,
): String {
    val label = resolvedLabel?.trim().orEmpty()
    if (label.isNotEmpty() && label != packageName) return label
    when (packageName) {
        ModuleConfig.RECOMMENDED_PACKAGE -> return "Claude"
        ModuleConfig.RECOMMENDED_DUET_PACKAGE -> return "Claude Duet"
    }
    val parts = packageName.split('.').filter { it.isNotBlank() }
    if (parts.size <= 1) return packageName
    val trimmed = parts.dropLastWhile { it.lowercase(Locale.ROOT) in GENERIC_PKG_SUFFIXES }
    val meaningful = trimmed.dropWhile { it.lowercase(Locale.ROOT) in GENERIC_PKG_PREFIXES }
    val candidate = meaningful.lastOrNull() ?: return packageName
    return candidate.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
    }
}

internal fun maskIpAddress(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return trimmed
    val v4 = trimmed.split('.')
    if (v4.size == 4 && v4.all { it.isNotEmpty() && it.length <= 3 && it.all(Char::isDigit) }) {
        return "${v4[0]}.***.***.${v4[3]}"
    }
    if (':' in trimmed) {
        val parts = trimmed.split(':')
        val first = parts.firstOrNull { it.isNotEmpty() }
        val last = parts.lastOrNull { it.isNotEmpty() }
        if (parts.count { it.isNotEmpty() } >= 2 && first != null && last != null) {
            return "$first:****:****:$last"
        }
        return "****"
    }
    return if (trimmed.length > 4) "${trimmed.take(2)}****${trimmed.takeLast(2)}" else "****"
}

@Composable
internal fun activeHeroSurfaceColor(engine: UiEngine): Color = if (engine == UiEngine.MIUIX) {
    lerp(MiuixTheme.colorScheme.surfaceContainer, MiuixTheme.colorScheme.primaryContainer, 0.42f)
} else {
    lerp(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.primaryContainer, 0.42f)
}

@Composable
private fun ModuleStatusHeroCard(
    engine: UiEngine,
    config: ModuleConfig,
    hookState: HookState,
    s: Strings,
) {
    val statusColors = LocalStatusColors.current
    val running = hookState.isActive && config.masterEnabled

    val titleText = when {
        running -> s.statusModuleActive
        hookState.isActive -> s.statusPaused
        else -> s.statusModuleInactive
    }
    val apiLine = if (hookState.isActive) {
        val fw = hookState.frameworkDisplay.takeIf { it != "-" } ?: io.github.shintokosei.opusetta.data.HookStatus.detectedFrameworkBrand
        val api = if (hookState.apiVersion > 0) hookState.apiVersion else 102
        "$fw / API $api"
    } else {
        s.statusHintEnable
    }
    val scopedLine = if (hookState.isActive) s.lspScopedCountLine(hookState.scope.size) else null

    val isDark = LocalGlassChrome.current.isDark
    val useSemanticStatusColors = !config.monetEnabled
    val cardBg = when {
        useSemanticStatusColors && running -> if (isDark) Color(0xFF133620) else Color(0xFFDDF9E5)
        useSemanticStatusColors -> if (isDark) Color(0xFF3B1518) else Color(0xFFFDE8E8)
        running -> activeHeroSurfaceColor(engine)
        engine == UiEngine.MIUIX -> statusColors.warnContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val titleFg = when {
        useSemanticStatusColors && running -> if (isDark) Color(0xFFDDF9E5) else Color(0xFF0E1D14)
        useSemanticStatusColors -> if (isDark) Color(0xFFFECACA) else Color(0xFF7F1D1D)
        running -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
        engine == UiEngine.MIUIX -> statusColors.warn
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val subFg = when {
        useSemanticStatusColors && running -> if (isDark) Color(0xFFA7E3B8) else Color(0xFF1F3B2A)
        useSemanticStatusColors -> if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
        running -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else MaterialTheme.colorScheme.onSurfaceVariant
        else -> titleFg.copy(alpha = 0.84f)
    }
    val watermarkTint = when {
        useSemanticStatusColors && running -> if (isDark) Color(0xFF34D369) else Color(0xFF28C75A)
        useSemanticStatusColors -> if (isDark) Color(0xFFEF4444) else Color(0xFFDC2626)
        running -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary.copy(alpha = 0.44f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.44f)
        engine == UiEngine.MIUIX -> statusColors.warn.copy(alpha = 0.36f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.36f)
    }

    val shape = RoundedCornerShape(if (engine == UiEngine.MIUIX) 20.dp else 24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (engine == UiEngine.MIUIX) 12.dp else 16.dp)
            .padding(bottom = 12.dp)
            .clip(shape)
            .background(cardBg),
    ) {
        // Large LSPosed / KernelSU style bottom-right cropped circle checkmark watermark
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(106.dp)
                .offset(x = 14.dp, y = 16.dp),
        ) {
            val strokePx = 9.dp.toPx()
            val radius = (size.minDimension - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = watermarkTint,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx),
            )
            if (running) {
                val checkPath = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.67f)
                    lineTo(size.width * 0.73f, size.height * 0.36f)
                }
                drawPath(
                    path = checkPath,
                    color = watermarkTint,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            } else {
                drawLine(
                    color = watermarkTint,
                    start = Offset(size.width * 0.50f, size.height * 0.28f),
                    end = Offset(size.width * 0.50f, size.height * 0.56f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = watermarkTint,
                    radius = strokePx * 0.55f,
                    center = Offset(size.width * 0.50f, size.height * 0.70f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = titleText,
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = titleFg,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = apiLine,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    color = subFg,
                )
                if (scopedLine != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = scopedLine,
                        style = MiuixTheme.textStyles.body2,
                        color = subFg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 68.dp),
                    )
                }
            } else {
                M3Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleFg,
                )
                Spacer(Modifier.height(6.dp))
                M3Text(
                    text = apiLine,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = subFg,
                )
                if (scopedLine != null) {
                    Spacer(Modifier.height(2.dp))
                    M3Text(
                        text = scopedLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = subFg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 68.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActiveRegionEntryCard(
    engine: UiEngine,
    preset: RegionPreset,
    totalCount: Int,
    modified: Boolean,
    s: Strings,
    onOpenPicker: () -> Unit,
    onLongPressInspect: () -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val countryLabel = Identifiers.countryLabel(preset.iso, s.isEn)
    val subLine = "$countryLabel · ${preset.carrier} (${preset.mccMnc}) · ${preset.timezone}"
    val cardBg = activeHeroSurfaceColor(engine)

    if (engine == UiEngine.MIUIX) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 10.dp),
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(color = cardBg),
            insideMargin = PaddingValues(16.dp),
            onClick = onOpenPicker,
            onLongPress = onLongPressInspect,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DualFlagBadge(engine = engine, iso = preset.iso, large = true)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = preset.displayLabel(s.isEn),
                            style = MiuixTheme.textStyles.headline1,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (modified) {
                            DualBadge(engine, s.modifiedTag, statusColors.warnContainer, statusColors.warn)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subLine,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${s.browseAllRegions} ($totalCount) · ${s.longPressToEdit}",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                    contentDescription = s.browseAllRegions,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    } else {
        M3Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(onClick = onOpenPicker, onLongClick = onLongPressInspect),
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DualFlagBadge(engine = engine, iso = preset.iso, large = true)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        M3Text(
                            text = preset.displayLabel(s.isEn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (modified) {
                            DualBadge(engine, s.modifiedTag, statusColors.warnContainer, statusColors.warn)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    M3Text(
                        text = subLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    M3Text(
                        text = "${s.browseAllRegions} ($totalCount) · ${s.longPressToEdit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                M3Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = s.browseAllRegions,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RegionQuickTile(
    engine: UiEngine,
    preset: RegionPreset,
    selected: Boolean,
    pinned: Boolean,
    modified: Boolean,
    s: Strings,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subText = "${preset.carrier} · ${preset.iso.uppercase(Locale.ROOT)}" +
        if (modified) " · ${s.modifiedTag}" else ""

    if (engine == UiEngine.MIUIX) {
        val bg = if (selected) activeHeroSurfaceColor(engine) else MiuixTheme.colorScheme.surfaceContainer
        val fg = if (selected) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onBackground
        val subFg = MiuixTheme.colorScheme.onSurfaceVariantSummary

        Card(
            modifier = modifier,
            cornerRadius = 18.dp,
            colors = CardDefaults.defaultColors(color = bg),
            insideMargin = PaddingValues(12.dp),
            onClick = onSelect,
            onLongPress = onLongPress,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                DualFlagBadge(engine = engine, iso = preset.iso)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selected) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Icon(
                        painter = rememberSymbolPainter(
                            if (pinned) MiuixIcons.Symbol.FavoritesFill else MiuixIcons.Symbol.Favorites,
                        ),
                        contentDescription = if (pinned) s.unpinRegionAction else s.pinRegionAction,
                        tint = if (pinned) MiuixTheme.colorScheme.primary else subFg,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onTogglePin),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = preset.displayLabel(s.isEn),
                style = MiuixTheme.textStyles.headline2,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subText,
                style = MiuixTheme.textStyles.footnote1,
                color = subFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        val bg = if (selected) activeHeroSurfaceColor(engine) else MaterialTheme.colorScheme.surfaceContainerLow
        val fg = MaterialTheme.colorScheme.onSurface
        val subFg = MaterialTheme.colorScheme.onSurfaceVariant

        M3Surface(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(onClick = onSelect, onLongClick = onLongPress),
            shape = RoundedCornerShape(20.dp),
            color = bg,
            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    DualFlagBadge(engine = engine, iso = preset.iso)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selected) {
                            M3Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        M3Icon(
                            imageVector = if (pinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (pinned) s.unpinRegionAction else s.pinRegionAction,
                            tint = if (pinned) MaterialTheme.colorScheme.primary else subFg,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onTogglePin),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                M3Text(
                    text = preset.displayLabel(s.isEn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                M3Text(
                    text = subText,
                    style = MaterialTheme.typography.labelSmall,
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
