// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

class CameraModule : XposedModule() {
    private var preferences: SharedPreferences? = null
    private val leica = Camera67LeicaUiHooks(this) { preferences?.cameraLeicaEnabled() == true }

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        if (param.processName.substringBefore(':') != CAMERA_PACKAGE) {
            detach()
            return
        }
        preferences = runCatching { getRemotePreferences(CAMERA_PREFERENCE_GROUP) }
            .onFailure { HookModuleLogger.log(this, ModuleLog.WARN, "Camera", "Camera preferences unavailable", it) }
            .getOrNull()
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        if (!HookModuleSafety.enter(this, param.packageName)) return
        if (param.packageName == CAMERA_PACKAGE) install(param.applicationInfo, param.defaultClassLoader)
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!HookModuleSafety.enter(this, param.packageName)) return
        if (param.packageName == CAMERA_PACKAGE) install(param.applicationInfo, param.classLoader)
    }

    private fun install(info: ApplicationInfo, loader: ClassLoader) {
        if (!OsCompatibility.areHooksAllowed() || preferences?.cameraLeicaEnabled() != true) return
        if (CameraVersionCompatibility.forApk(info) == CameraVersionCompatibility.LEICA_67) {
            leica.install(info.sourceDir, loader)
        }
    }
}
