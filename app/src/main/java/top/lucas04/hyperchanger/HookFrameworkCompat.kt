// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import io.github.libxposed.service.XposedService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal enum class HookFramework(val managerPackage: String, val managerActivity: String) {
    VECTOR("org.matrix.vector.manager", "org.matrix.vector.manager.ui.MainActivity"),
    LSPOSED("org.lsposed.manager", "org.lsposed.manager.ui.activity.MainActivity"),
}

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

// Used only to choose an offline manager, never to infer that this module is connected.
internal val activeHookFrameworkProbe = """
    for directory in /data/adb/modules/*; do
        [ -f "${'$'}directory/module.prop" ] || continue
        [ -f "${'$'}directory/disable" ] && continue
        [ -f "${'$'}directory/remove" ] && continue
        id=''; name=''
        while IFS='=' read -r key value; do
            case "${'$'}key" in id) id="${'$'}value" ;; name) name="${'$'}value" ;; esac
        done < "${'$'}directory/module.prop"
        case "${'$'}id:${'$'}name" in
            zygisk_vector:*|*:Vector) printf 'VECTOR\n' ;;
            *lsposed*|*LSPosed*|*LSPOSED*) printf 'LSPOSED\n' ;;
        esac
    done
""".trimIndent()

internal fun offlineHookFramework(output: String): HookFramework? =
    output.lineSequence().map(String::trim).mapNotNull { line ->
        HookFramework.entries.firstOrNull { it.name == line }
    }.distinct().toList().singleOrNull()

internal fun hookManagerIntents(context: Context, framework: HookFramework): List<Intent> {
    val pm = context.packageManager
    val standalone = runCatching { pm.getLaunchIntentForPackage(framework.managerPackage) }
        .getOrNull() ?: Intent(Intent.ACTION_MAIN).setClassName(framework.managerPackage, framework.managerActivity)
    standalone.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    // Match LSPosed ShortcutUtil: INFO/LAUNCHER first, then the first activity in Shell's main process.
    val host = "com.android.shell"
    val component = runCatching { pm.getLaunchIntentForPackage(host)?.component }.getOrNull()
        ?: runCatching {
            pm.getPackageInfo(host, PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong()))
                .activities?.firstOrNull { it.processName == it.packageName }
                ?.let { android.content.ComponentName(it.packageName, it.name) }
        }.getOrNull()
    val parasitic = component?.let {
        Intent(Intent.ACTION_MAIN)
            .setComponent(it)
            .setPackage(host)
            .addCategory("${framework.managerPackage}.LAUNCH_MANAGER")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return when (framework) {
        HookFramework.LSPOSED -> listOfNotNull(parasitic, standalone)
        HookFramework.VECTOR -> listOfNotNull(standalone, parasitic)
    }
}

// Some ROMs expose no exported Shell activity. Only retry the identified framework's
// explicit shortcut, never an arbitrary intent or a package selected by the caller.
private suspend fun retryManagerShortcut(intent: Intent, framework: HookFramework): Boolean {
    val component = intent.component ?: return false
    val category = "${framework.managerPackage}.LAUNCH_MANAGER"
    if (component.packageName != "com.android.shell" || !intent.hasCategory(category)) return false
    val name = component.flattenToString().replace("'", "'\\''")
    return withContext(Dispatchers.IO) {
        runCatching {
            val result = ModuleRoot.run(
                "am start -W --user current -a android.intent.action.MAIN -c $category -p com.android.shell -n '$name'",
                8192,
            )
            result.code == 0 && !result.truncated && result.output.lineSequence().any { it.trim() == "Status: ok" }
        }.getOrDefault(false)
    }
}

// The receiver requires CONTROL_INCALL_EXPERIENCE. Broadcast delivery alone does not
// establish that the manager opened, since a broadcast with no receivers also succeeds.
private suspend fun requestLsposedManager(): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val result = ModuleRoot.run(
            "am broadcast --user current -a android.telephony.action.SECRET_CODE -d android_secret_code://5776733",
            4096,
        )
        result.code == 0 && !result.truncated && "Broadcast completed" in result.output
    }.getOrDefault(false)
}

internal suspend fun openHookFrameworkManager(context: Context) {
    val service = HookApplication.service.value
    val framework = withContext(Dispatchers.IO) {
        if (service != null) readHookFrameworkInfo(service)?.framework
        else runCatching {
            val result = ModuleRoot.run(activeHookFrameworkProbe, 8192)
            if (result.code == 0 && !result.truncated) offlineHookFramework(result.output) else null
        }.getOrNull()
    }
    withContext(Dispatchers.Main) {
        val owner = context as? LifecycleOwner
        fun inForeground() = owner == null || owner.lifecycle.currentState == Lifecycle.State.RESUMED
        if (!inForeground()) return@withContext
        if (framework == HookFramework.LSPOSED && owner != null) {
            if (requestLsposedManager()) delay(900)
            if (!inForeground()) return@withContext
        }
        val intents = if (framework != null) hookManagerIntents(context, framework) else {
            // An unknown parasitic category can launch an ordinary Shell screen. Only
            // try installed standalone managers when no framework could be identified.
            HookFramework.entries.mapNotNull { runCatching {
                context.packageManager.getLaunchIntentForPackage(it.managerPackage)
            }.getOrNull() }
        }
        for (intent in intents) {
            if (!inForeground()) return@withContext
            try {
                context.startActivity(intent)
                return@withContext
            } catch (failure: RuntimeException) {
                if (failure !is SecurityException && failure !is ActivityNotFoundException) throw failure
                if (framework != null && retryManagerShortcut(intent, framework)) return@withContext
            }
        }
        Toast.makeText(context, tr("framework_manager_open_failed", "无法打开框架管理器，请确认 Vector 或 LSPosed 已安装并启用。"), Toast.LENGTH_SHORT).show()
    }
}
