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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.EmojiSupportMatch
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nl8526.opuix.components.BasicComponent as OpuixBasicComponent
import com.nl8526.opuix.components.Button as OpuixButton
import com.nl8526.opuix.components.ButtonSize
import com.nl8526.opuix.components.ButtonVariant
import com.nl8526.opuix.components.Card as OpuixCard
import com.nl8526.opuix.components.DropdownMenu as OpuixDropdownMenu
import com.nl8526.opuix.components.DropdownOption
import com.nl8526.opuix.components.Icon as OpuixIcon
import com.nl8526.opuix.components.OpuixSlider
import com.nl8526.opuix.components.StatusDot
import com.nl8526.opuix.components.StatusTone
import com.nl8526.opuix.components.SuperArrow
import com.nl8526.opuix.components.SuperSwitch
import com.nl8526.opuix.components.Tag
import com.nl8526.opuix.components.Text as OpuixText
import com.nl8526.opuix.icons.OpuixIcons
import com.nl8526.opuix.theme.OpuixFontWeights
import com.nl8526.opuix.theme.OpuixTheme
import io.github.shintokosei.opusetta.R
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.UiEngine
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

private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF

/**
 * Pure Unicode code-point scanner for Regional Indicator flag pairs (U+1F1E6..U+1F1FF) and 🌐 (U+1F310).
 * Avoids UTF-16 surrogate regex classes that break under Android ART's ICU4C code-point regex engine.
 */
internal fun findTwemojiFlagRanges(text: String): List<IntRange> {
    if (text.isEmpty()) return emptyList()
    var result: MutableList<IntRange>? = null
    var i = 0
    val n = text.length
    while (i < n) {
        val cp = Character.codePointAt(text, i)
        val cpLen = Character.charCount(cp)
        if (cp == 0x1F310) {
            if (result == null) result = ArrayList(2)
            result.add(i until (i + cpLen))
            i += cpLen
        } else if (isRegionalIndicator(cp) && i + cpLen < n) {
            val nextCp = Character.codePointAt(text, i + cpLen)
            if (isRegionalIndicator(nextCp)) {
                val totalLen = cpLen + Character.charCount(nextCp)
                if (result == null) result = ArrayList(2)
                result.add(i until (i + totalLen))
                i += totalLen
            } else {
                i += cpLen
            }
        } else {
            i += cpLen
        }
    }
    return result ?: emptyList()
}

internal fun containsTwemojiFlag(text: String): Boolean = findTwemojiFlagRanges(text).isNotEmpty()

internal fun splitLeadingTwemojiFlag(text: String): Pair<String, String>? {
    if (text.isEmpty()) return null
    val cp = Character.codePointAt(text, 0)
    val cpLen = Character.charCount(cp)
    val end = when {
        cp == 0x1F310 -> cpLen
        isRegionalIndicator(cp) && cpLen < text.length -> {
            val nextCp = Character.codePointAt(text, cpLen)
            if (isRegionalIndicator(nextCp)) cpLen + Character.charCount(nextCp) else return null
        }
        else -> return null
    }
    return text.substring(0, end) to text.substring(end).trimStart()
}

/** 20x20 rounded stroke minus icon matching OpuixIcons geometry for map zoom-out controls. */
val OpuixMinusIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "OpuixMinus",
        defaultWidth = 20.dp,
        defaultHeight = 20.dp,
        viewportWidth = 20f,
        viewportHeight = 20f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(4.25f, 10f)
            horizontalLineTo(15.75f)
        }
    }.build()
}

/**
 * 20x20 optical-matched Opuix minimalist horizontal tuning-sliders icon for the Settings tab
 * (matches OpuixIcons.Projects / Pin / Apps stroke weight & 3.6..16.4 optical safe box).
 */
val OpuixTabSettingsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "OpuixTabSettings",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 20f,
        viewportHeight = 20f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color(0xFF141413)),
            strokeLineWidth = 1.15f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // Top slider track broken around knob (cx=12.6, cy=6.8, r=2.0)
            moveTo(3.6f, 6.8f); lineTo(10.6f, 6.8f)
            moveTo(14.6f, 6.8f); lineTo(16.4f, 6.8f)
            // Top hollow circular knob
            moveTo(14.6f, 6.8f)
            arcTo(2.0f, 2.0f, 0f, true, true, 10.6f, 6.8f)
            arcTo(2.0f, 2.0f, 0f, true, true, 14.6f, 6.8f)
            close()
            // Bottom slider track broken around knob (cx=7.4, cy=13.2, r=2.0)
            moveTo(3.6f, 13.2f); lineTo(5.4f, 13.2f)
            moveTo(9.4f, 13.2f); lineTo(16.4f, 13.2f)
            // Bottom hollow circular knob
            moveTo(9.4f, 13.2f)
            arcTo(2.0f, 2.0f, 0f, true, true, 5.4f, 13.2f)
            arcTo(2.0f, 2.0f, 0f, true, true, 9.4f, 13.2f)
            close()
        }
    }.build()
}

/** Filled selected-state counterpart of [OpuixTabSettingsIcon] matching OpuixIcons.ProjectsFilled. */
val OpuixTabSettingsFilledIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "OpuixTabSettingsFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 20f,
        viewportHeight = 20f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color(0xFF141413)),
            strokeLineWidth = 1.35f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3.6f, 6.8f); lineTo(16.4f, 6.8f)
            moveTo(3.6f, 13.2f); lineTo(16.4f, 13.2f)
        }
        path(fill = SolidColor(Color(0xFF141413))) {
            moveTo(14.85f, 6.8f)
            arcTo(2.25f, 2.25f, 0f, true, true, 10.35f, 6.8f)
            arcTo(2.25f, 2.25f, 0f, true, true, 14.85f, 6.8f)
            close()
            moveTo(9.65f, 13.2f)
            arcTo(2.25f, 2.25f, 0f, true, true, 5.15f, 13.2f)
            arcTo(2.25f, 2.25f, 0f, true, true, 9.65f, 13.2f)
            close()
        }
    }.build()
}

/**
 * Dedicated Twemoji flag renderer that forces top-level [TwemojiFontFamily] + [TwemojiPlatformStyle]
 * so ColorOS / Android 16 never falls back to system NotoColorEmoji for Regional Indicator pairs.
 */
@Composable
fun DualInlineFlag(
    engine: UiEngine,
    flagEmoji: String,
    fontSizeSp: Float = 14f,
    modifier: Modifier = Modifier,
) {
    val flagStyle = TextStyle(
        fontFamily = TwemojiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp + 3f).sp,
        platformStyle = TwemojiPlatformStyle,
    )
    if (engine == UiEngine.MIUIX) {
        Text(
            text = flagEmoji,
            style = flagStyle,
            fontFamily = TwemojiFontFamily,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            modifier = modifier,
        )
    } else {
        OpuixText(
            text = flagEmoji,
            style = flagStyle,
            maxLines = 1,
            modifier = modifier,
        )
    }
}

/**
 * Mirrors FlClash's Twemoji rendering: applies bundled COLR/CPAL Twemoji font only to flag emoji spans
 * so every country flag (including TW) renders crisply regardless of ROM NotoColorEmoji stripping.
 */
fun annotateTwemojiFlags(text: String): AnnotatedString {
    val ranges = findTwemojiFlagRanges(text)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val span = SpanStyle(fontFamily = TwemojiFontFamily, fontWeight = FontWeight.Normal)
        for (r in ranges) {
            addStyle(span, r.first, r.last + 1)
        }
    }
}

