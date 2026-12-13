import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.util.Properties

abstract class GenerateZhStringsMirrorTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceStringsXml: RegularFileProperty

    @get:OutputDirectory
    abstract val outputResDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val src = sourceStringsXml.get().asFile
        val dst = outputResDir.get().file("values-zh/strings.xml").asFile
        dst.parentFile.mkdirs()
        // Mirror canonical Simplified Chinese values/strings.xml into values-zh/strings.xml at build time
        // so devices with [zh-CN, en-US] system locales match values-zh instead of falling back to values-en.
        val filtered = src.readText(Charsets.UTF_8)
            .lineSequence()
            .filterNot { it.contains("translatable=\"false\"") }
            .joinToString("\n") + "\n"
        dst.writeText(filtered, Charsets.UTF_8)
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

// Private adversarial hook overlay (optional, gitignored separate private repo)
val privateCoreDir = rootProject.file("core-private")
val forcePublicCore = project.hasProperty("forcePublicCore")
val usePrivateCore = !forcePublicCore && privateCoreDir.resolve("src/main/kotlin").isDirectory
val privateProguardFile = privateCoreDir.resolve("proguard-private.pro")
val privateNativeCmake = privateCoreDir.resolve("src/main/cpp/CMakeLists.txt")
val usePrivateNative = usePrivateCore && privateNativeCmake.isFile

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
        versionCode = 38
        versionName = "2.1.0"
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
                    arguments("-DCR_OLLVM=${if (ollvmEnabled) "ON" else "OFF"}")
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
            if (usePrivateNative) {
                externalNativeBuild {
                    cmake {
                        arguments("-DCR_RELEASE_SIGN_VERIFY=ON")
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
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/*.version"
            excludes += "/META-INF/**/LICENSE.txt"
            excludes += "/META-INF/com/android/build/gradle/app-metadata.properties"
            excludes += "/META-INF/version-control-info.textproto"
            excludes += "/DebugProbesKt.bin"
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
    onVariants { variant ->
        val cap = variant.name.replaceFirstChar { it.uppercaseChar() }
        val mirrorTask = tasks.register<GenerateZhStringsMirrorTask>("generate${cap}ZhStringsMirror") {
            sourceStringsXml.set(layout.projectDirectory.file("src/main/res/values/strings.xml"))
        }
        variant.sources.res?.addGeneratedSourceDirectory(
            mirrorTask,
            GenerateZhStringsMirrorTask::outputResDir,
        )
    }
}

dependencies {
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.material.color.utilities)
    implementation(libs.kotlinx.coroutines.android)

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
