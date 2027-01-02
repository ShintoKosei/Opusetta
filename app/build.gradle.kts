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

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import org.gradle.api.DefaultTask
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Properties

abstract class GenerateZhStringsMirrorTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceStringsXml: RegularFileProperty

    @get:Input
    abstract val localeTags: ListProperty<String>

    @get:OutputDirectory
    abstract val outputResDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val src = sourceStringsXml.get().asFile
        val outRoot = outputResDir.get().asFile
        val dst = File(outRoot, "values-zh/strings.xml")
        dst.parentFile.mkdirs()
        // Mirror canonical Simplified Chinese values/strings.xml into values-zh/strings.xml at build time
        // so devices with [zh-CN, en-US] system locales match values-zh instead of falling back to values-en.
        val filtered = src.readText(Charsets.UTF_8)
            .lineSequence()
            .filterNot { it.contains("translatable=\"false\"") }
            .joinToString("\n") + "\n"
        dst.writeText(filtered, Charsets.UTF_8)

        // Generate xml/locales_config.xml from discovered res/values-* tags so community translation PRs
        // automatically register with Android's per-app language picker without manual XML edits.
        val localesConfig = File(outRoot, "xml/locales_config.xml")
        localesConfig.parentFile.mkdirs()
        val entries = linkedSetOf<String>()
        localeTags.get().forEach { tag ->
            entries += tag
            if (tag.equals("zh-Hans", ignoreCase = true)) {
                entries += "zh"
            }
        }
        val xml = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
            appendLine("<locale-config xmlns:android=\"http://schemas.android.com/apk/res/android\">")
            entries.forEach { tag ->
                appendLine("    <locale android:name=\"$tag\" />")
            }
            appendLine("</locale-config>")
        }
        localesConfig.writeText(xml, Charsets.UTF_8)
    }
}

abstract class StripHookMetadataFactory : AsmClassVisitorFactory<InstrumentationParameters.None> {
    override fun isInstrumentable(classData: ClassData): Boolean {
        val name = classData.className
        if (name == "io.github.shintokosei.opusetta.hook.ModuleHook") return false
        return name.startsWith("io.github.shintokosei.opusetta.hook.") || name.startsWith("i.l.")
    }

    override fun createClassVisitor(classContext: ClassContext, nextClassVisitor: ClassVisitor): ClassVisitor {
        return object : ClassVisitor(Opcodes.ASM9, nextClassVisitor) {
            override fun visitAnnotation(descriptor: String?, visible: Boolean): AnnotationVisitor? {
                if (descriptor == "Lkotlin/Metadata;" ||
                    descriptor == "Lkotlin/coroutines/jvm/internal/DebugMetadata;" ||
                    descriptor == "Lkotlin/jvm/internal/SourceDebugExtension;"
                ) {
                    return null
                }
                return super.visitAnnotation(descriptor, visible)
            }
        }
    }
}

abstract class PackageScncLicenseTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val licenseFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputResourcesDir: DirectoryProperty

    @TaskAction
    fun copyLicense() {
        val dst = File(outputResourcesDir.get().asFile, "META-INF/LICENSE-SCNC-1.0.txt")
        dst.parentFile.mkdirs()
        licenseFile.get().asFile.copyTo(dst, overwrite = true)
    }
}

val nonLocaleResQualifiers = setOf(
    "night", "notnight", "land", "port", "ldrtl", "ldltr",
    "ldpi", "mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi", "nodpi", "tvdpi", "anydpi",
    "car", "desk", "television", "appliance", "watch", "vrheadset",
    "small", "normal", "large", "xlarge", "long", "notlong", "round", "notround",
)

fun discoverPackagedLocaleTags(resDir: File): List<String> {
    val tags = linkedSetOf("zh-Hans")
    resDir.listFiles()
        ?.filter { it.isDirectory && it.name.startsWith("values-") && File(it, "strings.xml").isFile }
        ?.sortedBy { it.name }
        ?.forEach { dir ->
            val qual = dir.name.removePrefix("values-")
            if (qual == "zh" || qual in nonLocaleResQualifiers || Regex("^(v|w|h|sw)\\d+.*$").matches(qual)) {
                return@forEach
            }
            val bcp47 = when {
                qual.startsWith("b+") -> qual.removePrefix("b+").replace('+', '-')
                Regex("^[a-z]{2,3}-r[A-Z]{2}$").matches(qual) -> qual.replace("-r", "-")
                Regex("^[a-z]{2,3}$").matches(qual) -> qual
                else -> return@forEach
            }
            if (!bcp47.equals("zh", ignoreCase = true) && !bcp47.equals("zh-Hans", ignoreCase = true)) {
                tags += bcp47
            }
        }
    return tags.toList()
}

