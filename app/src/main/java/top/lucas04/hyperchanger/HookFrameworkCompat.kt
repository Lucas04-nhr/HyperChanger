// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import io.github.libxposed.service.XposedService

internal enum class HookFramework { VECTOR, LSPOSED }

internal data class HookFrameworkInfo(val name: String?, val version: String?, val api: Int?) {
    val framework: HookFramework? get() = identifyHookFramework(name)
}

internal fun identifyHookFramework(name: String?): HookFramework? = when {
    name?.trim()?.equals("Vector", ignoreCase = true) == true -> HookFramework.VECTOR
    name?.trim()?.startsWith("Vector ", ignoreCase = true) == true -> HookFramework.VECTOR
    name?.contains("LSPosed", ignoreCase = true) == true -> HookFramework.LSPOSED
    else -> null
}

/** Read the connected service, never an installed manager's unrelated APK version. */
internal fun readHookFrameworkInfo(service: XposedService?): HookFrameworkInfo? {
    if (service == null) return null
    return HookFrameworkInfo(
        runCatching { service.frameworkName.trim().takeIf(String::isNotBlank) }.getOrNull(),
        runCatching { service.frameworkVersion.trim().takeIf(String::isNotBlank) }.getOrNull(),
        runCatching { service.apiVersion }.getOrNull(),
    )
}

internal fun hookFrameworkSummary(info: HookFrameworkInfo?): String =
    tr("framework_summary", "%s %s（API %s）").format(
        info?.name ?: tr("framework_unknown_name", "Xposed 框架"),
        info?.version ?: tr("未检测到", "未检测到"),
        info?.api?.toString() ?: tr("未检测到", "未检测到"),
    )
