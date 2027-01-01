// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
// Copyright (C) 2026 Lucas04-nhr

import java.security.MessageDigest
import java.time.LocalDate
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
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

// Include new sources by default. LocalWidgetCatalogPage.java and mixed UI/hook sources
// such as GalleryPhotoHookSettings.kt run in target processes and must stay in the digest.
val appOnlySources = setOf(
    "AboutInfo", "AgreementCode", "AppGlassMaterialSettings", "AppInterfaceComponents", "AppLanguage",
    "AppLiquidGlass", "AppMochiTheme", "AppThemeSettings", "BgEffect", "Changelog", "CompletionConfetti",
    "DeviceStyleFourControls", "DeviceStyleThreeControls", "DiagnosticReport", "GlassBottomSheet",
    "GlassDropdownMenu", "GlassWindowDialog", "HiddenEntryGesture", "HomeStatus", "HookApplication",
    "HookFrameworkCompat", "HookLog", "HookVersions", "IconCatalogData", "InteractiveWallpaperPreview",
    "IslandSimulationImageDialog", "LaunchAnimation", "LegalDocumentContent", "LockscreenWidgetEditorExtended",
    "LogExport", "MiuixCheckIcon", "ModuleHotReloadPreferences", "ModuleLogExporter", "ModuleLogEnvironment",
    "ModuleSearchResult", "ModuleSearchSettings", "ModuleStatus", "NameBrush", "NavigationAppSearchField",
    "Onboarding", "PersonalAssistantBackgroundDialog", "PortalJapaneseOcrPreferences", "RestartFailureDialog",
    "RestartRecommendationSnapshot", "RestartRecommendationTracker", "ScreenCornerAlignment", "SeamlessCard",
    "SettingsModuleEntryIconPreference", "SettingsSearch", "SettingsSearchIndex", "SharedViewTransitions",
    "StatusBarIconImportDialog", "SystemUiRestarter", "Troubleshooting", "UpdateArchive", "UpdateChecker",
    "UpdateDownloadService", "UpdateFileProvider", "UpdateProgress", "UpdatePrompt", "UpdateText", "Versions",
)
val appOnlyScreen = Regex("""\w+(?:Activity|Screen)\.(?:kt|java)|\w+Pages?\.kt""")
val hookDrawables = Regex("""ic_audio_logo_.*|ic_control_center_.*|ic_cpu_vendor_.*|ic_hyperchanger_settings_entry|hc_cc_preview_wlan""")

fun hookFingerprint(): String {
    val main = layout.projectDirectory.dir("src/main").asFile
    val inputs = listOf("java", "cpp", "resources/META-INF/xposed", "res").flatMap { dir ->
        main.resolve(dir).walkTopDown().filter { source ->
            source.isFile && !source.name.startsWith(".") && when (dir) {
                "java" -> source.nameWithoutExtension !in appOnlySources && !appOnlyScreen.matches(source.name)
                "res" -> hookDrawables.matches(source.nameWithoutExtension)
                else -> true
            }
        }.toList()
    }
    val digest = MessageDigest.getInstance("SHA-256")
    for (source in inputs.sortedBy { it.invariantSeparatorsPath }) {
        val path = source.relativeTo(main).invariantSeparatorsPath
        val bytes = source.readBytes()
        digest.update("$path:${bytes.size}:".toByteArray())
        digest.update(bytes)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

android {
    namespace = "top.lucas04.hyperchanger"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    ndkVersion = "30.0.16248370"

    defaultConfig {
        applicationId = "top.lucas04.hyperchanger"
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
        val commit = providers.environmentVariable("GITHUB_SHA").orNull.orEmpty().takeIf { ci && it.matches(Regex("[0-9a-f]{40}")) }.orEmpty()
        buildConfigField("String", "BUILD_COMMIT", "\"$commit\"")
        buildConfigField("String", "BUILD_DATE", "\"$buildDate\"")
        buildConfigField("String", "HOOK_FINGERPRINT", "\"${hookFingerprint()}\"")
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

    // Unit tests exist for this build type only, so that CI does not compile the sources twice.
    testBuildType = "release"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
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

dependencies {
    testImplementation(libs.junit)

    implementation(project(":ui"))
    implementation(libs.bundles.miuix)
    implementation(libs.miuix.material)
    implementation("io.github.kyant0:backdrop:2.0.0")
    implementation("io.github.feice11:mochi-compose:0.3.0") {
        exclude(group = "io.github.kyant0", module = "backdrop")
    }
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("io.github.kyant0:shapes:1.2.0")

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.core:core-ktx:1.19.0")
    implementation(libs.zxing.core)
    // Preserve auxiliary alpha planes on Apple HEIC foreground layers.
    implementation("io.github.awxkee:avif-coder:2.2.0")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    implementation("org.luckypray:dexkit:2.2.0")
    implementation("com.materialkolor:material-color-utilities:6.1.0")

    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)
}
