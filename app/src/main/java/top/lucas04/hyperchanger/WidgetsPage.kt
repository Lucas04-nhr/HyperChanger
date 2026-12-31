// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.lucas04.hyperchanger.SeamlessCard as Card
import top.lucas04.hyperchanger.InterfaceSwitchPreference as SwitchPreference

@Composable
internal fun WidgetsPage(back: () -> Unit) {
    val context = LocalContext.current
    val service by HookApplication.service.collectAsStateWithLifecycle()
    val store = remember(context, service) { WidgetSettingsStore(context) }
    var settings by remember(store) { mutableStateOf(store.read()) }
    val local = remember(context) {
        context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, android.content.Context.MODE_PRIVATE)
    }
    var mihomeGlass by remember { mutableStateOf(local.getBoolean(KEY_WIDGET_MIHOME_GLASS, true)) }
    LaunchedEffect(service) {
        val remote = service?.getRemotePreferences(REMOTE_PREFERENCE_GROUP)
        if (remote != null && remote.contains(KEY_WIDGET_MIHOME_GLASS)) {
            mihomeGlass = remote.getBoolean(KEY_WIDGET_MIHOME_GLASS, true)
            local.edit().putBoolean(KEY_WIDGET_MIHOME_GLASS, mihomeGlass).apply()
        }
    }
    fun update(transform: (WidgetSettings) -> WidgetSettings) {
        store.update(service, transform)
        settings = store.read()
    }
    AppPage(tr("小部件", "小部件"), back,
        restartScopes = setOf(ScopeApplication.PERSONAL_ASSISTANT),
        restartEnabled = service != null,
    ) { padding, scroll ->
        AppList(padding, scroll, 28) {
            item {
                Card(Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
                    SwitchPreference(
                        title = tr("显示本地安卓小部件", "显示本地安卓小部件"),
                        checked = settings.showLocalWidgets,
                        onCheckedChange = { value -> update { it.copy(showLocalWidgets = value) } },
                    )
                    SwitchPreference(
                        title = tr("解锁安卓小部件柔光玻璃背景", "解锁安卓小部件柔光玻璃背景"),
                        summary = tr("仅调整负一屏小部件背景，不改变本地小部件的显示设置。", "仅调整负一屏小部件背景，不改变本地小部件的显示设置。"),
                        checked = settings.androidGlass,
                        onCheckedChange = { value -> update { it.copy(androidGlass = value) } },
                    )
                    SwitchPreference(
                        title = tr("米家环境卡玻璃去黑底", "米家环境卡玻璃去黑底"),
                        summary = tr("让旧版米家环境组件透出柔光玻璃背景，同时启用上方安卓小部件柔光玻璃", "让旧版米家环境组件透出柔光玻璃背景，同时启用上方安卓小部件柔光玻璃"),
                        checked = mihomeGlass,
                        onCheckedChange = { value ->
                            mihomeGlass = value
                            local.edit().putBoolean(KEY_WIDGET_MIHOME_GLASS, value).apply()
                            service?.getRemotePreferences(REMOTE_PREFERENCE_GROUP)
                                ?.edit()?.putBoolean(KEY_WIDGET_MIHOME_GLASS, value)?.apply()
                            if (value) update { it.copy(androidGlass = true) }
                        },
                    )
                }
            }
        }
    }
}
