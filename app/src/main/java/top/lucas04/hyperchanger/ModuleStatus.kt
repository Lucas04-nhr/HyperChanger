// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

import android.content.Context
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService

internal class ModuleStatus private constructor(context: Context, service: XposedService?) {
    val info = readHookFrameworkInfo(service)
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
    private val app = context.applicationContext as? HookApplication
    private val scope = service?.let { runCatching { it.scope.toList() }.getOrNull() }
    private val targets = service?.let { runCatching { it.runningTargets.toList() }.getOrNull() }
    @JvmField val scopeKnown = scope != null
    @JvmField val targetsKnown = targets != null
    @JvmField val outside = scope?.let { obsoleteScopePackages(it, BuildConfig.HOOK_SCOPE) }.orEmpty()
    @JvmField val previousOutside = app?.outsideAtBind.orEmpty() - outside.toSet()
    @JvmField val missing = scope?.let { selected -> versions.keys.filterNot { it in selected } }.orEmpty()
    private val scopedTargets = targets.orEmpty().filter {
        val pkg = it.processName.substringBefore(':')
        pkg in scope.orEmpty() && pkg in versions
    }
    @JvmField val outdated = scopedTargets.filter {
        it.state == HookedTarget.State.STALE && app?.hasSameHooks(it.loadedVersionCode) != true
    }.map { it.processName }.distinct()
    @JvmField val failed = scopedTargets.filter { it.state == HookedTarget.State.FAILED }
        .map { it.processName }.distinct()
    val restartTargets = ScopeApplication.entries.filterTo(linkedSetOf()) { target ->
        outdated.any { it.substringBefore(':') == target.packageName }
    }
    val scopeCount = scope?.count { it in versions }

    companion object {
        @JvmStatic fun read(context: Context) = ModuleStatus(context, HookApplication.service.value)
        @JvmStatic fun title(pkg: String): String = ScopeApplication.entries.firstOrNull { it.packageName == pkg }
            ?.let { tr(it.title, it.title) } ?: pkg
    }
}
