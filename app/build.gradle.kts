// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
// Copyright (C) 2026 Lucas04-nhr

import java.time.LocalDate
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signing comes from the SIGNING_* environment variables (CI) or from signing.* in local.properties.
// Without either, debug builds use the debug key and release builds stay unsigned.
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun signingValue(key: String, env: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty("signing.$key")?.takeIf { it.isNotBlank() }
val signingStoreFile = signingValue("storeFile", "SIGNING_STORE_FILE")
    ?.replaceFirst(Regex("^~(?=/|$)"), System.getProperty("user.home"))
// The packages that hooks may run in. HookModuleSafety checks them, so scope.list is the only place to edit.
val hookScope = file("src/main/resources/META-INF/xposed/scope.list").readLines()
    .map(String::trim).filter(String::isNotEmpty)
val buildDate = LocalDate.now().toString().replace('-', '.')

android {
    namespace = "btm.m.os4.systemuihook"
    // miuix 0.9.5-rc06 / Compose BOM 2026.08 require the 37.2 minor platform.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    ndkVersion = "30.0.16248370"

    defaultConfig {
        applicationId = "btm.m.os4.systemuihook"
        minSdk = 35
        targetSdk = 37
        versionCode = providers.environmentVariable("BUILD_VERSION_CODE").orNull?.toInt() ?: 1000
        // The next stable version, without a suffix. Raise it right after a release: every CI build that is
        // not stable is a nightly of this version (2.0.0-stable < 2.0.1-nightly < 2.0.1-stable).
        // Always three numbers. CI sets RELEASE_BUILD for version tags. Local builds end in "-debug".
        versionName = "2.0.0"
        val ci = providers.environmentVariable("GITHUB_ACTIONS").orNull == "true"
        val stable = providers.environmentVariable("RELEASE_BUILD").orNull == "true"
        versionNameSuffix = if (!ci) "-debug" else if (stable) "-stable" else "-nightly"
        buildConfigField("String", "BUILD_DATE", "\"$buildDate\"")
        buildConfigField("String", "HOOK_SCOPE", "\"${hookScope.joinToString(",")}\"")
        ndk { abiFilters += "arm64-v8a" }

    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    signingConfigs {
        if (signingStoreFile != null) {
            create("local") {
                storeFile = file(signingStoreFile)
                storePassword = signingValue("storePassword", "SIGNING_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "SIGNING_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8: the mapping file is build/outputs/mapping/release/mapping.txt
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        if (signingStoreFile != null) {
            getByName("debug") { signingConfig = signingConfigs.getByName("local") }
            getByName("release") { signingConfig = signingConfigs.getByName("local") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        prefab = true
    }

    lint {
        // CI does not run lint: it adds lintVital to every release build. Run it by hand when needed.
        checkReleaseBuilds = false
    }

    packaging {
        // avif-coder is installed on demand from the pinned runtime archive.
        jniLibs.excludes += setOf(
            "**/libaom.so",
            "**/libcoder.so",
            "**/libdav1d.so",
            "**/libde265.so",
            "**/libheif.so",
            "**/libx265.so",
        )
        // tesseract4android is installed on demand from the pinned runtime archive.
        jniLibs.excludes += setOf(
            "**/libjpeg.so",
            "**/libleptonica.so",
            "**/libpngx.so",
            "**/libtesseract.so",
        )
        resources {
            merges += "META-INF/xposed/*"
            excludes += "**"
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        // Compress DEX in the distributed APK; keep native libraries directly loadable.
        variant.packaging.dex.useLegacyPackaging.set(true)
    }
}

// The AAR metadata gate is disabled for every module in the root build.gradle.kts
// (miuix rc06 / Compose BOM 2026.08 request compileSdk 37.2 while we build on 37.0).

dependencies {
    // Merged HyperMusicCover-Enhanced (single APK, same Xposed identity).
    implementation(project(":hmc-enhanced"))
    implementation(project(":hyper-transit"))

    implementation("io.github.itoseo:coui:0.0.1-alpha8")
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-material-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-glass-android:0.9.5-rc06")
    implementation("io.github.kyant0:backdrop:2.0.0")
    implementation("io.github.feice11:mochi-compose:0.3.0") {
        exclude(group = "io.github.kyant0", module = "backdrop")
    }
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("io.github.kyant0:shapes:1.2.0")

    // Compose is unified on the AndroidX BOM that hmc-enhanced also uses (the host
    // sources import androidx.compose.* directly).
    implementation(platform("androidx.compose:compose-bom:2026.08.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    implementation("com.google.zxing:core:3.5.3")
    // Preserve auxiliary alpha planes on Apple HEIC foreground layers.
    implementation("io.github.awxkee:avif-coder:2.2.0")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    implementation("org.luckypray:dexkit:2.2.0")
    implementation("com.bytedance.android:shadowhook:2.0.1")
    implementation("com.android.tools.smali:smali-dexlib2:3.0.9")
    implementation("com.android.tools.build:apksig:8.7.3")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.1")
    implementation("io.github.proify.lyricon:subscriber:0.1.70")
    implementation("com.mocharealm.accompanist:lyrics-core:0.4.7")
    implementation("com.materialkolor:material-color-utilities:6.1.0")

    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
}
