// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.Context
import io.github.libxposed.service.XposedService

/** Lets every app post focus notifications and use the island, without a signature check. */
internal const val KEY_UNLOCK_ALL_FOCUS = "unlock_all_focus"

internal class FocusIslandSettingsStore(context: Context) {
    private val local = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)

    val unlockAll: Boolean get() = local.getBoolean(KEY_UNLOCK_ALL_FOCUS, false)

    fun setUnlockAll(service: XposedService?, value: Boolean) {
        local.edit().putBoolean(KEY_UNLOCK_ALL_FOCUS, value).apply()
        service?.let(::syncRemote)
    }

    fun syncRemote(service: XposedService) {
        service.getRemotePreferences(REMOTE_PREFERENCE_GROUP).edit()
            .putBoolean(KEY_UNLOCK_ALL_FOCUS, unlockAll)
            .apply()
    }
}
