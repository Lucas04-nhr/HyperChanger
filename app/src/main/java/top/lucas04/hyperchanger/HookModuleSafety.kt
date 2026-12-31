// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import io.github.libxposed.api.XposedModule

object HookModuleSafety {
    /** Generated from META-INF/xposed/scope.list by app/build.gradle.kts, so the two cannot differ. */
    private val allowedPackages = BuildConfig.HOOK_SCOPE.split(',').toHashSet()

    @JvmStatic
    fun enter(module: XposedModule, packageName: String): Boolean {
        // Keep this first: in any other package nothing may be read, logged or initialized.
        if (packageName !in allowedPackages) return false
        val prefs = module.getRemotePreferences(REMOTE_PREFERENCE_GROUP)
        HookModuleLogger.attach(module, prefs)
        return ModuleSafetyRuntime.initialize(prefs, packageName)
    }
}
