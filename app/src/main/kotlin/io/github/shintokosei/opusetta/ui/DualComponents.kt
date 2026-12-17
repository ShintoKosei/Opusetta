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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults as M3ButtonDefaults
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardDefaults as M3CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider as M3Divider
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider as M3Slider
import androidx.compose.material3.Switch as M3Switch
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.EmojiSupportMatch
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.R
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.UiEngine
import java.util.Locale
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private val TwemojiFontFamily: FontFamily = FontFamily(
    Font(R.font.twemoji_flags, FontWeight.Normal),
    Font(R.font.twemoji_flags, FontWeight.Medium),
    Font(R.font.twemoji_flags, FontWeight.SemiBold),
    Font(R.font.twemoji_flags, FontWeight.Bold),
)
private val TwemojiPlatformStyle = PlatformTextStyle(emojiSupportMatch = EmojiSupportMatch.None)
private val TwemojiFlagRegex = Regex("\uD83C[\uDDE6-\uDDFF]\uD83C[\uDDE6-\uDDFF]|\uD83C\uDF10")

/**
 * Mirrors FlClash's Twemoji rendering: applies bundled COLR/CPAL Twemoji font only to flag emoji spans
 * so every country flag (including TW) renders crisply regardless of ROM NotoColorEmoji stripping.
 */
fun annotateTwemojiFlags(text: String): AnnotatedString {
    val matches = TwemojiFlagRegex.findAll(text).toList()
    if (matches.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val span = SpanStyle(fontFamily = TwemojiFontFamily, fontWeight = FontWeight.Normal)
        for (m in matches) {
            addStyle(span, m.range.first, m.range.last + 1)
        }
    }
}

@Composable
fun DualSectionTitle(
    engine: UiEngine,
    text: String,
    modifier: Modifier = Modifier,
    leadingFlagIso: String? = null,
) {
    if (!leadingFlagIso.isNullOrBlank()) {
        val flag = remember(leadingFlagIso) { Identifiers.flagEmoji(leadingFlagIso) }
        val rowPadding = if (engine == UiEngine.MIUIX) {
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
        } else {
            Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)
        }
        Row(
            modifier = modifier.then(rowPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = flag,
                    style = MiuixTheme.textStyles.subtitle.copy(platformStyle = TwemojiPlatformStyle),
                    fontFamily = TwemojiFontFamily,
                    fontWeight = FontWeight.Normal,
                )
                Text(
                    text = text,
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                )
            } else {
                M3Text(
                    text = flag,
                    style = MaterialTheme.typography.titleSmall.copy(platformStyle = TwemojiPlatformStyle),
                    fontFamily = TwemojiFontFamily,
                    fontWeight = FontWeight.Normal,
                )
                M3Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        return
    }
    if (engine == UiEngine.MIUIX) {
        if (TwemojiFlagRegex.containsMatchIn(text)) {
            Text(
                text = annotateTwemojiFlags(text),
                style = MiuixTheme.textStyles.subtitle.copy(platformStyle = TwemojiPlatformStyle),
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = modifier.padding(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 6.dp),
            )
        } else {
            SmallTitle(text = text, modifier = modifier)
        }
    } else {
        val hasFlag = TwemojiFlagRegex.containsMatchIn(text)
        M3Text(
            text = annotateTwemojiFlags(text),
            style = if (hasFlag) {
                MaterialTheme.typography.titleSmall.copy(platformStyle = TwemojiPlatformStyle)
            } else {
                MaterialTheme.typography.titleSmall
            },
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
        )
    }
}

@Composable
fun DualGroupCard(
    engine: UiEngine,
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp),
            cornerRadius = 20.dp,
            insideMargin = insideMargin,
            content = content,
        )
    } else {
        M3Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = M3CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(insideMargin),
                content = content,
            )
        }
    }
}

@Composable
fun DualDivider(engine: UiEngine, modifier: Modifier = Modifier) {
    // Modern divider-free rhythm: subtle vertical breathing space instead of heavy separator lines.
    Spacer(modifier = modifier.padding(vertical = 2.dp))
}

