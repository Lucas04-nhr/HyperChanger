// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.Context
import android.content.pm.PackageManager
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import java.io.File
import java.io.FileOutputStream
import top.lucas04.hyperchanger.ModuleLog as Log

/**
 * Writes the native launcher configuration consumed by the launcher patcher.
 * Removed features (recents clear button modes, folder column count and folder
 * icon row spacing) are always written as disabled.
 */
internal fun syncHomeRecentsNativeConfig(
    param: PackageLoadedParam,
    materialSettings: HomeMaterialSettings = HomeMaterialSettings(),
    multiSplitSettings: HomeMultiSplitSettings = HomeMultiSplitSettings(),
    fullGlass: HomeGlassNativeSettings = HomeGlassNativeSettings(),
    widgets: WidgetSettings = WidgetSettings(),
    folderViewport: HomeFolderViewportSettings = HomeFolderViewportSettings(),
    launchAnimation: HomeLaunchAnimationSettings = HomeLaunchAnimationSettings(),
    appearance: HomeAppearanceSettings = HomeAppearanceSettings(),
    menu: ShortcutMenuNative = ShortcutMenuNative(),
) {
    val dataDir = param.applicationInfo.dataDir ?: return
    val target = File(dataDir, "files/hyperpatch.bin")
    val desktopAllowed = ModuleSafetyRuntime.allows(SafetySection.DESKTOP)
    val glassAllowed = ModuleSafetyRuntime.allows(SafetySection.GLASS)
    val blob = buildHomeLauncherBlob(
        if (glassAllowed) materialSettings else HomeMaterialSettings(), multiSplitSettings.enabled,
        if (glassAllowed) fullGlass else HomeGlassNativeSettings(),
        widgets.copy(androidGlass = glassAllowed && widgets.androidGlass),
        folderViewport, if (desktopAllowed) appearance else HomeAppearanceSettings(),
        if (!desktopAllowed) ShortcutMenuNative() else if (glassAllowed) menu else menu.copy(glass = HomeGlassNativeRecord()))
    runCatching {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(temp).use { it.write(blob); it.fd.sync() }
        if (!temp.renameTo(target)) {
            target.outputStream().use { it.write(blob); it.flush() }
            temp.delete()
        }
        target.setReadable(true, false)
        target.parentFile?.setExecutable(true, false)
        val tiltFlag = File(dataDir, "files/hyperchanger-launch-tilt")
        if (desktopAllowed && launchAnimation.enabled) {
            tiltFlag.writeText(launchAnimation.toNativeConfigPayload())
            tiltFlag.setReadable(true, false)
        } else if (tiltFlag.exists()) {
            tiltFlag.delete()
        }
    }.onFailure { error ->
        top.lucas04.hyperchanger.ModuleLog.w("HyperChangerHomeRecents", "Could not write native launcher config", error)
    }
}

internal fun stageHomeRecentsNativeConfig(
    context: Context,
    materialSettings: HomeMaterialSettings = readHomeMaterialSettings(
        context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE),
    ),
    multiSplitSettings: HomeMultiSplitSettings = readLocalHomeMultiSplitSettings(context),
): Boolean = runCatching {
    val local = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)
    val safety = readModuleSafety(local)
    val desktopAllowed = safety.allows(SafetySection.DESKTOP)
    val glassAllowed = safety.allows(SafetySection.GLASS)
    val menu = if (desktopAllowed) resolveShortcutMenu(local, context) else ShortcutMenuNative()
    val blob = if (!desktopAllowed) buildHomeLauncherBlob(fullGlass = HomeGlassNativeSettings())
    else buildHomeLauncherBlob(
        if (glassAllowed) materialSettings else HomeMaterialSettings(), multiSplitSettings.enabled,
        if (glassAllowed) resolveHomeGlassNativeSettings(local) else HomeGlassNativeSettings(),
        readWidgetSettings(local).let { it.copy(androidGlass = glassAllowed && it.androidGlass) },
        readHomeFolderViewport(local), readHomeAppearance(local),
        if (glassAllowed) menu else menu.copy(glass = HomeGlassNativeRecord()))
    // The Rust launcher cannot reliably read /data/adb, and its native startup
    // can precede Java package callbacks. Stage the complete config directly in
    // its own data directory with the launcher's UID and SELinux file context.
    val launcherDataDir = context.packageManager.getApplicationInfo(
        "com.miui.home", PackageManager.ApplicationInfoFlags.of(0),
    ).dataDir ?: error("Launcher data directory unavailable")
    val launchAnim = readHomeLaunchAnimationSettings(local)
    val bounds = runCatching {
        context.getSystemService(android.view.WindowManager::class.java)?.maximumWindowMetrics?.bounds
    }.getOrNull()
    val dispW = if (bounds != null) minOf(bounds.width(), bounds.height()) else 0
    val dispH = if (bounds != null) maxOf(bounds.width(), bounds.height()) else 0
    val launchMotionPayload = if (desktopAllowed && launchAnim.enabled) {
        launchAnim.toNativeConfigPayload(dispW, dispH)
    } else ""
    val command = buildHomeLauncherStageCommand(launcherDataDir, blob.size, if (desktopAllowed && multiSplitSettings.enabled) 6 else 3, moduleSafetyNativeFlags(local), launchMotionPayload)
    // Android app-data isolation hides other apps' directories in our mount
    // namespace, even after gaining UID 0. Magisk/KernelSU -M uses the global one.
    val process = ProcessBuilder("su", "-M", "-c", command).redirectErrorStream(true).start()
    val transfer = runCatching { process.outputStream.use { it.write(blob) } }
    val output = process.inputStream.bufferedReader().use { it.readText() }
    val exitCode = process.waitFor()
    check(exitCode == 0) { "Root config transport for $launcherDataDir exited $exitCode: $output" }
    transfer.getOrThrow()
    runCatching {
        val requested = readShortcutMenu(local).colorMode
        File(context.filesDir, "home-config-write.log").writeText(
            "${System.currentTimeMillis()}: Config staged successfully\n" +
                "Shortcut menu foreground requested=$requested resolved=${menu.colorMode}\n",
        )
    }
    true
}.onFailure {
    Log.w("HyperChangerHomeRecents", "Could not stage native launcher config", it)
    // Persist diagnostics even on devices that suppress app logcat messages.
    runCatching {
        File(context.filesDir, "home-config-write.log").writeText(
            "${System.currentTimeMillis()}: Config staging failed\n${it.stackTraceToString()}\n",
        )
    }
}
    .getOrDefault(false)
