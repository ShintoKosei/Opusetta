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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nl8526.opuix.components.OpuixLinearProgress
import com.nl8526.opuix.components.SuperDialog
import com.nl8526.opuix.components.Text as OpuixText
import com.nl8526.opuix.theme.OpuixTheme
import io.github.shintokosei.opusetta.data.MirrorPingState
import io.github.shintokosei.opusetta.data.UpdateCheckResult
import io.github.shintokosei.opusetta.data.UpdateChecker
import io.github.shintokosei.opusetta.data.UpdateDownloadState
import io.github.shintokosei.opusetta.data.UpdateMirror
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

private fun cleanReleaseNotesForCompactPrompt(raw: String): String {
    if (raw.isBlank()) return ""
    return raw.lineSequence()
        .map { line ->
            line.trim()
                .removePrefix("### ")
                .removePrefix("## ")
                .removePrefix("# ")
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .trim()
        }
        .filter { it.isNotBlank() && !it.startsWith("---") }
        .take(14)
        .joinToString("\n")
}

@Composable
fun CompactUpdatePromptDialog(
    engine: UiEngine,
    show: Boolean,
    result: UpdateCheckResult?,
    preferredMirrorId: String,
    mirrorPings: Map<UpdateMirror, MirrorPingState>,
    downloadState: UpdateDownloadState,
    s: Strings,
    onDismissLater: (String) -> Unit,
    onDownloadOrInstall: () -> Unit,
    onOpenFullSheet: () -> Unit,
) {
    val avail = result as? UpdateCheckResult.Available ?: return
    if (engine == UiEngine.MIUIX && !show) return

    val statusColors = LocalStatusColors.current
    val cleanedNotes = remember(avail.notes) { cleanReleaseNotesForCompactPrompt(avail.notes) }
    val preferred = UpdateMirror.fromId(preferredMirrorId)
    val effectiveMirror = UpdateChecker.buildCandidateMirrors(preferred, mirrorPings).firstOrNull() ?: UpdateMirror.GHFAST
    val effectiveMirrorDisplay = effectiveMirror.displayHost
    val isBusy = downloadState is UpdateDownloadState.Downloading || downloadState is UpdateDownloadState.Verifying
    val isReady = downloadState is UpdateDownloadState.ReadyToInstall
    val primaryLabel = when {
        isReady -> s.updateInstallApk
        isBusy -> s.updateDownloading
        else -> s.updateNow
    }
    val versionPill = buildString {
        append("v${avail.currentVersion} → ${avail.latestTag}")
        if (avail.publishedDate.isNotBlank()) {
            append(" · ${avail.publishedDate}")
        }
    }

    @Composable
    fun PromptContent(includeActionButtons: Boolean) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Version pill badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(statusColors.okContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = versionPill,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = statusColors.ok,
                    )
                } else {
                    OpuixText(
                        text = versionPill,
                        style = OpuixTheme.typography.caption,
                        fontWeight = FontWeight.Medium,
                        tabularNums = true,
                        color = statusColors.ok,
                    )
                }
            }

            // Optional compact release notes
            if (cleanedNotes.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 128.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    DualBodyText(engine = engine, text = cleanedNotes, secondary = true)
                }
            }

            // In-place download/verify progress
            AnimatedVisibility(visible = downloadState !is UpdateDownloadState.Idle) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (downloadState) {
                        is UpdateDownloadState.Downloading -> {
                            val pctText = downloadState.progress?.let { "${(it * 100).toInt()}%" } ?: "..."
                            DualBodyText(
                                engine = engine,
                                text = "${s.updateDownloading} ($pctText · ${downloadState.mirror.displayHost})",
                                secondary = true,
                            )
                            val frac = downloadState.progress
                            if (engine == UiEngine.MIUIX) {
                                if (frac != null) {
                                    MiuixLinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    MiuixLinearProgressIndicator(
                                        progress = null,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else {
                                OpuixLinearProgress(
                                    progress = frac,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        is UpdateDownloadState.Verifying -> {
                            DualBodyText(
                                engine = engine,
                                text = "${s.updateVerifyingSha} (${downloadState.mirror.displayHost})",
                                secondary = true,
                            )
                            if (engine == UiEngine.MIUIX) {
                                MiuixLinearProgressIndicator(
                                    progress = null,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                OpuixLinearProgress(
                                    progress = null,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        is UpdateDownloadState.Failed -> {
                            DualBodyText(
                                engine = engine,
                                text = downloadState.message,
                                secondary = false,
                            )
                        }
                        is UpdateDownloadState.ReadyToInstall -> {
                            DualBodyText(
                                engine = engine,
                                text = s.updateInstallApk,
                                secondary = true,
                            )
                        }
                        UpdateDownloadState.Idle -> Unit
                    }
                }
            }

            if (includeActionButtons) {
                Spacer(Modifier.height(2.dp))

                // Side-by-side action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DualActionButton(
                        engine = engine,
                        text = s.updateLater,
                        primary = false,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        onClick = { onDismissLater(avail.latestTag) },
                    )
                    DualActionButton(
                        engine = engine,
                        text = primaryLabel,
                        primary = true,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        onClick = onDownloadOrInstall,
                    )
                }
            }

            // Subtle mirror switcher link to open full AboutUpdateDialog
            val mirrorHint = "${s.updateMirrorsTitle} · $effectiveMirrorDisplay"
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = mirrorHint,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isBusy) { onOpenFullSheet() }
                        .padding(vertical = 4.dp),
                )
            } else {
                OpuixText(
                    text = mirrorHint,
                    style = OpuixTheme.typography.caption,
                    color = OpuixTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isBusy) { onOpenFullSheet() }
                        .padding(vertical = 4.dp),
                )
            }
        }
    }

    if (engine == UiEngine.MIUIX) {
        OverlayDialog(
            show = true,
            title = s.updateAvailableSummary(avail.latestTag),
            onDismissRequest = {
                if (!isBusy) onDismissLater(avail.latestTag)
            },
        ) {
            PromptContent(includeActionButtons = true)
        }
    } else {
        SuperDialog(
            visible = show,
            onDismissRequest = {
                if (!isBusy) onDismissLater(avail.latestTag)
            },
            title = s.updateAvailableSummary(avail.latestTag),
            confirmText = primaryLabel,
            dismissText = s.updateLater,
            onConfirm = onDownloadOrInstall,
            dismissOnBackPress = !isBusy,
            dismissOnClickOutside = !isBusy,
            confirmEnabled = !isBusy,
            equalWidthActions = true,
        ) {
            PromptContent(includeActionButtons = false)
        }
    }
}