@Composable
internal fun opuixCardSurfaceColor(): Color {
    val colors = OpuixTheme.colors
    val onRaisedSheet = LocalOnRaisedSheet.current
    return when {
        colors.isDark -> colors.surface
        onRaisedSheet -> colors.surfaceAlt
        else -> colors.surface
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
            Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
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
                OpuixText(
                    text = flag,
                    style = OpuixTheme.typography.bodyMedium.copy(
                        fontFamily = TwemojiFontFamily,
                        fontWeight = FontWeight.Normal,
                        platformStyle = TwemojiPlatformStyle,
                    ),
                )
                OpuixText(
                    text = text,
                    style = OpuixTheme.typography.bodySmallEmphasized,
                    color = OpuixTheme.colors.textSecondary,
                )
            }
        }
        return
    }
    if (engine == UiEngine.MIUIX) {
        if (containsTwemojiFlag(text)) {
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
        val hasFlag = containsTwemojiFlag(text)
        OpuixText(
            text = annotateTwemojiFlags(text),
            style = if (hasFlag) {
                OpuixTheme.typography.bodySmallEmphasized.copy(platformStyle = TwemojiPlatformStyle)
            } else {
                OpuixTheme.typography.bodySmallEmphasized
            },
            color = OpuixTheme.colors.textSecondary,
            modifier = modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 6.dp),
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
        OpuixCard(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            shape = OpuixTheme.shapes.lg,
            color = opuixCardSurfaceColor(),
            bordered = true,
            padding = insideMargin,
            content = content,
        )
    }
}

