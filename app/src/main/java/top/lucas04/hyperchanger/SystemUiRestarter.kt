// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread

object SystemUiRestarter {
    internal data class Failure(val title: String, val message: String)
    private val failureState = MutableStateFlow<Failure?>(null)
    internal val failure = failureState.asStateFlow()

    internal fun dismissFailure(displayed: Failure) {
        failureState.compareAndSet(displayed, null)
    }

    private fun showFailure(message: String, partial: Boolean = false) {
        failureState.value = Failure(
            if (partial) tr("部分应用重启失败", "部分应用重启失败") else tr("重启失败", "重启失败"),
            message,
        )
    }

    private val busy = MutableStateFlow(false)
    internal val restarting = busy.asStateFlow()

    fun restart(context: Context, targets: Set<ScopeApplication>, onComplete: (Set<ScopeApplication>) -> Unit = {}) {
        if (!busy.compareAndSet(false, true)) return
        val app = context.applicationContext
        thread(name = "scope-app-restart", isDaemon = true) {
            val completed = mutableSetOf<ScopeApplication>()
            try {
                restartSelected(app, targets, completed)
            } catch (_: Exception) {
                showFailure(app.getString(R.string.restart_status_unknown))
            } finally {
                Handler(Looper.getMainLooper()).post {
                    busy.value = false
                    onComplete(completed)
                }
            }
        }
    }

