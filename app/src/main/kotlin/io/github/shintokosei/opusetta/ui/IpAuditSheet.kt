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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.data.AuditCheckItem
import io.github.shintokosei.opusetta.data.AuditLevel
import io.github.shintokosei.opusetta.data.ExternalCheckerLink
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.IpAudit
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IpAuditSheet(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    s: Strings,
) {
    val engine = config.uiEngine
    val statusColors = LocalStatusColors.current

    LaunchedEffect(controller.showIpAuditSheet) {
        if (controller.showIpAuditSheet && controller.ipAuditReport == null && !controller.ipAuditBusy) {
            controller.runIpAudit(config, hookState)
        }
    }

    @Composable
    fun AuditContentList(topPad: PaddingValues) {
        val report = controller.ipAuditReport
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp),
            contentPadding = PaddingValues(
                top = topPad.calculateTopPadding() + 4.dp,
                bottom = topPad.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "verdict_banner") {
                if (controller.ipAuditBusy) {
                    DualBannerNote(
                        engine = engine,
                        text = s.ipAuditRunning,
                        accentColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                        containerColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    )
                } else if (report != null) {
                    val (bannerText, accent, bg) = when (report.overall) {
                        AuditLevel.PASS -> Triple(s.ipAuditPassBanner, statusColors.ok, statusColors.okContainer)
                        AuditLevel.WARN -> Triple(s.ipAuditWarnBanner, statusColors.warn, statusColors.warnContainer)
                        AuditLevel.FAIL -> Triple(s.ipAuditFailBanner, Color(0xFFD93025), Color(0x26D93025))
                    }
                    val scoreTag = report.riskScore?.let {
                        if (s.isEn) " · Risk $it/100" else " · 风险评分 $it/100"
                    }.orEmpty()
                    DualBannerNote(
                        engine = engine,
                        text = bannerText + scoreTag,
                        accentColor = accent,
                        containerColor = bg,
                    )
                }
            }

            if (report != null) {
                items(report.checks, key = { it.id }) { item ->
                    AuditCheckCard(engine = engine, item = item, s = s)
                }
            }

            item(key = "external_hdr") {
                DualSectionTitle(engine = engine, text = s.ipAuditExternalSection)
            }
            items(IpAudit.EXTERNAL_CHECKERS, key = { it.url }) { link ->
                ExternalCheckerCard(
                    engine = engine,
                    link = link,
                    isEn = s.isEn,
                    onOpen = { controller.openUrl(link.url) },
                )
            }
        }
    }

    if (engine == UiEngine.MIUIX) {
        GlassBottomSheet(
            onDismissRequest = { controller.showIpAuditSheet = false },
            show = controller.showIpAuditSheet,
            backdrop = LocalGlassBackdrop.current,
            progressiveBlur = true,
            title = s.ipAuditTitle,
            endAction = {
                GlassIconButton(onClick = { controller.runIpAudit(config, hookState) }) {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
                        contentDescription = s.ipAuditReRun,
                        tint = MiuixTheme.colorScheme.onBackground,
                    )
                }
            },
        ) { innerPadding ->
            AuditContentList(innerPadding)
        }
    } else if (controller.showIpAuditSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { controller.showIpAuditSheet = false },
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
                        text = s.ipAuditTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    M3IconButton(onClick = { controller.runIpAudit(config, hookState) }) {
                        M3Icon(Icons.Rounded.Refresh, contentDescription = s.ipAuditReRun)
                    }
                }
                AuditContentList(PaddingValues(0.dp))
            }
        }
    }
}

@Composable
private fun AuditCheckCard(
    engine: UiEngine,
    item: AuditCheckItem,
    s: Strings,
) {
    val statusColors = LocalStatusColors.current
    val (badgeText, accent, badgeBg) = when (item.level) {
        AuditLevel.PASS -> Triple(s.ipAuditLevelPass, statusColors.ok, statusColors.okContainer)
        AuditLevel.WARN -> Triple(s.ipAuditLevelWarn, statusColors.warn, statusColors.warnContainer)
        AuditLevel.FAIL -> Triple(s.ipAuditLevelFail, Color(0xFFD93025), Color(0x26D93025))
    }

    @Composable
    fun Inner() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(Modifier.width(8.dp))
                DualHeadlineText(engine = engine, text = item.title)
            }
            Spacer(Modifier.width(8.dp))
            DualBadge(engine = engine, text = badgeText, containerColor = badgeBg, contentColor = accent)
        }
        Spacer(Modifier.height(6.dp))
        DualBodyText(engine = engine, text = item.summary)
        Spacer(Modifier.height(4.dp))
        DualBodyText(engine = engine, text = item.detail, secondary = true)
    }

    if (engine == UiEngine.MIUIX) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            ),
            insideMargin = PaddingValues(14.dp),
        ) {
            Inner()
        }
    } else {
        M3Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Inner()
            }
        }
    }
}

@Composable
private fun ExternalCheckerCard(
    engine: UiEngine,
    link: ExternalCheckerLink,
    isEn: Boolean,
    onOpen: () -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            ),
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = onOpen,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = link.title(isEn),
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = link.desc(isEn),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = link.url.removePrefix("https://"),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    } else {
        M3Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpen),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    M3Text(
                        text = link.title(isEn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    M3Text(
                        text = link.desc(isEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    M3Text(
                        text = link.url.removePrefix("https://"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                M3Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
