import java.util.Properties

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
        versionCode = 35
        versionName = "2.0.10"
        buildConfigField("boolean", "HAS_PRIVATE_CORE", usePrivateCore.toString())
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