    private fun restartSelected(context: Context, targets: Set<ScopeApplication>, completed: MutableSet<ScopeApplication>) {
        if (targets.isEmpty()) {
            showFailure(tr("请至少选择一个作用域应用", "请至少选择一个作用域应用"))
            return
        }
        val rootCheck = runSu("id -u")
        if (rootCheck.exitCode != 0 || rootCheck.output.trim() != "0") {
            showFailure(tr("未获得 Root 权限（su 被拒绝、未授权或不可用）", "未获得 Root 权限（su 被拒绝、未授权或不可用）"))
            return
        }
        val processes = runSu("ps -A -w -o PID,UID,NAME")
        val snapshot = parseRestartProcesses(processes.output)
        if (processes.exitCode != 0 || snapshot.isEmpty()) {
            showFailure(context.getString(R.string.restart_status_unknown))
            return
        }
        var restarted = 0
        val failures = mutableListOf<String>()
        for (target in targets) {
            val title = tr(target.title, target.title)
            val pkg = target.packageName
            val uid = try {
                context.packageManager.getPackageUid(pkg, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                failures += "$title：${tr("应用未安装或包名不存在", "应用未安装或包名不存在")}"
                continue
            }
            val matches = snapshot.filter { it.belongsTo(pkg, uid) }
            if (matches.isNotEmpty()) {
                val result = stopProcesses(target, uid, matches)
                if (result.exitCode != 0) {
                    failures += "$title：${restartFailureReason(result)}"
                    continue
                }
                if (result.output.lineSequence().any { it == "stopped" }) restarted++
            }
            completed += target
        }
        val skipped = completed.size - restarted
        if (failures.isEmpty()) {
            val message = if (skipped == 0) tr("已重启选中的作用域应用", "已重启选中的作用域应用")
                else context.getString(R.string.restart_skipped, restarted, skipped)
            showToast(context, message)
        } else {
            val prefix = if (restarted > 0) {
                tr("已重启 %d 个应用，以下应用重启失败：", "已重启 %d 个应用，以下应用重启失败：").format(restarted) + "\n\n"
            } else ""
            showFailure(prefix + failures.joinToString("\n"), partial = restarted > 0)
        }
    }

    private fun stopProcesses(target: ScopeApplication, uid: Int, matches: List<RestartProcess>): CommandResult {
        // Only numeric IDs and the built-in package name enter the shell, never ps output as code.
        val pkg = target.packageName
        val stop = if (target == ScopeApplication.SECURITY_CENTER) {
            // The sidebar also uses services with independent process names.
            "am force-stop --user current $pkg || exit 1; echo stopped; break"
        } else {
            """
                kill -15 "${'$'}pid" || { [ ! -d "${'$'}dir" ] && continue; exit 1; }
                for attempt in 1 2 3 4 5 6 7 8 9 10; do
                    [ -d "${'$'}dir" ] || break
                    sleep 0.1
                done
                [ ! -d "${'$'}dir" ] || exit 1
                echo stopped
            """.trimIndent()
        }
        return runSu("""
            for pid in ${matches.joinToString(" ") { it.pid.toString() }}; do
                dir=/proc/${'$'}pid
                [ -d "${'$'}dir" ] || continue
                owner=
                while read -r field value rest; do
                    if [ "${'$'}field" = Uid: ]; then owner=${'$'}value; break; fi
                done < "${'$'}dir/status"
                [ -d "${'$'}dir" ] || continue
                [ -n "${'$'}owner" ] || exit 1
                [ "${'$'}owner" = "$uid" ] || continue
                name=${'$'}(tr '\000' '\n' < "${'$'}dir/cmdline" | head -n 1)
                [ -d "${'$'}dir" ] || continue
                [ -n "${'$'}name" ] || exit 1
                case "${'$'}name" in
                    '$pkg'|'$pkg:'*) $stop ;;
                esac
            done
            exit 0
        """.trimIndent())
    }

    private fun restartFailureReason(result: CommandResult): String {
        val output = result.output.lowercase()
        return when {
            "permission denied" in output || "operation not permitted" in output ->
                tr("没有结束进程的权限", "没有结束进程的权限")
            "not found" in output -> tr("结束进程命令不可用", "结束进程命令不可用")
            result.errorMessage != null -> tr("执行命令失败：%s", "执行命令失败：%s").format(result.errorMessage)
            else -> tr("结束进程失败（退出码 %d）", "结束进程失败（退出码 %d）").format(result.exitCode)
        }
    }

    private fun runSu(command: String): CommandResult = runCatching {
        val result = ModuleRoot.run(command, 1024 * 1024)
        check(!result.truncated)
        CommandResult(result.code, result.output, null)
    }.getOrElse { error -> CommandResult(-1, "", error.message ?: error.javaClass.simpleName) }

    private fun showToast(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    private data class CommandResult(
        val exitCode: Int,
        val output: String,
        val errorMessage: String?,
    )
}

enum class ScopeApplication(val title: String, val packageName: String) {
    SYSTEM_UI("\u7cfb\u7edf\u754c\u9762", "com.android.systemui"),
    WALLPAPER("\u58c1\u7eb8", "com.miui.miwallpaper"),
    AOD("\u606f\u5c4f\u4e0e\u9501\u5c4f\u7f16\u8f91", "com.miui.aod"),
    SUBSCREEN_CENTER("\u80cc\u5c4f", "com.xiaomi.subscreencenter"),
    THEME_MANAGER("\u4e3b\u9898\u58c1\u7eb8", "com.android.thememanager"),
    PERSONAL_ASSISTANT("\u667a\u80fd\u52a9\u7406", "com.miui.personalassistant"),
    GALLERY("\u76f8\u518c", "com.miui.gallery"),
    CAMERA("\u76f8\u673a", "com.android.camera"),
    MEDIA_EDITOR("\u5c0f\u7c73\u76f8\u518c-\u7f16\u8f91", "com.miui.mediaeditor"),
    SUPER_XIAOAI("超级小爱", "com.miui.voiceassist"),
    SUPER_XIAOAI_IME("\u8d85\u7ea7\u5c0f\u7231\u8f93\u5165\u6cd5", "com.xiaomi.type"),
    SETTINGS("\u8bbe\u7f6e", "com.android.settings"),
    SYSTEM_UPDATE("\u7cfb\u7edf\u66f4\u65b0", "com.android.updater"),
    XIAOMI_WALLET("小米钱包", "com.mipay.wallet"),
    MI_SMART_CARD("小米智能卡", MI_SMART_CARD_PACKAGE),
    XIAOMI_HEALTH("小米运动健康", "com.mi.health"),
    CONTACTS_DIALER("拨号与通话", "com.android.contacts"),
    SECURITY_CENTER("安全服务", "com.miui.securitycenter"),
    PORTAL("传送门", "com.miui.contentextension"),
    SOUND_EFFECT("音质音效", "com.miui.misound"),
    SYSTEM_HELPER("系统助手", "com.mobiletools.systemhelper"),
    GUARD_PROVIDER("系统安全组件", "com.miui.guardprovider"),
    SYSTEM_UI_PLUGIN("系统界面插件", "miui.systemui.plugin"),
    GALLERY_PLUGIN("相册插件", "com.hyper.gallery.plugin"),
    PHRASE("常用语", "com.miui.phrase"),
    MI_HOME("米家", "com.xiaomi.smarthome"),
}

internal data class RestartProcess(val pid: Int, val uid: Int, val name: String) {
    fun belongsTo(pkg: String, packageUid: Int) = uid == packageUid && name.substringBefore(':') == pkg
}

internal fun parseRestartProcesses(output: String): List<RestartProcess> {
    val columns = Regex("""\s+""")
    return output.lineSequence().mapNotNull { line ->
        val parts = line.trim().split(columns, limit = 3)
        if (parts.size != 3) return@mapNotNull null
        val pid = parts[0].toIntOrNull()?.takeIf { it > 1 } ?: return@mapNotNull null
        val uid = parts[1].toIntOrNull() ?: return@mapNotNull null
        RestartProcess(pid, uid, parts[2])
    }.toList()
}

internal data class RestartSelection(
    val manual: Set<ScopeApplication> = emptySet(),
    val automatic: Set<ScopeApplication> = emptySet(),
) {
    val selected = manual + automatic

    fun recommend(targets: Set<ScopeApplication>) = copy(automatic = targets)
    fun include(targets: Set<ScopeApplication>) = copy(manual = manual + targets)
    fun remove(targets: Set<ScopeApplication>) = RestartSelection(manual - targets, automatic - targets)
    fun toggle(target: ScopeApplication) = if (target in selected) remove(setOf(target)) else include(setOf(target))
}
