package io.github.shintokosei.opusetta.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = app.label,
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onBackground,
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
                        }
                        DualBodyText(engine = engine, text = app.packageName, secondary = true)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
