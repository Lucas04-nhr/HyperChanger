// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.Intent
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import io.github.libxposed.service.XposedService
import io.github.local.esimh4ui.BannerTag
import io.github.local.esimh4ui.MiuixInfoLine
import io.github.local.esimh4ui.MiuixStatusCard
import io.github.local.esimh4ui.StatusMode
import io.github.local.esimh4ui.ThemeConfig
import io.github.local.esimh4ui.UiKit
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun rememberModuleStatus(service: XposedService?, active: Boolean): ModuleStatus? {
    val context = LocalContext.current.applicationContext
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var status by remember(service) { mutableStateOf<ModuleStatus?>(null) }
    LaunchedEffect(service, active, lifecycle) {
        if (active && lifecycle == Lifecycle.State.RESUMED && service != null) {
            status = withContext(Dispatchers.IO) { ModuleStatus.read(context) }
        }
    }
    return status
}

@Composable
internal fun ServiceCard(status: ModuleStatus?, connected: Boolean, enabled: Boolean, active: Boolean) {
    val context = LocalActivity.current ?: LocalContext.current
    val palette = remember(context, MiuixTheme.colorScheme, ThemeConfig.dynamicColor) { UiKit.Palette.resolve(context) }
    val scope = rememberCoroutineScope()
    val taps = remember { HiddenEntryGesture() }
    var pending by remember { mutableStateOf<Job?>(null) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val interactive = active && lifecycle == Lifecycle.State.RESUMED
    DisposableEffect(interactive) {
        onDispose {
            pending?.cancel()
            taps.reset()
        }
    }
    val staleCount = status?.restartTargets?.size ?: 0
    val mode = when {
        !connected -> StatusMode.ERROR
        status == null -> StatusMode.LOADING
        staleCount > 0 -> StatusMode.WARNING
        status.failed.isNotEmpty() -> StatusMode.WARNING
        else -> StatusMode.OK
    }
    val module = stringResource(if (enabled) R.string.home_module_on else R.string.home_module_off)
    val info = status?.info
    MiuixStatusCard(
        palette = palette,
        mode = mode,
        title = when (mode) {
            StatusMode.ERROR -> tr("framework_disconnected_title", "未连接")
            StatusMode.LOADING -> stringResource(R.string.info_reading)
            StatusMode.WARNING -> stringResource(R.string.home_partial)
            StatusMode.OK -> tr("framework_connected_title", "已连接")
        },
        tags = listOfNotNull(
            info?.name?.let { BannerTag(it, true) },
            info?.api?.let { BannerTag("API $it", false) },
            BannerTag(module, false),
        ),
        text = when (mode) {
            StatusMode.ERROR -> "$module · v${BuildConfig.VERSION_NAME}"
            StatusMode.WARNING -> if (staleCount > 0) stringResource(R.string.home_stale, staleCount)
                else stringResource(R.string.hooks_failed)
            else -> listOfNotNull("v${BuildConfig.VERSION_NAME}", status?.scopeCount?.let {
                stringResource(R.string.home_scope_count, it)
            }).joinToString(" · ")
        },
        onClick = {
            if (interactive) {
                pending?.cancel()
                if (taps.tap(context, R.string.troubleshoot_taps_remaining, R.string.troubleshoot_opened)) {
                    context.startActivity(Intent(context, TroubleshootActivity::class.java))
                } else if (taps.isFirstTap) {
                    pending = scope.launch {
                        delay(400)
                        taps.reset()
                        openHookFrameworkManager(context)
                    }
                }
            }
        },
        contentInset = false,
    )
}

// Query the su client only. The home page must not request root or run a privileged shell.
private fun kernelSuVersion(): String? = runCatching {
    val process = ProcessBuilder("su", "-v").redirectErrorStream(true).start()
    process.outputStream.close()
    try {
        if (!process.waitFor(2, TimeUnit.SECONDS) || process.exitValue() != 0) return@runCatching null
        val version = process.inputStream.bufferedReader().use { it.readLine() } ?: return@runCatching null
        version.takeIf { it.contains("KernelSU", ignoreCase = true) }?.removeSuffix(":KernelSU")?.take(64)
    } finally {
        process.destroy()
    }
}.getOrNull()

@Composable
internal fun HomeDeviceInfo(status: ModuleStatus?, connected: Boolean) {
    val reading = stringResource(R.string.info_reading)
    val missing = stringResource(R.string.home_not_detected)
    val ksu by produceState(reading, missing) {
        value = withContext(Dispatchers.IO) { kernelSuVersion() ?: missing }
    }
    val device = remember { OsCompatibility.systemProperty("ro.product.marketname").ifBlank { Build.MODEL } }
    val build = remember { OsCompatibility.systemProperty("ro.mi.os.version.incremental").ifBlank { Build.DISPLAY } }
    Group(stringResource(R.string.section_device)) {
        MiuixInfoLine(stringResource(R.string.info_device), "$device (${Build.DEVICE})")
        MiuixInfoLine(stringResource(R.string.info_build), build)
        MiuixInfoLine(stringResource(R.string.info_android), stringResource(R.string.info_android_value, Build.VERSION.RELEASE, Build.VERSION.SDK_INT))
        MiuixInfoLine(stringResource(R.string.info_module), "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        MiuixInfoLine(tr("safetyKernelVersion", "内核版本"), System.getProperty("os.version") ?: missing)
        MiuixInfoLine("KernelSU", ksu)
        MiuixInfoLine(stringResource(R.string.info_framework), when {
            !connected -> tr("framework_disconnected_title", "未连接")
            status == null -> reading
            else -> status.framework ?: missing
        })
    }
}