@Composable
fun DualDivider(engine: UiEngine, modifier: Modifier = Modifier) {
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
            OpuixText(
                text = text,
                style = OpuixTheme.typography.caption.copy(fontWeight = OpuixFontWeights.Emphasized),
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
        SuperSwitch(
            title = title,
            summary = summary,
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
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
        Box(modifier = Modifier.fillMaxWidth()) {
            SuperArrow(
                title = title,
                summary = summary,
                rightText = endText,
                showChevron = true,
                enabled = enabled,
                onClick = onClick,
            )
            if (showDotBadge) {
                StatusDot(
                    tone = StatusTone.Error,
                    size = 8.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 36.dp),
                )
            }
        }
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
        val colors = OpuixTheme.colors
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OpuixText(
                    text = title,
                    style = OpuixTheme.typography.bodyMediumEmphasized,
                    color = if (enabled) colors.textPrimary else colors.textDisabled,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Tag(
                    label = options[safeIndex],
                    tone = StatusTone.Accent,
                )
            }
            OpuixSlider(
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
        val options = remember(items) { items.map { DropdownOption(label = it) } }
        var expanded by remember { mutableStateOf(false) }
        val colors = OpuixTheme.colors
        Box(modifier = Modifier.fillMaxWidth()) {
            OpuixBasicComponent(
                title = title,
                summary = if (wide) currentText else summary,
                onClick = { expanded = true },
                endActions = if (!wide) {
                    {
                        if (currentText.isNotEmpty()) {
                            OpuixText(
                                text = currentText,
                                style = OpuixTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        OpuixIcon(
                            imageVector = OpuixIcons.CaretDown,
                            contentDescription = null,
                            size = 16.dp,
                            tint = colors.textTertiary,
                        )
                    }
                } else {
                    null
                },
            )
            OpuixDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                options = options,
                selectedIndex = safeIndex,
                onOptionSelected = { idx ->
                    onSelectedIndexChange(idx)
                    expanded = false
                },
                anchorBelowEnd = true,
                offsetDp = DpOffset((-12).dp, (-4).dp),
                transformOrigin = TransformOrigin(1f, 0f),
                minWidth = 180.dp,
                maxWidth = 300.dp,
                maxHeight = 300.dp,
            )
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
        OpuixText(
            text = emoji,
            style = (if (large) OpuixTheme.typography.titleLarge else OpuixTheme.typography.titleMedium)
                .copy(
                    fontFamily = TwemojiFontFamily,
                    fontWeight = FontWeight.Normal,
                    platformStyle = TwemojiPlatformStyle,
                ),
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
    } else {
        OpuixButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            variant = when {
                danger -> ButtonVariant.Destructive
                primary -> ButtonVariant.Primary
                else -> ButtonVariant.Secondary
            },
            size = ButtonSize.Large,
            enabled = enabled,
            fullWidth = false,
        )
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
            val colors = OpuixTheme.colors
            OpuixText(
                text = label,
                style = OpuixTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.width(12.dp))
            OpuixText(
                text = value,
                style = if (highlight) OpuixTheme.typography.bodyMediumEmphasized else OpuixTheme.typography.bodyMedium,
                tabularNums = true,
                color = if (highlight) colors.accent else colors.textPrimary,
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
    labelMaxLines: Int = 1,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (engine == UiEngine.MIUIX) {
        val darkHighlight = isSystemInDarkTheme()
        val tileBg = if (highlight) {
            MiuixTheme.colorScheme.primary.copy(alpha = if (darkHighlight) 0.22f else 0.12f)
        } else {
            MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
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
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = labelMaxLines,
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
            }
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlight) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        val colors = OpuixTheme.colors
        val tileShape = RoundedCornerShape(16.dp)
        val tileBg = if (highlight) colors.accentContainer else opuixCardSurfaceColor()
        val borderCol = if (highlight) colors.accent.copy(alpha = 0.35f) else colors.borderSubtle
        Column(
            modifier = modifier
                .clip(tileShape)
                .background(tileBg)
                .border(1.dp, borderCol, tileShape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OpuixText(
                    text = label,
                    style = OpuixTheme.typography.caption,
                    color = if (highlight) colors.terracottaDeep else colors.textSecondary,
                    maxLines = labelMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!actionHint.isNullOrBlank()) {
                    OpuixText(
                        text = actionHint,
                        style = OpuixTheme.typography.caption.copy(fontWeight = OpuixFontWeights.Emphasized),
                        color = colors.accent,
                        maxLines = 1,
                    )
                }
            }
            OpuixText(
                text = value,
                style = OpuixTheme.typography.bodyMediumEmphasized,
                tabularNums = true,
                color = colors.textPrimary,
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
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .then(
                if (engine == UiEngine.OPUIX) {
                    Modifier.border(1.dp, accentColor.copy(alpha = 0.24f), shape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (engine == UiEngine.MIUIX) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.footnote1,
                color = accentColor,
            )
        } else {
            OpuixText(
                text = text,
                style = OpuixTheme.typography.bodySmall,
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
        OpuixText(
            text = text,
            style = OpuixTheme.typography.headline,
            color = if (color == Color.Unspecified) OpuixTheme.colors.textPrimary else color,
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
    val leadingSplit = remember(text) { splitLeadingTwemojiFlag(text) }
    if (leadingSplit != null) {
        val (flag, rest) = leadingSplit
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            DualInlineFlag(engine = engine, flagEmoji = flag, fontSizeSp = 14f)
            if (rest.isNotEmpty()) {
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = rest,
                        style = MiuixTheme.textStyles.body2,
                        color = when {
                            error -> Color(0xFFDC2626)
                            secondary -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                            else -> MiuixTheme.colorScheme.onBackground
                        },
                    )
                } else {
                    val colors = OpuixTheme.colors
                    OpuixText(
                        text = rest,
                        style = OpuixTheme.typography.bodySmall,
                        color = when {
                            error -> colors.errorText
                            secondary -> colors.textSecondary
                            else -> colors.textPrimary
                        },
                    )
                }
            }
        }
        return
    }
    val styled = remember(text) { annotateTwemojiFlags(text) }
    val hasFlag = remember(text) { containsTwemojiFlag(text) }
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
        val colors = OpuixTheme.colors
        OpuixText(
            text = styled,
            style = if (hasFlag) {
                OpuixTheme.typography.bodySmall.copy(platformStyle = TwemojiPlatformStyle)
            } else {
                OpuixTheme.typography.bodySmall
            },
            color = when {
                error -> colors.errorText
                secondary -> colors.textSecondary
                else -> colors.textPrimary
            },
            modifier = modifier,
        )
    }
}
