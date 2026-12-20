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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.data.PlaceSearchResult
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.UiEngine
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FullScreenSearchOverlay(
    show: Boolean,
    engine: UiEngine,
    hint: String,
    closeDesc: String,
    onDismiss: () -> Unit,
    resultsContent: @Composable (query: String, closeAndClear: () -> Unit) -> Unit,
) {
    val searchState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val surface = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surface else MaterialTheme.colorScheme.surface

    fun closeAndClear() {
        searchState.edit { replace(0, length, "") }
        onDismiss()
    }

    BackHandler(enabled = show) { closeAndClear() }

    LaunchedEffect(show) {
        if (show) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = show,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(surface)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            AnimatedVisibility(
                visible = show,
                enter = slideInVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { -it },
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    animationSpec = tween(160),
                    targetOffsetY = { -it },
                ) + fadeOut(tween(140)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (engine == UiEngine.MIUIX) {
                        GlassTextField(
                            state = searchState,
                            label = hint,
                            useLabelAsPlaceholder = true,
                            cornerRadius = 26.dp,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            leadingIcon = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Search),
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(start = 14.dp).size(18.dp),
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                        )
                        GlassIconButton(onClick = { closeAndClear() }) {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1),
                                contentDescription = closeDesc,
                                tint = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = searchState.text.toString(),
                            onValueChange = { txt -> searchState.edit { replace(0, length, txt) } },
                            placeholder = { M3Text(hint) },
                            singleLine = true,
                            leadingIcon = { M3Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                M3IconButton(onClick = { closeAndClear() }) {
                                    M3Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                                }
                            },
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                resultsContent(searchState.text.toString().trim(), ::closeAndClear)
            }
        }
    }
}

@Composable
internal fun ScopeAndLocationSearchOverlays(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    s: Strings,
    onOpenAppConfig: (String) -> Unit,
) {
    val engine = config.uiEngine

    // 1. Scope Full-Screen Search Page
    FullScreenSearchOverlay(
        show = controller.showScopeSearch,
        engine = engine,
        hint = s.searchAppsHint,
        closeDesc = s.close,
        onDismiss = { controller.showScopeSearch = false },
    ) { query, closeAndClear ->
        val showSystem = controller.targetsShowSystem
        val matches = remember(controller.installedApps, query, hookState.scope, showSystem) {
            if (query.isEmpty()) emptyList()
            else controller.installedApps
                .filter {
                    (showSystem || !it.isSystem || it.packageName in hookState.scope) &&
                        (it.label.contains(query, ignoreCase = true) ||
                            it.packageName.contains(query, ignoreCase = true))
                }
                .take(40)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            items(matches, key = { it.packageName }) { app ->
                val inScope = app.packageName in hookState.scope
                val badge = if (inScope) {
                    Triple(
                        s.scopedBadge,
                        activeHeroSurfaceColor(engine),
                        if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                    )
                } else null
                ScopeAppListRowCard(
                    engine = engine,
                    app = app,
                    badge = badge,
                    onClick = {
                        closeAndClear()
                        onOpenAppConfig(app.packageName)
                    },
                )
            }
        }
    }

    // 2. Location Full-Screen Search Page (real POI / coordinate / preset geocoding)
    FullScreenSearchOverlay(
        show = controller.showLocationSearch,
        engine = engine,
        hint = s.mapSearchHint,
        closeDesc = s.close,
        onDismiss = { controller.showLocationSearch = false },
    ) { query, closeAndClear ->
        val context = LocalContext.current
        var placeResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
        val activeRegion = config.findRegion(config.activeRegionId)

        LaunchedEffect(query, controller.mapProvider) {
            if (query.isEmpty()) {
                placeResults = emptyList()
                return@LaunchedEffect
            }
            val coordHit = MapTileLoader.parseCoordinateQuery(query)
            val presetHits = config.sortedRegions
                .filter { r ->
                    r.labelZh.contains(query, ignoreCase = true) ||
                        r.labelEn.contains(query, ignoreCase = true) ||
                        r.city.contains(query, ignoreCase = true) ||
                        r.iso.contains(query, ignoreCase = true)
                }
                .take(6)
                .map { r ->
                    PlaceSearchResult(
                        shortName = r.city.ifBlank { r.displayLabel(s.isEn) },
                        displayName = r.displayLabel(s.isEn),
                        lat = r.lat,
                        lon = r.lon,
                        badge = Identifiers.flagEmoji(r.iso),
                    )
                }
            if (coordHit != null) {
                placeResults = MapTileLoader.mergeAndDeduplicateResults(coordHit, presetHits, emptyList(), maxResults = 15)
                return@LaunchedEffect
            }
            placeResults = presetHits
            delay(320)
            val remote = withContext(Dispatchers.IO) {
                MapTileLoader.searchPlace(
                    context = context,
                    query = query,
                    provider = controller.mapProvider,
                    biasLat = activeRegion.lat,
                    biasLon = activeRegion.lon,
                    isEn = s.isEn,
                    limit = 12,
                )
            }
            placeResults = MapTileLoader.mergeAndDeduplicateResults(null, presetHits, remote, maxResults = 15)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (query.isEmpty()) {
                items(config.sortedRegions.take(20), key = { it.id }) { region ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                controller.pendingMapPick = Triple(region.lat, region.lon, region.city.ifBlank { region.displayLabel(s.isEn) })
                                closeAndClear()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DualBodyText(
                            engine = engine,
                            text = "${Identifiers.flagEmoji(region.iso)} ${region.displayLabel(s.isEn)} · ${region.city}",
                            modifier = Modifier.weight(1f),
                        )
                        DualBodyText(engine = engine, text = region.iso.uppercase(), secondary = true)
                    }
                }
            } else {
                items(placeResults, key = { "${it.lat},${it.lon},${it.shortName}" }) { place ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                controller.pendingMapPick = Triple(place.lat, place.lon, place.shortName)
                                closeAndClear()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            DualBodyText(
                                engine = engine,
                                text = listOfNotNull(place.badge?.takeIf { it.isNotBlank() }, place.shortName).joinToString(" "),
                            )
                            if (place.displayName.isNotBlank() && place.displayName != place.shortName) {
                                DualBodyText(engine = engine, text = place.displayName, secondary = true)
                            }
                        }
                    }
                }
            }
        }
    }
}
