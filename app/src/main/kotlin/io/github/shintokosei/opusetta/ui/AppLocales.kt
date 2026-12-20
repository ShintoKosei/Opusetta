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

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.model.UiLanguage
import java.util.Locale

data class LocaleOption(
    val tag: String,
    val label: String,
)

object AppLocales {
    const val SYSTEM_TAG = "system"
    const val ZH_HANS_TAG = "zh-Hans"
    const val EN_TAG = "en"
    const val WEBLATE_ENGAGE_URL = "https://l10n.8526.nl/engage/opusetta/"

    /**
     * Dynamically compiled BCP-47 tags discovered from src/main/res/values-* at build time,
     * always led by canonical zh-Hans (values/strings.xml -> build-mirrored values-zh/strings.xml).
     */
    fun supportedTags(): List<String> {
        val raw = runCatching { BuildConfig.SUPPORTED_LOCALES }.getOrDefault("$ZH_HANS_TAG,$EN_TAG")
        val parsed = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (parsed.isNotEmpty()) parsed else listOf(ZH_HANS_TAG, EN_TAG)
    }

    fun effectiveTag(languageTag: String, fallback: UiLanguage): String {
        val trimmed = languageTag.trim()
        if (trimmed.isNotEmpty()) return trimmed
        return if (fallback == UiLanguage.EN) EN_TAG else ZH_HANS_TAG
    }

    fun systemPrimaryLocale(): Locale {
        val sysRes = runCatching { Resources.getSystem() }.getOrNull()
        val first = runCatching { sysRes?.configuration?.locales?.get(0) }.getOrNull()
        return first ?: Locale.getDefault()
    }

    fun resolveLocale(languageTag: String, fallback: UiLanguage): Locale {
        val tag = effectiveTag(languageTag, fallback)
        if (tag.equals(SYSTEM_TAG, ignoreCase = true)) {
            return normalizeForResources(systemPrimaryLocale())
        }
        if (tag.equals(ZH_HANS_TAG, ignoreCase = true) || tag.equals("zh-CN", ignoreCase = true) || tag.equals("zh", ignoreCase = true)) {
            return Locale.SIMPLIFIED_CHINESE
        }
        val parsed = Locale.forLanguageTag(tag)
        return if (parsed.language.isNullOrBlank()) Locale.SIMPLIFIED_CHINESE else normalizeForResources(parsed)
    }

    private fun normalizeForResources(locale: Locale): Locale {
        val lang = locale.language.lowercase(Locale.ROOT)
        if (lang == "zh") {
            val script = locale.script
            val country = locale.country.uppercase(Locale.ROOT)
            val isTrad = script.equals("Hant", ignoreCase = true) || country in setOf("TW", "HK", "MO")
            return if (isTrad) locale else Locale.SIMPLIFIED_CHINESE
        }
        return locale
    }

    fun toLegacyUiLanguage(languageTag: String, fallback: UiLanguage): UiLanguage {
        val locale = resolveLocale(languageTag, fallback)
        return if (locale.language.equals("zh", ignoreCase = true)) UiLanguage.ZH else UiLanguage.EN
    }

    internal fun fallbackLocalesFor(target: Locale): List<Locale> {
        val lang = target.language.lowercase(Locale.ROOT)
        return if (lang != "zh" && lang != "en") {
            listOf(target, Locale.ENGLISH)
        } else {
            listOf(target)
        }
    }

    /**
     * Resolves Resources with a controlled LocaleList:
     * - Chinese and English use a strictly single-element LocaleList so [zh-CN, en-US] devices
     *   never bleed into values-en when Simplified Chinese is active.
     * - Third languages fall back to English before base values/strings.xml (Simplified Chinese)
     *   so partially translated community locales degrade gracefully.
     */
    fun localizedResources(
        context: Context,
        languageTag: String,
        fallback: UiLanguage,
    ): Pair<Resources, Locale> {
        val target = resolveLocale(languageTag, fallback)
        val cfg = Configuration(context.resources.configuration)
        cfg.setLocales(LocaleList(*fallbackLocalesFor(target).toTypedArray()))
        val localized = context.createConfigurationContext(cfg).resources
        return localized to target
    }

    fun nativeDisplayName(tag: String): String = when {
        tag.equals(ZH_HANS_TAG, ignoreCase = true) || tag.equals("zh-CN", ignoreCase = true) -> "简体中文"
        tag.equals("zh-Hant", ignoreCase = true) || tag.equals("zh-TW", ignoreCase = true) -> "繁體中文"
        tag.equals(EN_TAG, ignoreCase = true) -> "English"
        else -> {
            val loc = Locale.forLanguageTag(tag)
            loc.getDisplayName(loc).replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(loc) else ch.toString()
            }.ifBlank { tag }
        }
    }

    fun buildOptions(followSystemLabel: String): List<LocaleOption> {
        val list = mutableListOf(LocaleOption(SYSTEM_TAG, followSystemLabel))
        supportedTags().forEach { tag ->
            list += LocaleOption(tag, nativeDisplayName(tag))
        }
        return list
    }
}
