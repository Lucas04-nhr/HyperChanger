// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import top.lucas04.hyperchanger.InterfaceSwitchPreference as SwitchPreference

@Composable
internal fun PowerMenuPreference() {
    val context = LocalContext.current
    val service by HookApplication.service.collectAsState()
    val store = remember(context) { PowerMenuSettings.Store(context) }
    var enabled by remember { mutableStateOf(store.multiFunctionEnabled) }

    LaunchedEffect(service) {
        service?.let(store::syncRemote)
        enabled = store.multiFunctionEnabled
    }

    SwitchPreference(
        title = tr("power_menu_multi_function", "多功能菜单"),
        summary = tr(
            "power_menu_multi_function_desc",
            "在系统电源菜单原滑条左右各新增一条功能滑条：左侧上滑进入 Recovery、下滑进入 Fastboot；右侧上滑进入 Fastbootd、下滑进入 EDL。",
        ),
        checked = enabled,
        onCheckedChange = { checked ->
            store.update(service, checked)
            enabled = checked
        },
    )
}
