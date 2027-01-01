// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.preference.*
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class ModuleSafetyState(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val store = ModuleSafetySettingsStore(context)
    var settings by mutableStateOf(store.settings)
        private set
    var busy by mutableStateOf(false)
        private set
    var nativeFailed by mutableStateOf(false)
        private set

    fun refresh(prefs: SharedPreferences) {
        settings = readModuleSafety(prefs)
    }

    fun update(change: (ModuleSafetySettings) -> ModuleSafetySettings) {
        if (busy) return
        val service = HookApplication.service.value
        val result = runCatching { store.update(service, change) }
        settings = store.settings
        if (service != null) HookApplication.safetySyncFailed.value = result.isFailure
        busy = true
        scope.launch {
            try {
                nativeFailed = !withContext(Dispatchers.IO) {
                    runCatching { ModuleLogRepository(context).cleanup() }
                    runCatching {
                        stageGalleryNativeConfig(context, GalleryPhotoHookSettingsStore(context).settings)
                    }.getOrDefault(false)
                }
            } finally {
                busy = false
            }
        }
    }
}

@Composable
internal fun rememberModuleSafetyState(): ModuleSafetyState {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val state = remember(context, scope) { ModuleSafetyState(context, scope) }
    // Consent reconciliation and preset imports can change the local store outside this screen.
    DisposableEffect(state) {
        val prefs = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                null, KEY_MODULE_ENABLED, KEY_SYSTEM_UI_SAFE, KEY_PARTIAL_SAFE, KEY_SAFE_SECTIONS,
                KEY_LOG_ENABLED, KEY_LOG_DETAIL, KEY_LOG_RETENTION -> state.refresh(prefs)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        state.refresh(prefs)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

@Composable
internal fun ModuleMasterCard(state: ModuleSafetyState) {
    Card(Modifier.fillMaxWidth()) {
        SwitchPreference(
            title = tr("safetyMaster", "模块总开关"),
            summary = tr("safetyMasterHint", "关闭以后禁用所有 Hook，至少软重启设备以生效"),
            startAction = { Icon(rememberSymbolPainter(MiuixIcons.Symbol.Power), null, Modifier.size(24.dp)) },
            checked = state.settings.enabled,
            enabled = !state.busy,
            onCheckedChange = { value -> state.update { it.copy(enabled = value) } },
        )
        SafetySyncFeedback(state, !state.busy)
    }
}

@Composable
private fun SafetySyncFeedback(state: ModuleSafetyState, enabled: Boolean) {
    val syncFailed by HookApplication.safetySyncFailed.collectAsStateWithLifecycle()
    if (syncFailed) {
        SafetyNote(tr("safetySyncFailed", "设置已保存到本地，但框架同步失败。请恢复框架连接后重试。"))
    }
    if (state.nativeFailed) {
        SafetyNote(tr("safetyNativeFailed", "设置已保存，但相册配置同步失败。请检查 Root 权限后重试。"))
    }
    if (syncFailed || state.nativeFailed) {
        ArrowPreference(
            tr("safetyRetrySync", "重试同步"),
            enabled = enabled,
            onClick = { state.update { it } },
        )
    }
}

@Composable
internal fun HomeModuleSafety(state: ModuleSafetyState) {
    Card(Modifier.fillMaxWidth()) {
        if (state.settings.systemUiSafe) SafetyNote(tr("safetySystemUi", "系统界面安全模式"))
        if (state.settings.partialSafe) {
            SafetyNote(tr("safetyPartial", "部分安全模式") + ": " +
                state.settings.sections.joinToString(", ") { safetySectionTitle(it) })
        }
    }
}

@Composable
internal fun ModuleSafetyPage(
    state: ModuleSafetyState,
    openLogs: () -> Unit,
    back: () -> Unit,
) {
    val context = LocalContext.current
    val service by HookApplication.service.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val settings = state.settings
    var sectionsDialog by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    val busy = state.busy || clearing
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val exporter = rememberModuleLogExporter()

    AppPage(tr("moduleSafety", "模块安全"), back) { padding, scroll ->
        AppList(padding, scroll) {
            item {
                Group(tr("safetySwitches", "模块选项")) {
                    SafetySyncFeedback(state, !busy)
                    SwitchPreference(
                        title = tr("safetySystemUi", "系统界面安全模式"),
                        summary = tr("safetySystemUiHint", "禁用对系统界面的 Hook，重启后生效"),
                        checked = settings.systemUiSafe,
                        enabled = !busy,
                        onCheckedChange = { value -> state.update { it.copy(systemUiSafe = value) } }
                    )
                    SwitchPreference(
                        title = tr("safetyPartial", "部分安全模式"),
                        summary = tr("safetyPartialHint", "停用某个部分的模块功能，重启后生效"),
                        checked = settings.partialSafe,
                        enabled = !busy,
                        onCheckedChange = { value ->
                            if (value) sectionsDialog = true else state.update { it.copy(partialSafe = false) }
                        }
                    )
                    if (settings.partialSafe) {
                        ArrowPreference(
                            tr("safetyChooseSections", "选择停用部分"),
                            summary = settings.sections.joinToString("、") { safetySectionTitle(it) },
                            enabled = !busy,
                            onClick = { sectionsDialog = true }
                        )
                    }
                    ModuleHotReloadPreferences(enabled = !busy)
                }
            }
            item {
                Group(tr("safetyLogging", "日志输出")) {
                    SwitchPreference(
                        title = tr("safetyLogging", "日志输出"),
                        checked = settings.logEnabled,
                        enabled = !busy,
                        onCheckedChange = { value -> state.update { it.copy(logEnabled = value) } }
                    )
                    OverlayDropdownPreference(
                        tr("safetyLogOutputLevel", "日志输出等级"),
                        listOf(tr("safetyLogNormal", "一般"), tr("safetyLogDetailed", "详细")),
                        if (settings.detailedLogs) 1 else 0,
                        enabled = !busy && settings.logEnabled,
                        onSelectedIndexChange = { value -> state.update { it.copy(detailedLogs = value == 1) } }
                    )
                    ArrowPreference(context.getString(R.string.row_status), onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        context.startActivity(android.content.Intent(context, SystemStatusActivity::class.java))
                    })
                    SharedViewArrowPreference(tr("safetyViewLogs", "查看日志"), onClick = openLogs)
                    ArrowPreference(
                        tr("safetyExportLogs", "导出日志"),
                        enabled = !exporter.busy,
                        onClick = { exporter.export(false) }
                    )
                    val days = listOf(3, 7, 14, 30, 120)
                    OverlayDropdownPreference(
                        tr("safetyRetention", "定时清理日志"),
                        days.map { tr("safetyDays", "%d 天").format(it) },
                        days.indexOf(settings.retentionDays),
                        enabled = !busy,
                        onSelectedIndexChange = { index -> state.update { it.copy(retentionDays = days[index]) } }
                    )
                    ArrowPreference(
                        tr("safetyClearAll", "立即清空日志"),
                        enabled = !busy,
                        onClick = { clearDialog = true }
                    )
                }
            }
            status?.let { value -> item { SafetyNote(value) } }
            exporter.status?.let { value -> item { SafetyNote(value) } }
            if (service == null) {
                item { SafetyNote(tr("safetyOffline", "框架未连接，设置将保存在本地并在连接后同步。")) }
            }
        }
    }

    if (sectionsDialog) {
        SafetySectionsDialog(settings.sections, { sectionsDialog = false }) { selected ->
            sectionsDialog = false
            state.update { it.copy(partialSafe = true, sections = selected) }
        }
    }

    if (clearDialog) {
        ModuleLogClearDialog({ clearDialog = false }) {
            clearDialog = false
            clearing = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { ModuleLogRepository(context).clear() }
                }
                status = if (result.isSuccess) {
                    tr("safetyLogsCleared", "日志已清空")
                } else {
                    tr("safetyLogsClearFailed", "无法清空日志，请重试")
                }
                clearing = false
            }
        }
    }
}

internal fun safetySectionTitle(section: SafetySection) = tr("safetySection${section.name}", section.title)

@Composable
private fun SafetySectionsDialog(
    initial: Set<SafetySection>,
    dismiss: () -> Unit,
    save: (Set<SafetySection>) -> Unit
) {
    var selected by remember { mutableStateOf(initial) }
    AppMochiSheet(show = true, onDismissRequest = dismiss) {
        AppMochiSheetHeader(
            title = tr("safetyPartial", "部分安全模式"),
            onClose = dismiss,
            onConfirm = { save(selected) },
            onSelectAll = { selected = SafetySection.entries.toSet() },
            confirmLabel = tr("保存", "保存"),
        )
        AppMochiSheetContent(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppSheetListCard {
                SafetySection.entries.forEach { section ->
                    MochiSheetListRow(
                        title = safetySectionTitle(section),
                        checked = section in selected,
                        onClick = {
                            selected = if (section in selected) selected - section else selected + section
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun SafetyNote(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
    )
}
