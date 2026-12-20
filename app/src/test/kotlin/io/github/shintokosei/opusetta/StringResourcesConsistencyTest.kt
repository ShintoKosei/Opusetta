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

package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.model.UiLanguage
import io.github.shintokosei.opusetta.ui.AppLocales
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class StringResourcesConsistencyTest {

    private data class StringEntry(
        val name: String,
        val value: String,
        val translatable: Boolean,
    )

    private val nonLocaleQualifiers = setOf(
        "night", "notnight", "land", "port", "ldrtl", "ldltr",
        "ldpi", "mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi", "nodpi", "tvdpi", "anydpi",
        "car", "desk", "television", "appliance", "watch", "vrheadset",
        "small", "normal", "large", "xlarge", "long", "notlong", "round", "notround",
    )

    private fun resolveResDir(): File {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        )
        return candidates.firstOrNull { File(it, "values/strings.xml").isFile }
            ?: error("Could not locate src/main/res from ${File(".").absolutePath}")
    }

    private fun resolveAppDir(): File {
        return resolveResDir().canonicalFile.parentFile.parentFile.parentFile
    }

    private fun discoverLocaleStringFiles(resDir: File): List<File> {
        return resDir.listFiles()
            ?.filter { dir ->
                if (!dir.isDirectory || !dir.name.startsWith("values-")) return@filter false
                val qual = dir.name.removePrefix("values-")
                if (qual == "zh" || qual in nonLocaleQualifiers || Regex("^(v|w|h|sw)\\d+.*$").matches(qual)) {
                    return@filter false
                }
                File(dir, "strings.xml").isFile
            }
            ?.sortedBy { it.name }
            ?.map { File(it, "strings.xml") }
            ?: emptyList()
    }

    private fun parseStringsXml(file: File): LinkedHashMap<String, StringEntry> {
        assertTrue("Missing strings resource file: ${file.path}", file.isFile)
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = LinkedHashMap<String, StringEntry>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val name = el.getAttribute("name").trim()
            assertTrue("Empty string name in ${file.path}", name.isNotEmpty())
            assertFalse("Duplicate string key '$name' in ${file.path}", map.containsKey(name))
            val translatable = el.getAttribute("translatable").lowercase() != "false"
            val value = el.textContent
            assertTrue("Empty or blank string value for '$name' in ${file.path}", value.isNotBlank())
            map[name] = StringEntry(name = name, value = value, translatable = translatable)
        }
        return map
    }

    /**
     * Maps each Java/Android Formatter placeholder to its effective 1-based argument index and
     * conversion spec (ignoring literal `%%`), allowing valid positional reordering across
     * languages (e.g. `%2$d %1$s`) while catching swapped unnumbered `%s`/`%d` or type mismatches.
     */
    private fun extractPlaceholderSignature(raw: String): Map<Int, String> {
        val stripped = raw.replace("%%", "").replace("%n", "")
        val regex = Regex("%(?:(\\d+)\\$)?([-+# 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z])")
        val signature = sortedMapOf<Int, String>()
        var nextSequentialIndex = 1
        for (match in regex.findAll(stripped)) {
            val explicitIdx = match.groupValues[1].toIntOrNull()
            val idx = explicitIdx ?: nextSequentialIndex++
            val spec = match.groupValues[2]
            val existing = signature[idx]
            if (existing != null) {
                assertEquals(
                    "Conflicting format specifiers for argument #$idx in '$raw': '$existing' vs '$spec'",
                    existing,
                    spec,
                )
            }
            signature[idx] = spec
        }
        return signature
    }

    @Test
    fun baseAndEnglishStringsHaveIdenticalKeysAndPlaceholders() {
        val resDir = resolveResDir()
        val zhBase = parseStringsXml(File(resDir, "values/strings.xml"))
        val en = parseStringsXml(File(resDir, "values-en/strings.xml"))

        assertTrue("Expected at least 150 strings in base values/strings.xml", zhBase.size >= 150)

        val expectedTranslatableKeys = zhBase.values.filter { it.translatable }.map { it.name }.toSet()
        val enKeys = en.keys

        val missingInEn = expectedTranslatableKeys - enKeys
        val extraInEn = enKeys - expectedTranslatableKeys
        assertEquals("Keys missing from values-en/strings.xml: $missingInEn", emptySet<String>(), missingInEn)
        assertEquals("Unexpected extra keys in values-en/strings.xml: $extraInEn", emptySet<String>(), extraInEn)

        for (key in expectedTranslatableKeys) {
            val zhSig = extractPlaceholderSignature(zhBase.getValue(key).value)
            val enSig = extractPlaceholderSignature(en.getValue(key).value)
            assertEquals(
                "Format placeholder mismatch for '$key' (zh=$zhSig, en=$enSig)",
                zhSig,
                enSig,
            )
        }
    }

    @Test
    fun allLocaleStringsAreNonEmptyAndMatchBasePlaceholderSignatures() {
        val resDir = resolveResDir()
        val zhBase = parseStringsXml(File(resDir, "values/strings.xml"))
        val localeFiles = discoverLocaleStringFiles(resDir)
        assertTrue("Expected at least values-en/strings.xml in $resDir", localeFiles.isNotEmpty())

        for (localeFile in localeFiles) {
            val entries = parseStringsXml(localeFile)
            val relPath = localeFile.relativeTo(resDir).path
            for ((key, entry) in entries) {
                val baseEntry = zhBase[key]
                assertTrue(
                    "Unknown key '$key' in $relPath not present in base values/strings.xml",
                    baseEntry != null,
                )
                assertTrue(
                    "Blank string value for '$key' in $relPath",
                    entry.value.isNotBlank(),
                )
                val baseSig = extractPlaceholderSignature(baseEntry!!.value)
                val locSig = extractPlaceholderSignature(entry.value)
                assertEquals(
                    "Format placeholder mismatch for '$key' in $relPath (base=$baseSig, actual=$locSig)",
                    baseSig,
                    locSig,
                )
            }
        }
    }

    @Test
    fun placeholderSignatureHandlesReorderingAndCatchesSwappedTypes() {
        assertEquals(
            extractPlaceholderSignature("%1\$s (%2\$d)"),
            extractPlaceholderSignature("%2\$d 件 (%1\$s)"),
        )
        assertEquals(
            extractPlaceholderSignature("进度 %s"),
            extractPlaceholderSignature("Progress %1\$s"),
        )
        assertEquals(
            extractPlaceholderSignature("100%% %s"),
            extractPlaceholderSignature("%s 100%%"),
        )
        assertFalse(
            extractPlaceholderSignature("%s %d") == extractPlaceholderSignature("%d %s"),
        )
    }

    @Test
    fun localesConfigIsGeneratedInSyncAndNoDuplicateZhCommitted() {
        val resDir = resolveResDir()
        // Static src/main/res/xml/locales_config.xml is replaced by build-generated xml/locales_config.xml
        val staticLocalesXml = File(resDir, "xml/locales_config.xml")
        assertFalse(
            "Do not commit static src/main/res/xml/locales_config.xml; Gradle generates it from packagedLocaleTags",
            staticLocalesXml.exists(),
        )

        val generatedDir = File(resolveAppDir(), "build/generated/res")
        val generatedLocalesXml = generatedDir.walkTopDown()
            .firstOrNull { it.isFile && it.name == "locales_config.xml" }
        assertTrue(
            "Expected build-generated xml/locales_config.xml under ${generatedDir.path}",
            generatedLocalesXml != null && generatedLocalesXml.isFile,
        )
        val content = generatedLocalesXml!!.readText(Charsets.UTF_8)
        assertTrue("Generated locales_config.xml missing zh", content.contains("android:name=\"zh\""))
        for (tag in AppLocales.supportedTags()) {
            assertTrue(
                "Generated locales_config.xml missing supported tag '$tag'",
                content.contains("android:name=\"$tag\""),
            )
        }

        // values-zh/strings.xml must be generated at build time, never committed as duplicate source
        val duplicateZh = File(resDir, "values-zh/strings.xml")
        assertFalse(
            "Do not commit duplicate src/main/res/values-zh/strings.xml; Gradle generates it at build time",
            duplicateZh.exists(),
        )
    }

    @Test
    fun appLocalesResolvesLegacyDynamicTagsAndEnglishFallback() {
        assertEquals(AppLocales.ZH_HANS_TAG, AppLocales.effectiveTag("", UiLanguage.ZH))
        assertEquals(AppLocales.EN_TAG, AppLocales.effectiveTag("", UiLanguage.EN))
        assertEquals(AppLocales.SYSTEM_TAG, AppLocales.effectiveTag("system", UiLanguage.ZH))
        assertEquals(UiLanguage.ZH, AppLocales.toLegacyUiLanguage("zh-Hans", UiLanguage.EN))
        assertEquals(UiLanguage.EN, AppLocales.toLegacyUiLanguage("en", UiLanguage.ZH))
        assertEquals(UiLanguage.EN, AppLocales.toLegacyUiLanguage("ja", UiLanguage.ZH))

        assertEquals(
            listOf(Locale.SIMPLIFIED_CHINESE),
            AppLocales.fallbackLocalesFor(AppLocales.resolveLocale("zh-Hans", UiLanguage.ZH)),
        )
        assertEquals(
            listOf(Locale.forLanguageTag("zh-Hant")),
            AppLocales.fallbackLocalesFor(AppLocales.resolveLocale("zh-Hant", UiLanguage.ZH)),
        )
        assertEquals(
            listOf(Locale.ENGLISH),
            AppLocales.fallbackLocalesFor(AppLocales.resolveLocale("en", UiLanguage.EN)),
        )
        assertEquals(
            listOf(Locale.JAPANESE, Locale.ENGLISH),
            AppLocales.fallbackLocalesFor(AppLocales.resolveLocale("ja", UiLanguage.ZH)),
        )
        assertEquals(
            listOf(Locale.forLanguageTag("pt-BR"), Locale.ENGLISH),
            AppLocales.fallbackLocalesFor(AppLocales.resolveLocale("pt-BR", UiLanguage.ZH)),
        )

        val tags = AppLocales.supportedTags()
        assertTrue("Expected zh-Hans in supportedTags: $tags", "zh-Hans" in tags)
        assertTrue("Expected en in supportedTags: $tags", "en" in tags)
    }
}