val packagedLocaleTags = discoverPackagedLocaleTags(file("src/main/res"))

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystoreProperties = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.isFile) {
        propsFile.inputStream().use { load(it) }
    }
}
val releaseStorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    ?: keystoreProperties.getProperty("storeFile")
    ?: keystoreProperties.getProperty("keystorePath")
val releaseStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
    ?: System.getenv("ANDROID_STORE_PASSWORD")
    ?: keystoreProperties.getProperty("storePassword")
val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
    ?: keystoreProperties.getProperty("keyAlias")
val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
    ?: keystoreProperties.getProperty("keyPassword")
val hasReleaseSigning = !releaseStorePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    file(releaseStorePath).isFile

// Private runtime core overlay (optional, gitignored separate private repo)
val privateCoreDir = rootProject.file("core-private")
val forcePublicCore = project.hasProperty("forcePublicCore")
val usePrivateCore = !forcePublicCore && privateCoreDir.resolve("src/main/kotlin").isDirectory
val privateProguardFile = privateCoreDir.resolve("proguard-private.pro")
val privateNativeCmake = privateCoreDir.resolve("src/main/cpp/CMakeLists.txt")
val usePrivateNative = usePrivateCore && privateNativeCmake.isFile

fun extractKeystoreCertSha256(ksFile: File, storePass: String, alias: String): String {
    return runCatching {
        if (!ksFile.isFile) return ""
        val ks = KeyStore.getInstance(KeyStore.getDefaultType())
        ksFile.inputStream().use { ks.load(it, storePass.toCharArray()) }
        val cert = ks.getCertificate(alias) ?: return ""
        MessageDigest.getInstance("SHA-256")
            .digest(cert.encoded)
            .joinToString("") { "%02x".format(it) }
    }.getOrDefault("")
}

val debugKeystoreFile = File(
    System.getenv("ANDROID_USER_HOME")?.takeIf { it.isNotBlank() }
        ?: File(System.getProperty("user.home"), ".android").absolutePath,
    "debug.keystore",
)
val envCertSha256 = System.getenv("CR_SIGN_CERT_SHA256")?.trim().orEmpty()
val debugCertSha256 = envCertSha256.ifBlank {
    extractKeystoreCertSha256(debugKeystoreFile, "android", "androiddebugkey")
}
val releaseCertSha256 = envCertSha256.ifBlank {
    if (hasReleaseSigning) {
        extractKeystoreCertSha256(file(releaseStorePath!!), releaseStorePassword!!, releaseKeyAlias!!)
    } else {
        debugCertSha256
    }
}

val releaseVersionCode = 64
val overrideCode = providers.gradleProperty("versionCodeOverride").orNull?.toIntOrNull()
val localVersionFile = rootProject.file(".local-version.properties")
val isLocalDebugBuild = System.getenv("CI") == null && gradle.startParameter.taskNames.any { task ->
    val t = task.substringAfterLast(':')
    Regex("^(assemble|install|package|bundle).*Debug$").matches(t) &&
        !t.contains("UnitTest") &&
        !t.contains("AndroidTest") &&
        !t.contains("Lint")
}
val effectiveDebugVersionCode: Int = run {
    val props = Properties()
    if (localVersionFile.isFile) {
        localVersionFile.inputStream().use { props.load(it) }
    }
    val currentLocal = props.getProperty("debugVersionCode")?.toIntOrNull() ?: releaseVersionCode
    if (isLocalDebugBuild) {
        val nextDebug = maxOf(releaseVersionCode, currentLocal) + 1
        props.setProperty("debugVersionCode", nextDebug.toString())
        localVersionFile.outputStream().use { props.store(it, "Local auto-incremented debug versionCode (gitignored)") }
        println("[Opusetta] Local debug versionCode bumped to $nextDebug")
        nextDebug
    } else {
        maxOf(releaseVersionCode, currentLocal)
    }
}

