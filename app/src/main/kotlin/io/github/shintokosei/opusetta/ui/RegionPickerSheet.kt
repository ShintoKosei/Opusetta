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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.model.BuiltInPresets
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

private data class CountryRegionGroup(
    val isoUpper: String,
    val regions: List<RegionPreset>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionPickerSheet(
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
) {
    val engine = config.uiEngine
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()
    var selectedArea by remember { mutableStateOf(BuiltInPresets.Area.ALL) }

    val claudeGuardedIsos = remember(config.guard.blockedCountries) {
        config.guard.normalizedBlockedCountries + PreLaunchGuardConfig.DEFAULT_BLOCKED_COUNTRIES
    }

    val (pinnedList, countryGroups) = remember(
        config.customRegions,
        config.regionOverrides,
        config.pinnedRegionIds,
        query,
        selectedArea,
        s.isEn,
    ) {
        val matches: (RegionPreset) -> Boolean = { r ->
            val areaOk = when (selectedArea) {
                BuiltInPresets.Area.ALL -> true
                BuiltInPresets.Area.GUARDED -> r.iso.uppercase(Locale.ROOT) in claudeGuardedIsos
                else -> BuiltInPresets.areaOf(r.iso) == selectedArea
            }
            val queryOk = query.isEmpty() ||
                r.labelZh.contains(query, ignoreCase = true) ||
                r.labelEn.contains(query, ignoreCase = true) ||
                r.iso.contains(query, ignoreCase = true) ||
                Identifiers.countryName(r.iso, s.isEn).contains(query, ignoreCase = true) ||
                r.carrier.contains(query, ignoreCase = true) ||
                r.city.contains(query, ignoreCase = true) ||
                r.mccMnc.contains(query, ignoreCase = true)
            areaOk && queryOk
        }

        val filtered = config.sortedRegions.filter(matches)
        val pinned = filtered.filter { config.isRegionPinned(it.id) }
        val nonPinned = filtered.filterNot { config.isRegionPinned(it.id) }

        val grouped = LinkedHashMap<String, MutableList<RegionPreset>>()
        nonPinned.forEach { preset ->
            val cc = preset.iso.trim().uppercase(Locale.ROOT)
            grouped.getOrPut(cc) { mutableListOf() }.add(preset)
        }
        val groups = grouped.map { (cc, list) -> CountryRegionGroup(cc, list) }
        pinned to groups
    }

    val areaTabs = listOf(
        BuiltInPresets.Area.ALL to s.areaAll,
        BuiltInPresets.Area.EUROPE to s.areaEurope,
        BuiltInPresets.Area.AMERICAS to s.areaAmericas,
        BuiltInPresets.Area.APAC to s.areaApac,
        BuiltInPresets.Area.MEA_LATAM to s.areaMeaLatam,
        BuiltInPresets.Area.GUARDED to s.areaGuarded,
    )

    fun LazyListScope.renderPickerBody() {
        item(key = "area_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                areaTabs.forEach { (area, label) ->
                    val active = selectedArea == area
                    val bg = if (engine == UiEngine.MIUIX) {
                        if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    } else {
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val fg = if (engine == UiEngine.MIUIX) {
                        if (active) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onBackground
                    } else {
                        if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .clickable { selectedArea = area }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = label,
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                            )
                        } else {
                            M3Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                            )
                        }
                    }
                }
            }
        }

        if (pinnedList.isNotEmpty()) {
            item(key = "hdr_pinned") {
                DualSectionTitle(engine = engine, text = "${s.pinnedRegionsSection} (${pinnedList.size})")
            }
            items(pinnedList, key = { "pin_${it.id}" }) { preset ->
                RegionPickerRow(
                    engine = engine,
                    preset = preset,
                    selected = preset.id == config.activeRegionId,
                    pinned = true,
                    modified = config.isRegionModified(preset.id),
                    claudeGuarded = preset.iso.uppercase(Locale.ROOT) in claudeGuardedIsos,
                    s = s,
                    onSelect = {
                        controller.selectRegion(preset.id)
                        controller.showRegionPickerSheet = false
                    },
                    onTogglePin = { controller.togglePinRegion(preset.id) },
                    onLongPress = {
                        controller.editingRegion = preset
                        controller.showRegionDialog = true
                    },
                )
            }
        }

        countryGroups.forEach { group ->
            item(key = "country_hdr_${group.isoUpper}") {
                val title = "${Identifiers.countryLabel(group.isoUpper, s.isEn)} · ${group.regions.size}"
                DualSectionTitle(
                    engine = engine,
                    text = title,
                    leadingFlagIso = group.isoUpper,
                )
            }
            items(group.regions, key = { "grp_${group.isoUpper}_${it.id}" }) { preset ->
                RegionPickerRow(
                    engine = engine,
                    preset = preset,
                    selected = preset.id == config.activeRegionId,
                    pinned = false,
                    modified = config.isRegionModified(preset.id),
                    claudeGuarded = preset.iso.uppercase(Locale.ROOT) in claudeGuardedIsos,
                    s = s,
                    onSelect = {
                        controller.selectRegion(preset.id)
                        controller.showRegionPickerSheet = false
                    },
                    onTogglePin = { controller.togglePinRegion(preset.id) },
                    onLongPress = {
                        controller.editingRegion = preset
                        controller.showRegionDialog = true
                    },
                )
            }
        }
    }

    if (engine == UiEngine.MIUIX) {
        // Keep GlassBottomSheet composed so glass exit animations complete cleanly.
        GlassBottomSheet(
            onDismissRequest = { controller.showRegionPickerSheet = false },
            show = controller.showRegionPickerSheet,
            backdrop = LocalGlassBackdrop.current,
            progressiveBlur = true,
            title = s.regionPickerTitle,
            endAction = {
                GlassIconButton(
                    onClick = {
                        controller.editingRegion = null
                        controller.showRegionDialog = true
                    },
                ) {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Add),
                        contentDescription = s.addCustomRegion,
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 4.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "search_box") {
                    GlassTextField(
                        state = searchState,
                        label = s.regionSearchHint,
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    DualBodyText(
                        engine = engine,
                        text = s.regionPickerHint,
                        secondary = true,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                renderPickerBody()
            }
        }
    } else if (controller.showRegionPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { controller.showRegionPickerSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    M3Text(
                        text = s.regionPickerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    M3IconButton(
                        onClick = {
                            controller.editingRegion = null
                            controller.showRegionDialog = true
                        },
                    ) {
                        M3Icon(Icons.Rounded.Add, contentDescription = s.addCustomRegion)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { searchState.edit { replace(0, length, it) } },
                    placeholder = { M3Text(s.regionSearchHint) },
                    leadingIcon = { M3Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                )
                Spacer(Modifier.height(6.dp))
                DualBodyText(engine = engine, text = s.regionPickerHint, secondary = true)
                Spacer(Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    renderPickerBody()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RegionPickerRow(
    engine: UiEngine,
    preset: RegionPreset,
    selected: Boolean,
    pinned: Boolean,
    modified: Boolean,
    claudeGuarded: Boolean,
    s: Strings,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onLongPress: () -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val metaLine = "${preset.carrier} · ${preset.mccMnc} · ${preset.timezone}"

    if (engine == UiEngine.MIUIX) {
        val bg = if (selected) {
            MiuixTheme.colorScheme.primaryContainer
        } else {
            MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        }
        val fg = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onBackground
        val subFg = if (selected) {
            MiuixTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
        } else {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            colors = CardDefaults.defaultColors(color = bg),
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = onSelect,
            onLongPress = onLongPress,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DualFlagBadge(engine = engine, iso = preset.iso)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = preset.displayLabel(s.isEn),
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (claudeGuarded) {
                            DualBadge(engine, s.claudeGuardedBadge, statusColors.warnContainer, statusColors.warn)
                        } else if (preset.custom) {
                            DualBadge(engine, s.customTag, statusColors.okContainer, statusColors.ok)
                        } else if (modified) {
                            DualBadge(engine, s.modifiedTag, statusColors.warnContainer, statusColors.warn)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = metaLine,
                        style = MiuixTheme.textStyles.footnote1,
                        color = subFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onTogglePin) {
                    Icon(
                        painter = rememberSymbolPainter(
                            if (pinned) MiuixIcons.Symbol.FavoritesFill else MiuixIcons.Symbol.Favorites,
                        ),
                        contentDescription = if (pinned) s.unpinRegionAction else s.pinRegionAction,
                        tint = if (pinned) MiuixTheme.colorScheme.primary else subFg,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    } else {
        val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
        val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        val subFg = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        M3Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(onClick = onSelect, onLongClick = onLongPress),
            shape = RoundedCornerShape(20.dp),
            color = bg,
            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DualFlagBadge(engine = engine, iso = preset.iso)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        M3Text(
                            text = preset.displayLabel(s.isEn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (claudeGuarded) {
                            DualBadge(engine, s.claudeGuardedBadge, statusColors.warnContainer, statusColors.warn)
                        } else if (preset.custom) {
                            DualBadge(engine, s.customTag, statusColors.okContainer, statusColors.ok)
                        } else if (modified) {
                            DualBadge(engine, s.modifiedTag, statusColors.warnContainer, statusColors.warn)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    M3Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = subFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) {
                    M3Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                M3IconButton(onClick = onTogglePin) {
                    M3Icon(
                        imageVector = if (pinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (pinned) s.unpinRegionAction else s.pinRegionAction,
                        tint = if (pinned) MaterialTheme.colorScheme.primary else subFg,
                    )
                }
            }
        }
    }
}
