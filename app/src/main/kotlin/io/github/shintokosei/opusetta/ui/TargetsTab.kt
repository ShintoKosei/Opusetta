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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.data.AppIconCache
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.InstalledAppItem
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun TargetsTab(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    s: Strings,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val engine = config.uiEngine
    val statusColors = LocalStatusColors.current
    val showSystem = controller.targetsShowSystem
    val searchState = rememberTextFieldState()
    LaunchedEffect(controller.targetsSearchVisible) {
        if (!controller.targetsSearchVisible && searchState.text.isNotEmpty()) {
            searchState.edit { replace(0, length, "") }
        }
    }
    val query = if (controller.targetsSearchVisible) searchState.text.toString().trim() else ""

    val filtered = remember(controller.installedApps, showSystem, query, hookState.scope, config.appOverrides) {
        val scoped = hookState.scope
        val overrides = config.appOverrides.keys
        controller.installedApps
            .filter { app ->
                val isPriority = app.packageName in scoped ||
                    app.packageName in overrides ||
                    app.packageName in ModuleConfig.RECOMMENDED_PACKAGES
                (showSystem || !app.isSystem || isPriority) &&
                    (query.isEmpty() ||
                        app.label.contains(query, ignoreCase = true) ||
                        app.packageName.contains(query, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<InstalledAppItem> { it.packageName in scoped }
                    .thenByDescending { it.packageName in overrides }
                    .thenByDescending { it.packageName in ModuleConfig.RECOMMENDED_PACKAGES }
                    .thenBy { it.label.lowercase() },
            )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "top_breathing_spacer") {
            Spacer(Modifier.height(8.dp))
        }
        item(key = "search_filter") {
            AnimatedVisibility(visible = controller.targetsSearchVisible) {
                Column {
                    Spacer(Modifier.height(6.dp))
                    if (engine == UiEngine.MIUIX) {
                        GlassTextField(
                            state = searchState,
                            label = s.searchAppsHint,
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 8.dp),
                        )
                    } else {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { searchState.edit { replace(0, length, it) } },
                            placeholder = { M3Text(s.searchAppsHint) },
                            leadingIcon = { M3Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 8.dp),
                        )
                    }
                }
            }
        }

        item(key = "apps_section_title") {
            DualSectionTitle(
                engine = engine,
                text = "${s.sectionScopedApps} (${filtered.size})",
            )
        }

        items(filtered, key = { it.packageName }) { app ->
            val inScope = app.packageName in hookState.scope
            val runningInfos = hookState.targetsFor(app.packageName)
            val primaryTarget = runningInfos.firstOrNull()
            val isRunning = primaryTarget != null
            val isStale = runningInfos.any { it.isStale }
            val isReloading = runningInfos.any { it.pid in hookState.reloadingPids }
            val override = config.appOverrides[app.packageName]
            val eff = config.effectiveFor(app.packageName)

            DualGroupCard(
                engine = engine,
                insideMargin = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppRealIcon(
                        packageName = app.packageName,
                        contentDescription = app.label,
                        engine = engine,
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = app.label,
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.packageName,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            M3Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            M3Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val hasStatusBadge = isReloading || (isStale && primaryTarget != null) || isRunning || inScope
                    val hasOverrideBadge = override != null && (!override.enabled || !override.inheritGlobal)
                    if (hasStatusBadge || hasOverrideBadge) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isReloading) {
                                DualBadge(
                                    engine = engine,
                                    text = s.hotReloadingBadge,
                                    containerColor = statusColors.warnContainer,
                                    contentColor = statusColors.warn,
                                )
                            } else if (isStale && primaryTarget != null) {
                                DualBadge(
                                    engine = engine,
                                    text = "${s.staleBadge} · ${primaryTarget.pid}",
                                    containerColor = statusColors.warnContainer,
                                    contentColor = statusColors.warn,
                                )
                            } else if (isRunning) {
                                DualBadge(
                                    engine = engine,
                                    text = "${s.runningBadge} · ${primaryTarget.pid}",
                                    containerColor = statusColors.okContainer,
                                    contentColor = statusColors.ok,
                                )
                            } else if (inScope) {
                                DualBadge(
                                    engine = engine,
                                    text = s.scopedBadge,
                                    containerColor = if (engine == UiEngine.MIUIX) {
                                        MiuixTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (engine == UiEngine.MIUIX) {
                                        MiuixTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                )
                            }
                            if (override != null && !override.enabled) {
                                DualBadge(
                                    engine = engine,
                                    text = s.pausedBadge,
                                    containerColor = statusColors.warnContainer,
                                    contentColor = statusColors.warn,
                                )
                            } else if (override != null && !override.inheritGlobal) {
                                DualBadge(
                                    engine = engine,
                                    text = s.overrideBadge,
                                    containerColor = statusColors.okContainer,
                                    contentColor = statusColors.ok,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                val guardLabel = if (!eff.guard.enabled) {
                    "${s.envGuard}: ${s.disabledLabel}"
                } else {
                    val list = Identifiers.formatCountryList(eff.guard.normalizedBlockedCountries, s.isEn)
                    if (list.isBlank()) "${s.envGuard}: ${s.enabledLabel}" else "${s.envGuard}: $list"
                }
                val ruleSummary = when {
                    override == null || override.inheritGlobal ->
                        "${s.inheritGlobalSummary} · ${Identifiers.flagEmoji(eff.region.iso)} ${eff.region.displayLabel(s.isEn)}"
                    !override.enabled -> s.pausedBadge
                    else ->
                        "${Identifiers.flagEmoji(eff.region.iso)} ${eff.region.displayLabel(s.isEn)} · ${eff.device.model}\n$guardLabel"
                }
                DualBodyText(engine = engine, text = ruleSummary, secondary = true)

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DualActionButton(
                        engine = engine,
                        text = if (inScope) s.removeFromScope else s.addToScope,
                        primary = !inScope && app.packageName in ModuleConfig.RECOMMENDED_PACKAGES,
                        modifier = Modifier.weight(1f),
                        onClick = { controller.toggleScope(app.packageName, inScope) },
                    )
                    if (primaryTarget != null) {
                        DualActionButton(
                            engine = engine,
                            text = if (isReloading) s.hotReloadingBadge else s.hotReloadAction,
                            primary = isStale,
                            enabled = !isReloading,
                            modifier = Modifier.weight(1f),
                            onClick = { controller.hotReloadTarget(primaryTarget) },
                        )
                    } else if (inScope) {
                        DualActionButton(
                            engine = engine,
                            text = s.launchAppAction,
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = { controller.launchApp(app.packageName) },
                        )
                    }
                    DualActionButton(
                        engine = engine,
                        text = s.configureRule,
                        primary = override != null && !override.inheritGlobal,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!inScope) controller.requestScopeIfNeeded(app.packageName, false)
                            controller.editingAppPackage = app
                            controller.showAppOverrideDialog = true
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppRealIcon(
    packageName: String,
    contentDescription: String,
    engine: UiEngine,
) {
    val context = LocalContext.current
    val iconPx = with(LocalDensity.current) { 42.dp.roundToPx().coerceIn(72, 192) }
    val iconBitmap by produceState(
        initialValue = AppIconCache.get(packageName),
        key1 = packageName,
        key2 = iconPx,
    ) {
        if (value == null) {
            value = AppIconCache.load(context, packageName, iconPx)
        }
    }

    val shape = RoundedCornerShape(10.dp)
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(42.dp)
                .clip(shape),
        )
    } else {
        val placeholderBg = if (engine == UiEngine.MIUIX) {
            MiuixTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val placeholderTint = if (engine == UiEngine.MIUIX) {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(shape)
                .background(placeholderBg),
            contentAlignment = Alignment.Center,
        ) {
            M3Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = contentDescription,
                tint = placeholderTint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