android {
    namespace = "io.github.shintokosei.opusetta"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.shintokosei.opusetta"
        minSdk = 27
        targetSdk = 36
        versionCode = overrideCode ?: if (isLocalDebugBuild) effectiveDebugVersionCode else releaseVersionCode
        versionName = "2.4.1"
        buildConfigField("boolean", "HAS_PRIVATE_CORE", usePrivateCore.toString())
        buildConfigField("String", "SUPPORTED_LOCALES", "\"${packagedLocaleTags.joinToString(",")}\"")
        if (usePrivateNative) {
            ndk {
                abiFilters += listOf("arm64-v8a")
            }
            externalNativeBuild {
                cmake {
                    val ollvmEnabled = project.findProperty("crOllvm")?.toString() == "true" ||
                        System.getenv("CR_OLLVM") == "1"
                    arguments(
                        "-DCR_OLLVM=${if (ollvmEnabled) "ON" else "OFF"}",
                        "-DCR_SIGN_CERT_SHA256=$debugCertSha256",
                    )
                }
            }
        }
    }

    if (usePrivateNative) {
        val customNdkPath = System.getenv("OLLVM_NDK_ROOT")?.takeIf { it.isNotBlank() && file(it).isDirectory }
        if (customNdkPath != null) {
            val propsFile = file("$customNdkPath/source.properties")
            val pkgRevision = if (propsFile.isFile) {
                propsFile.readLines()
                    .firstOrNull { it.startsWith("Pkg.Revision") }
                    ?.substringAfter('=')
                    ?.trim()
            } else {
                null
            }
            (System.getenv("CR_NDK_VERSION")?.takeIf { it.isNotBlank() } ?: pkgRevision)?.let {
                ndkVersion = it
            }
            ndkPath = customNdkPath
        } else {
            System.getenv("CR_NDK_VERSION")?.takeIf { it.isNotBlank() }?.let { ndkVersion = it }
        }
        externalNativeBuild {
            cmake {
                path = privateNativeCmake
                version = "3.22.1"
            }
        }
    }

    sourceSets {
        getByName("main") {
            kotlin.directories.add(
                (if (usePrivateCore) privateCoreDir.resolve("src/main/kotlin")
                else file("src/publicHook/kotlin")).absolutePath,
            )
            if (usePrivateCore && privateCoreDir.resolve("src/main/res").isDirectory) {
                res.directories.add(privateCoreDir.resolve("src/main/res").absolutePath)
            }
            if (usePrivateCore && privateCoreDir.resolve("src/main/assets").isDirectory) {
                assets.directories.add(privateCoreDir.resolve("src/main/assets").absolutePath)
            }
        }
        if (usePrivateCore && privateCoreDir.resolve("src/test/kotlin").isDirectory) {
            getByName("test") {
                kotlin.directories.add(privateCoreDir.resolve("src/test/kotlin").absolutePath)
            }
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            vcsInfo {
                include = false
            }
            if (usePrivateNative) {
                externalNativeBuild {
                    cmake {
                        arguments(
                            "-DCR_RELEASE_SIGN_VERIFY=ON",
                            "-DCR_SIGN_CERT_SHA256=$releaseCertSha256",
                        )
                    }
                }
            }
            val rules = mutableListOf<Any>(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (usePrivateCore && privateProguardFile.isFile) {
                rules += privateProguardFile
            }
            proguardFiles(*rules.toTypedArray())
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
            vcsInfo {
                include = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/AL2.0"
            excludes += "/META-INF/*.version"
            excludes += "/META-INF/**/LICENSE.txt"
            excludes += "/META-INF/com/android/build/gradle/app-metadata.properties"
            excludes += "/META-INF/version-control-info.textproto"
            excludes += "/DebugProbesKt.bin"
            excludes += "/kotlin/**"
            excludes += "/kotlin/**/*.kotlin_builtins"
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

androidComponents {
    val privateManifestFile = privateCoreDir.resolve("src/main/AndroidManifest.xml")
    onVariants { variant ->
        if (usePrivateCore && privateManifestFile.isFile) {
            variant.sources.manifests.addStaticManifestFile(privateManifestFile.absolutePath)
        }
        val cap = variant.name.replaceFirstChar { it.uppercaseChar() }
        val mirrorTask = tasks.register<GenerateZhStringsMirrorTask>("generate${cap}ZhStringsMirror") {
            sourceStringsXml.set(layout.projectDirectory.file("src/main/res/values/strings.xml"))
            localeTags.set(packagedLocaleTags)
        }
        variant.sources.res?.addGeneratedSourceDirectory(
            mirrorTask,
            GenerateZhStringsMirrorTask::outputResDir,
        )
        val licenseTask = tasks.register<PackageScncLicenseTask>("package${cap}ScncLicense") {
            licenseFile.set(rootProject.layout.projectDirectory.file("LICENSE"))
        }
        variant.sources.resources?.addGeneratedSourceDirectory(
            licenseTask,
            PackageScncLicenseTask::outputResourcesDir,
        )
        if (usePrivateCore && variant.buildType == "release") {
            variant.instrumentation.transformClassesWith(
                StripHookMetadataFactory::class.java,
                InstrumentationScope.PROJECT,
            ) {}
        }
        tasks.matching { it.name == "test${cap}UnitTest" }.configureEach {
            dependsOn(mirrorTask)
        }
    }
}

tasks.matching { it.name == "check" }.configureEach {
    dependsOn(rootProject.tasks.named("checkLicenseHeaders"))
}

dependencies {
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.opuix)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons.symbol)
    implementation(libs.miuix.material)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.nav)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
