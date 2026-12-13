/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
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
import javax.xml.parsers.DocumentBuilderFactory

class StringResourcesConsistencyTest {

    private data class StringEntry(
        val name: String,
        val value: String,
        val translatable: Boolean,
    )

    private fun resolveResDir(): File {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        )
        return candidates.firstOrNull { File(it, "values/strings.xml").isFile }
            ?: error("Could not locate src/main/res from ${File(".").absolutePath}")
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
            assertTrue("Empty string value for '$name' in ${file.path}", value.isNotEmpty())
            map[name] = StringEntry(name = name, value = value, translatable = translatable)
        }
        return map
    }

    private fun extractPlaceholders(raw: String): List<String> {
        val regex = Regex("%(?:(\\d+)\\$)?[-#+ 0,(]*(?:\\d+)?(?:\\.\\d+)?[a-zA-Z]")
        return regex.findAll(raw)
            .map { it.value }
            .sorted()
            .toList()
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
            val zhVal = zhBase.getValue(key).value
            val enVal = en.getValue(key).value
            val zhPh = extractPlaceholders(zhVal)
            val enPh = extractPlaceholders(enVal)
            assertEquals(
                "Format placeholder mismatch for '$key' (zh=$zhPh, en=$enPh)",
                zhPh,
                enPh,
            )
        }
    }

    @Test
    fun localesConfigDeclaresCanonicalZhAndEnAndNoDuplicateZhCommitted() {
        val resDir = resolveResDir()
        val localesXml = File(resDir, "xml/locales_config.xml")
        assertTrue("Missing xml/locales_config.xml", localesXml.isFile)
        val content = localesXml.readText(Charsets.UTF_8)
        assertTrue(content.contains("zh-Hans"))
        assertTrue(content.contains("\"zh\""))
        assertTrue(content.contains("\"en\""))

        // values-zh/strings.xml must be generated at build time, never committed as duplicate source
        val duplicateZh = File(resDir, "values-zh/strings.xml")
        assertFalse(
            "Do not commit duplicate src/main/res/values-zh/strings.xml; Gradle generates it at build time",
            duplicateZh.exists(),
        )
    }

    @Test
    fun appLocalesResolvesLegacyAndDynamicTags() {
        assertEquals(AppLocales.ZH_HANS_TAG, AppLocales.effectiveTag("", UiLanguage.ZH))
        assertEquals(AppLocales.EN_TAG, AppLocales.effectiveTag("", UiLanguage.EN))
        assertEquals(AppLocales.SYSTEM_TAG, AppLocales.effectiveTag("system", UiLanguage.ZH))
        assertEquals(UiLanguage.ZH, AppLocales.toLegacyUiLanguage("zh-Hans", UiLanguage.EN))
        assertEquals(UiLanguage.EN, AppLocales.toLegacyUiLanguage("en", UiLanguage.ZH))
        assertEquals(UiLanguage.EN, AppLocales.toLegacyUiLanguage("ja", UiLanguage.ZH))
        val tags = AppLocales.supportedTags()
        assertTrue("Expected zh-Hans in supportedTags: $tags", "zh-Hans" in tags)
        assertTrue("Expected en in supportedTags: $tags", "en" in tags)
    }
}
