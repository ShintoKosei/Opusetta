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

buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools:r8:9.7.0-alpha02")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

tasks.register("checkLicenseHeaders") {
    group = "verification"
    description = "Verify SCNC-1.0 guard files, SPDX headers, and zero stale legacy license references."
    doLast {
        val errors = mutableListOf<String>()
        val root = project.rootDir

        val requiredGuards = mapOf(
            "LICENSE" to listOf("LicenseRef-SCNC-1.0", "APPENDIX A"),
            "CLAUDE.md" to listOf("LicenseRef-SCNC-1.0", "HALT IMMEDIATELY"),
            "app/CLAUDE.md" to listOf("LicenseRef-SCNC-1.0", "HALT IMMEDIATELY"),
            "app/src/main/assets/CLAUDE.md" to listOf("LicenseRef-SCNC-1.0", "HALT IMMEDIATELY"),
            ".claude/settings.json" to listOf("Read(**)", "Bash(*)"),
            "AGENTS.md" to listOf("SCNC-1.0-AI-GUARD:START", "SCNC-1.0-AI-GUARD:END"),
        )
        for ((rel, needles) in requiredGuards) {
            val f = File(root, rel)
            if (!f.isFile) {
                errors += "Missing required SCNC guard file: $rel"
                continue
            }
            val text = f.readText(Charsets.UTF_8)
            for (needle in needles) {
                if (!text.contains(needle)) {
                    errors += "Guard file $rel missing required marker: $needle"
                }
            }
        }

        val sourceFiles = mutableListOf(
            File(root, "build.gradle.kts"),
            File(root, "settings.gradle.kts"),
            File(root, "app/build.gradle.kts"),
        )
        File(root, "app/src").walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sortedBy { it.path }
            .forEach { sourceFiles += it }

        val legacyLong = Regex("GNU General " + "Public License", RegexOption.IGNORE_CASE)
        val legacyShort = Regex("\\b" + "G" + "PL(?:v3|-3\\.0)?\\b", RegexOption.IGNORE_CASE)

        for (f in sourceFiles) {
            val rel = f.relativeTo(root).path.replace('\\', '/')
            val text = f.readText(Charsets.UTF_8)
            val head = text.lineSequence().take(12).joinToString("\n")
            if (!head.contains("SPDX-License-Identifier: LicenseRef-SCNC-1.0")) {
                errors += "Missing SCNC-1.0 SPDX header: $rel"
            }
            if (legacyLong.containsMatchIn(text)) {
                errors += "Stale legacy copyleft reference in: $rel"
            }
            if (legacyShort.containsMatchIn(text)) {
                errors += "Stale legacy license identifier in: $rel"
            }
        }

        val docAndResFiles = mutableListOf(
            File(root, "README.md"),
            File(root, "README.en.md"),
            File(root, "CONTRIBUTING.md"),
        )
        File(root, "app/src/main/res").walkTopDown()
            .filter { it.isFile && it.name == "strings.xml" }
            .forEach { docAndResFiles += it }

        for (f in docAndResFiles) {
            if (!f.isFile) continue
            val rel = f.relativeTo(root).path.replace('\\', '/')
            val text = f.readText(Charsets.UTF_8)
            if (legacyLong.containsMatchIn(text) || legacyShort.containsMatchIn(text)) {
                errors += "Stale legacy license reference in doc/resource: $rel"
            }
        }

        if (errors.isNotEmpty()) {
            throw org.gradle.api.GradleException(
                "checkLicenseHeaders failed (${errors.size} issue(s)):\n - " + errors.joinToString("\n - "),
            )
        }
        println("checkLicenseHeaders PASSED (${sourceFiles.size} Kotlin/Gradle files + ${requiredGuards.size} guard files verified)")
    }
}
