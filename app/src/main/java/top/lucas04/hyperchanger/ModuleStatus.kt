// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

import android.content.Context
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService

internal class ModuleStatus private constructor(context: Context, service: XposedService?) {
    val info = readHookFrameworkInfo(service)
    @JvmField val framework = info?.let(::hookFrameworkSummary)
    @JvmField val frameworkType = info?.framework?.name
    @JvmField val frameworkApi = info?.api
    @JvmField val enabled = ModuleSafetySettingsStore(context).settings.enabled
    @JvmField val connected = service != null
    private val packages = BuildConfig.HOOK_SCOPE.split(',').mapNotNull { pkg ->
        runCatching {
            pkg to context.packageManager.getPackageInfo(pkg, 0)
        }.getOrNull()
    }.toMap()
    @JvmField val versions = packages.mapValues { it.value.longVersionCode }
    private val app = context.applicationContext as? HookApplication
    private val scope = service?.let { runCatching { it.scope.toList() }.getOrNull() }
    private val targets = service?.let { runCatching { it.runningTargets.toList() }.getOrNull() }
    @JvmField val scopeKnown = scope != null
    @JvmField val outside = scope?.let { obsoleteScopePackages(it, BuildConfig.HOOK_SCOPE) }.orEmpty()
    @JvmField val previousOutside = app?.outsideAtBind.orEmpty() - outside.toSet()
    @JvmField val missing = scope?.let { selected -> versions.keys.filterNot { it in selected } }.orEmpty()
    private val candidates = targets.orEmpty().filter {
        val pkg = it.processName.substringBefore(':')
        pkg in scope.orEmpty() && packages[pkg]?.applicationInfo?.uid == it.uid && it.pid > 1
    }
    private val live = candidates.associate { it.pid to processExists(it.pid) }
    @JvmField val targetsKnown = targets != null && null !in live.values
    private val scopedTargets = candidates.filter { live[it.pid] == true }
    val runningApps = ScopeApplication.entries.filterTo(linkedSetOf()) { target ->
        scopedTargets.any { it.processName.substringBefore(':') == target.packageName }
    }
    @JvmField val outdated = scopedTargets.filter {
        it.state == HookedTarget.State.STALE && app?.hasSameHooks(it.loadedVersionCode) != true
    }.map { it.processName }.distinct()
    @JvmField val failed = candidates.filter { it.state == HookedTarget.State.FAILED && live[it.pid] != false }
        .map { it.processName }.distinct()
    val restartTargets = runningApps.filterTo(linkedSetOf()) { target ->
        outdated.any { it.substringBefore(':') == target.packageName }
    }
    val scopeCount = scope?.count { it in versions }

    companion object {
        @JvmStatic fun read(context: Context) = ModuleStatus(context, HookApplication.service.value)
        @JvmStatic fun title(pkg: String): String = ScopeApplication.entries.firstOrNull { it.packageName == pkg }
            ?.let { tr(it.title, it.title) } ?: pkg
    }
}

private fun processExists(pid: Int): Boolean? = try {
    // Signal zero checks existence without sending a signal or requesting root.
    Os.kill(pid, 0)
    true
} catch (error: ErrnoException) {
    when (error.errno) {
        OsConstants.ESRCH -> false
        OsConstants.EPERM -> true // The kernel found the PID but denied cross-UID signaling.
        else -> null
    }
}
