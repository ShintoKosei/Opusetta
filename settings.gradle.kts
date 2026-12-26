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

import java.io.File
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipFile

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

val opuixVersion = "0.1.0"
val opuixRepoZipSha256 = "1139b936b08f765a55fc6386acde2438a28ff49b93b2caf03800068df4456456"
val opuixLocalStagingDir = File(rootDir.parentFile, "Opuix/build/maven-repo")
val opuixCachedRepoDir = file(".gradle/opuix-maven-v$opuixVersion")
val opuixAarRelPath = "com/nl8526/opuix/opuix-android/$opuixVersion/opuix-android-$opuixVersion.aar"

val opuixRepoDir: File = if (File(opuixLocalStagingDir, opuixAarRelPath).isFile) {
    opuixLocalStagingDir
} else {
    if (!File(opuixCachedRepoDir, opuixAarRelPath).isFile) {
        val zipUrl = URI(
            "https://github.com/ShintoKosei/Opuix/releases/download/v$opuixVersion/opuix-v$opuixVersion-maven-repo.zip",
        ).toURL()
        val tmpZip = File(opuixCachedRepoDir.parentFile, "opuix-v$opuixVersion-maven-repo.zip").apply {
            parentFile.mkdirs()
        }
        val httpProxy: Proxy = run {
            val propHost = System.getProperty("https.proxyHost")?.trim().orEmpty()
                .ifEmpty { System.getProperty("http.proxyHost")?.trim().orEmpty() }
            val propPort = System.getProperty("https.proxyPort")?.trim()?.toIntOrNull()
                ?: System.getProperty("http.proxyPort")?.trim()?.toIntOrNull()
            if (propHost.isNotEmpty() && propPort != null && propPort in 1..65535) {
                Proxy(Proxy.Type.HTTP, InetSocketAddress(propHost, propPort))
            } else {
                val envRaw = listOf("HTTPS_PROXY", "https_proxy", "HTTP_PROXY", "http_proxy")
                    .firstNotNullOfOrNull { k -> System.getenv(k)?.trim()?.takeIf { it.isNotEmpty() } }
                val parsed = envRaw?.let { raw ->
                    runCatching { URI(if ("://" in raw) raw else "http://$raw") }.getOrNull()
                }
                val h = parsed?.host?.trim().orEmpty()
                val p = parsed?.port ?: -1
                if (h.isNotEmpty() && p in 1..65535) {
                    Proxy(Proxy.Type.HTTP, InetSocketAddress(h, p))
                } else {
                    Proxy.NO_PROXY
                }
            }
        }
        val conn = (zipUrl.openConnection(httpProxy) as java.net.HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "Opusetta-Gradle")
        }
        conn.inputStream.use { inp -> tmpZip.outputStream().use { out -> inp.copyTo(out) } }
        val actualSha = MessageDigest.getInstance("SHA-256")
            .digest(tmpZip.readBytes())
            .joinToString("") { "%02x".format(it) }
        check(actualSha == opuixRepoZipSha256) {
            "Opuix Maven bundle SHA-256 mismatch: expected $opuixRepoZipSha256, got $actualSha"
        }
        opuixCachedRepoDir.deleteRecursively()
        opuixCachedRepoDir.mkdirs()
        val rootCanon = opuixCachedRepoDir.canonicalPath + File.separator
        ZipFile(tmpZip).use { zf ->
            val entries = zf.entries()
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                val dst = File(opuixCachedRepoDir, e.name)
                check(dst.canonicalPath.startsWith(rootCanon)) { "Unsafe zip entry: ${e.name}" }
                if (e.isDirectory) {
                    dst.mkdirs()
                } else {
                    dst.parentFile.mkdirs()
                    zf.getInputStream(e).use { inp -> dst.outputStream().use { out -> inp.copyTo(out) } }
                }
            }
        }
        tmpZip.delete()
    }
    opuixCachedRepoDir
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven {
            name = "OpuixLocal"
            url = opuixRepoDir.toURI()
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "Opusetta"
include(":app")
