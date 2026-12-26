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
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import io.github.shintokosei.opusetta.data.CompanionRoutingRules
import io.github.shintokosei.opusetta.data.RoutingFormat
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nl8526.opuix.components.CircularIconButton
import com.nl8526.opuix.components.Icon as OpuixIcon
import com.nl8526.opuix.components.SuperBottomSheet
import com.nl8526.opuix.components.Text as OpuixText
import com.nl8526.opuix.icons.OpuixIcons
import com.nl8526.opuix.theme.OpuixTheme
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
                        accentColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent,
                        containerColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primaryContainer else OpuixTheme.colors.accentContainer,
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

            if (CompanionRoutingRules.DOMAINS.isNotEmpty()) {
                item(key = "companion_routing_hdr") {
                    DualSectionTitle(engine = engine, text = s.companionRoutingSection)
                }
                item(key = "companion_routing_card") {
                    CompanionRoutingCard(engine = engine, s = s)
                }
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
    } else {
        SuperBottomSheet(
            visible = controller.showIpAuditSheet,
            onDismissRequest = { controller.showIpAuditSheet = false },
            title = null,
            maxHeightFraction = 0.90f,
            scrollableContent = false,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OpuixText(
                    text = s.ipAuditTitle,
                    style = OpuixTheme.typography.headline,
                    color = OpuixTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                CircularIconButton(
                    icon = OpuixIcons.RefreshCw,
                    onClick = { controller.runIpAudit(config, hookState) },
                    contentDescription = s.ipAuditReRun,
                )
            }
            AuditContentList(PaddingValues(0.dp))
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
        val shape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(OpuixTheme.colors.surfaceAlt, shape)
                .border(1.dp, OpuixTheme.colors.border, shape)
                .padding(14.dp),
        ) {
            Inner()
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
        val shape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(OpuixTheme.colors.surfaceAlt, shape)
                .border(1.dp, OpuixTheme.colors.border, shape)
                .clickable(onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OpuixText(
                    text = link.title(isEn),
                    style = OpuixTheme.typography.bodyLargeEmphasized,
                    fontWeight = FontWeight.Medium,
                    color = OpuixTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                OpuixText(
                    text = link.desc(isEn),
                    style = OpuixTheme.typography.bodySmall,
                    color = OpuixTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                OpuixText(
                    text = link.url.removePrefix("https://"),
                    style = OpuixTheme.typography.caption,
                    color = OpuixTheme.colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            OpuixIcon(
                imageVector = OpuixIcons.ExternalLink,
                contentDescription = null,
                tint = OpuixTheme.colors.accent,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun CompanionRoutingCard(
    engine: UiEngine,
    s: Strings,
) {
    val context = LocalContext.current
    var selectedFormat by remember { mutableStateOf(RoutingFormat.CLASH_MIHOMO) }
    var previewExpanded by remember { mutableStateOf(false) }

    val detectedClient = remember(selectedFormat, context) {
        CompanionRoutingRules.detectClient(context, selectedFormat)
    }
    val preferNekoBox = selectedFormat == RoutingFormat.V2RAYNG_NEKOBOX &&
        detectedClient?.packageName == "moe.nb4a"
    val snippet = remember(selectedFormat, preferNekoBox) {
        CompanionRoutingRules.generate(selectedFormat, preferNekoBox = preferNekoBox)
    }

    fun copyToClipboard(showToast: Boolean = true) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("opusetta_routing", snippet))
        if (showToast) {
            val msg = if (selectedFormat == RoutingFormat.V2RAYNG_NEKOBOX && !preferNekoBox) {
                s.companionRoutingCopiedV2ray
            } else {
                s.companionRoutingCopiedGeneric
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val formatItems = listOf(
        RoutingFormat.CLASH_MIHOMO to "Clash · Mihomo",
        RoutingFormat.SING_BOX to "Sing-box",
        RoutingFormat.V2RAYNG_NEKOBOX to if (preferNekoBox) "NekoBox" else "v2rayNG",
    )

    val trackBg = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.secondaryContainer
    } else {
        OpuixTheme.colors.surfaceControl
    }
    val codeBg = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        OpuixTheme.colors.surfaceControl
    }

    val cardContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DualBodyText(engine = engine, text = s.companionRoutingDesc, secondary = true)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(trackBg)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                formatItems.forEach { (fmt, label) ->
                    val active = fmt == selectedFormat
                    val bg = when {
                        active && engine == UiEngine.MIUIX -> MiuixTheme.colorScheme.primary
                        active -> OpuixTheme.colors.accent
                        else -> Color.Transparent
                    }
                    val fg = when {
                        active && engine == UiEngine.MIUIX -> MiuixTheme.colorScheme.onPrimary
                        active -> OpuixTheme.colors.textOnAccent
                        engine == UiEngine.MIUIX -> MiuixTheme.colorScheme.onSecondaryContainer
                        else -> OpuixTheme.colors.textSecondary
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(bg)
                            .clickable { selectedFormat = fmt }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = label,
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else {
                            OpuixText(
                                text = label,
                                style = OpuixTheme.typography.caption,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = fg,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(codeBg),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { previewExpanded = !previewExpanded }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val headerText = if (previewExpanded) {
                        s.companionRoutingPreviewHide
                    } else {
                        "${s.companionRoutingPreviewToggle} · ${CompanionRoutingRules.DOMAINS.size}"
                    }
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            text = headerText,
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = if (previewExpanded) "▲" else "▼",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    } else {
                        OpuixText(
                            text = headerText,
                            style = OpuixTheme.typography.caption,
                            color = OpuixTheme.colors.textSecondary,
                        )
                        OpuixText(
                            text = if (previewExpanded) "▲" else "▼",
                            style = OpuixTheme.typography.caption,
                            color = OpuixTheme.colors.textSecondary,
                        )
                    }
                }
                AnimatedVisibility(visible = previewExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    ) {
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = snippet,
                                style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                        } else {
                            OpuixText(
                                text = snippet,
                                style = OpuixTheme.typography.code,
                                color = OpuixTheme.colors.textPrimary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (detectedClient != null) {
                    DualActionButton(
                        engine = engine,
                        text = s.companionRoutingCopyAndOpen(detectedClient.displayName),
                        primary = true,
                        modifier = Modifier.weight(1.45f),
                        onClick = {
                            copyToClipboard(showToast = true)
                            CompanionRoutingRules.launchClient(context, detectedClient.packageName)
                        },
                    )
                    DualActionButton(
                        engine = engine,
                        text = s.companionRoutingCopyOnly,
                        primary = false,
                        modifier = Modifier.weight(0.85f),
                        onClick = { copyToClipboard(showToast = true) },
                    )
                } else {
                    DualActionButton(
                        engine = engine,
                        text = s.companionRoutingCopy,
                        primary = true,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { copyToClipboard(showToast = true) },
                    )
                }
            }
        }
    }

    if (engine == UiEngine.MIUIX) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            cornerRadius = 16.dp,
        ) {
            cardContent()
        }
    } else {
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(shape)
                .background(OpuixTheme.colors.surfaceAlt, shape)
                .border(1.dp, OpuixTheme.colors.border, shape),
        ) {
            cardContent()
        }
    }
}
