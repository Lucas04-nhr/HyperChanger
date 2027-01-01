// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

import android.content.Context
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService

internal class ModuleStatus private constructor(context: Context, service: XposedService?) {
    private val info = readHookFrameworkInfo(service)
    @JvmField val framework = info?.let(::hookFrameworkSummary)
    @JvmField val frameworkType = info?.framework?.name
    @JvmField val frameworkApi = info?.api
    @JvmField val enabled = ModuleSafetySettingsStore(context).settings.enabled
    @JvmField val connected = service != null
    @JvmField val versions = BuildConfig.HOOK_SCOPE.split(',').mapNotNull { pkg ->
        runCatching {
            val info = context.packageManager.getPackageInfo(pkg, 0)
            pkg to info.longVersionCode
        }.getOrNull()
    }.toMap()
    private val scope = service?.let { runCatching { it.scope.toList() }.getOrNull() }
    private val targets = service?.let { runCatching { it.runningTargets.toList() }.getOrNull() }
    @JvmField val scopeKnown = scope != null
    @JvmField val targetsKnown = targets != null
    @JvmField val outside = scope?.let { obsoleteScopePackages(it, BuildConfig.HOOK_SCOPE) }.orEmpty()
    @JvmField val previousOutside = (context.applicationContext as? HookApplication)?.outsideAtBind.orEmpty() - outside.toSet()
    @JvmField val missing = scope?.let { selected -> versions.keys.filterNot { it in selected } }.orEmpty()
    @JvmField val outdated = targets.orEmpty().filter {
        it.processName.substringBefore(':') in scope.orEmpty() &&
            (it.state == HookedTarget.State.STALE || it.state == HookedTarget.State.FAILED)
    }.map { it.processName }.distinct()

    companion object {
        @JvmStatic fun read(context: Context) = ModuleStatus(context, HookApplication.service.value)
        @JvmStatic fun title(pkg: String): String = ScopeApplication.entries.firstOrNull { it.packageName == pkg }
            ?.let { tr(it.title, it.title) } ?: pkg
    }
}
