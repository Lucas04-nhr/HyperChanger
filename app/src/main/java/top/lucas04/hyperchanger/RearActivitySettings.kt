// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import android.content.SharedPreferences
import io.github.libxposed.service.XposedService

// The key keeps its original name so that the saved setting survives.
internal const val KEY_REAR_ALLOW_ALL_ACTIVITIES = "rear_mini_player_allow_all_activities"

/** Kept out of HookSettings and its serialization paths. */
internal class RearActivitySettingsStore(context: Context) {
    private val local = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)

    var allowAllActivities = local.isRearAllowAllActivities()
        private set

    fun syncRemote(service: XposedService) {
        val remote = service.getRemotePreferences(REMOTE_PREFERENCE_GROUP)
        // Offline edits, including explicit disable, take precedence over stale remote values.
        allowAllActivities = (if (local.contains(KEY_REAR_ALLOW_ALL_ACTIVITIES)) local else remote).isRearAllowAllActivities()
        local.writeRearAllowAllActivities(allowAllActivities)
        remote.writeRearAllowAllActivities(allowAllActivities)
    }

    fun updateAllowAllActivities(service: XposedService?, value: Boolean) {
        allowAllActivities = value
        local.writeRearAllowAllActivities(value)
        service?.getRemotePreferences(REMOTE_PREFERENCE_GROUP)?.writeRearAllowAllActivities(value)
    }
}

internal fun SharedPreferences.isRearAllowAllActivities() = getBoolean(KEY_REAR_ALLOW_ALL_ACTIVITIES, false)

private fun SharedPreferences.writeRearAllowAllActivities(value: Boolean) {
    edit().putBoolean(KEY_REAR_ALLOW_ALL_ACTIVITIES, value).apply()
}