@Composable
fun DualBadge(
    engine: UiEngine,
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (engine == UiEngine.MIUIX) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            M3Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DualSwitchRow(
    engine: UiEngine,
    title: String,
    summary: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        SwitchPreference(
            title = title,
            summary = summary,
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    } else {
        ListItem(
            headlineContent = {
                M3Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            },
            supportingContent = summary?.let {
                {
                    M3Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            trailingContent = {
                M3Switch(
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = onCheckedChange,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable(enabled = enabled) { onCheckedChange(!checked) },
        )
    }
}

@Composable
fun DualArrowRow(
    engine: UiEngine,
    title: String,
    summary: String? = null,
    endText: String? = null,
    showDotBadge: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        ArrowPreference(
            title = title,
            summary = summary,
            endActions = {
                if (showDotBadge) {
                    Box(
                        modifier = Modifier
                            .padding(end = if (!endText.isNullOrBlank()) 6.dp else 2.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935)),
                    )
                }
                if (!endText.isNullOrBlank()) {
                    Text(
                        text = endText,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            enabled = enabled,
            onClick = onClick,
        )
    } else {
        ListItem(
            headlineContent = {
                M3Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
            },
            supportingContent = summary?.let {
                {
                    M3Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showDotBadge) {
                        Box(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935)),
                        )
                    }
                    if (!endText.isNullOrBlank()) {
                        M3Text(
                            text = endText,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    M3Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
        )
    }
}

@Composable
fun DualSegmentedSliderRow(
    engine: UiEngine,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    onSelectedIndexChange: (Int) -> Unit,
) {
    if (options.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val maxIdx = options.lastIndex.coerceAtLeast(1)
    val steps = (options.size - 2).coerceAtLeast(0)
    if (engine == UiEngine.MIUIX) {
        SliderPreference(
            value = safeIndex.toFloat(),
            onValueChange = { v ->
                val next = v.roundToInt().coerceIn(0, options.lastIndex)
                if (next != safeIndex) onSelectedIndexChange(next)
            },
            title = title,
            valueText = options[safeIndex],
            enabled = enabled,
            valueRange = 0f..maxIdx.toFloat(),
            steps = steps,
            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
            showKeyPoints = true,
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
                M3Text(
                    text = options[safeIndex],
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            }
            M3Slider(
                value = safeIndex.toFloat(),
                onValueChange = { v ->
                    val next = v.roundToInt().coerceIn(0, options.lastIndex)
                    if (next != safeIndex) onSelectedIndexChange(next)
                },
                enabled = enabled,
                valueRange = 0f..maxIdx.toFloat(),
                steps = steps,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun DualDropdownRow(
    engine: UiEngine,
    title: String,
    summary: String? = null,
    items: List<String>,
    selectedIndex: Int,
    wide: Boolean = false,
    onSelectedIndexChange: (Int) -> Unit,
) {
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val currentText = items.getOrElse(safeIndex) { "" }
    if (engine == UiEngine.MIUIX) {
        val chrome = LocalGlassChrome.current
        val visuals = GlassPopupDefaults.visuals(
            style = chrome.resolveGlassStyle(),
            material = when {
                chrome.liquidGlass && chrome.gaussianBlur -> GlassPopupDefaults.material().copy(blurRadius = 12.dp)
                chrome.liquidGlass -> GlassPopupDefaults.material().copy(blurRadius = 0.dp)
                chrome.gaussianBlur -> GlassPopupDefaults.material()
                else -> null
            },
        )
        val sizing = if (wide) {
            GlassPopupSizing(minWidth = 280.dp, maxWidth = 360.dp)
        } else {
            GlassPopupSizing()
        }
        GlassDropdownPreference(
            onSelectedIndexChange = onSelectedIndexChange,
            items = items,
            selectedIndex = safeIndex,
            title = title,
            backdrop = chrome.backdrop,
            showValue = !wide,
            summary = if (wide) currentText else summary,
            sizing = sizing,
            visuals = visuals,
        )
    } else {
        var expanded by remember { mutableStateOf(false) }
        var rowSize by remember { mutableStateOf(IntSize.Zero) }
        var tapPos by remember { mutableStateOf(Offset.Zero) }
        val density = LocalDensity.current
        val effectiveSummary = if (wide) currentText else summary

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { rowSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        tapPos = awaitFirstDown(requireUnconsumed = false).position
                    }
                },
        ) {
            ListItem(
                headlineContent = {
                    M3Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                },
                supportingContent = effectiveSummary?.let {
                    {
                        M3Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (wide) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!wide) {
                            M3Text(
                                text = currentText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        M3Icon(
                            imageVector = Icons.Rounded.UnfoldMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { expanded = true },
            )

            val offset = with(density) {
                val menuW = if (wide) 300.dp else 180.dp
                val maxX = (rowSize.width.toDp() - menuW).coerceAtLeast(12.dp)
                val x = (tapPos.x.toDp() - 48.dp).coerceIn(12.dp, maxX)
                val y = (tapPos.y.toDp() - rowSize.height.toDp()).coerceIn(-rowSize.height.toDp(), 0.dp)
                DpOffset(x, y)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                offset = offset,
                shape = RoundedCornerShape(16.dp),
                modifier = if (wide) Modifier.widthIn(min = 280.dp, max = 360.dp) else Modifier,
            ) {
                items.forEachIndexed { idx, label ->
                    DropdownMenuItem(
                        text = {
                            M3Text(
                                text = label,
                                fontWeight = if (idx == safeIndex) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (idx == safeIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        trailingIcon = if (idx == safeIndex) {
                            {
                                M3Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelectedIndexChange(idx)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun DualFlagBadge(
    engine: UiEngine,
    iso: String,
    large: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val emoji = remember(iso) { Identifiers.flagEmoji(iso) }
    if (engine == UiEngine.MIUIX) {
        Text(
            text = emoji,
            style = (if (large) MiuixTheme.textStyles.title1 else MiuixTheme.textStyles.title2)
                .copy(platformStyle = TwemojiPlatformStyle),
            fontFamily = TwemojiFontFamily,
            fontWeight = FontWeight.Normal,
            modifier = modifier,
        )
    } else {
        M3Text(
            text = emoji,
            style = (if (large) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge)
                .copy(platformStyle = TwemojiPlatformStyle),
            fontFamily = TwemojiFontFamily,
            fontWeight = FontWeight.Normal,
            modifier = modifier,
        )
    }
}

@Composable
fun DualActionButton(
    engine: UiEngine,
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        TextButton(
            text = text,
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            minHeight = 50.dp,
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors = when {
                danger -> ButtonDefaults.textButtonColors(
                    color = Color(0xFFD93025),
                    textColor = Color.White,
                )
                primary -> ButtonDefaults.textButtonColorsPrimary()
                else -> ButtonDefaults.textButtonColors()
            },
        )
    } else if (danger) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 50.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors = M3ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
            M3Text(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    } else if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 50.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors = M3ButtonDefaults.buttonColors(),
        ) {
            M3Text(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 50.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        ) {
            M3Text(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun DualInfoRow(
    engine: UiEngine,
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (engine == UiEngine.MIUIX) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlight) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            M3Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            M3Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DualMetricTile(
    engine: UiEngine,
    label: String,
    value: String,
    highlight: Boolean = false,
    actionHint: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tileBg = if (engine == UiEngine.MIUIX) {
        if (highlight) MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
    } else {
        if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceContainer
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tileBg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!actionHint.isNullOrBlank()) {
                    Text(
                        text = actionHint,
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            } else {
                M3Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!actionHint.isNullOrBlank()) {
                    M3Text(
                        text = actionHint,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
        if (engine == UiEngine.MIUIX) {
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlight) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            M3Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DualBannerNote(
    engine: UiEngine,
    text: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (engine == UiEngine.MIUIX) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.footnote1,
                color = accentColor,
            )
        } else {
            M3Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
            )
        }
    }
}

@Composable
fun DualHeadlineText(
    engine: UiEngine,
    text: String,
    color: Color = Color.Unspecified,
) {
    if (engine == UiEngine.MIUIX) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.headline1,
            fontWeight = FontWeight.SemiBold,
            color = if (color == Color.Unspecified) MiuixTheme.colorScheme.onBackground else color,
        )
    } else {
        M3Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
        )
    }
}

@Composable
fun DualBodyText(
    engine: UiEngine,
    text: String,
    secondary: Boolean = false,
    error: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val styled = remember(text) { annotateTwemojiFlags(text) }
    val hasFlag = remember(text) { TwemojiFlagRegex.containsMatchIn(text) }
    if (engine == UiEngine.MIUIX) {
        Text(
            text = styled,
            style = if (hasFlag) MiuixTheme.textStyles.body2.copy(platformStyle = TwemojiPlatformStyle) else MiuixTheme.textStyles.body2,
            color = when {
                error -> Color(0xFFDC2626)
                secondary -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                else -> MiuixTheme.colorScheme.onBackground
            },
            modifier = modifier,
        )
    } else {
        M3Text(
            text = styled,
            style = if (hasFlag) MaterialTheme.typography.bodySmall.copy(platformStyle = TwemojiPlatformStyle) else MaterialTheme.typography.bodySmall,
            color = when {
                error -> MaterialTheme.colorScheme.error
                secondary -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = modifier,
        )
    }
}
