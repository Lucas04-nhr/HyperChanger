// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import android.content.SharedPreferences
import io.github.libxposed.service.XposedService

internal const val KEY_STATUS_BAR_ICON_SIZE_PERCENT = "status_bar_icon_size_percent"
internal const val STATUS_BAR_ICON_SIZE_PERCENT_DEFAULT = 0f
internal val STATUS_BAR_ICON_SIZE_PERCENT_RANGE = -100f..100f

internal data class StatusBarAdjustmentSettings(
    val iconSizePercent: Float = STATUS_BAR_ICON_SIZE_PERCENT_DEFAULT,
)

internal fun readStatusBarAdjustmentSettings(preferences: SharedPreferences) = StatusBarAdjustmentSettings(
    iconSizePercent = preferences.getFloat(
        KEY_STATUS_BAR_ICON_SIZE_PERCENT,
        STATUS_BAR_ICON_SIZE_PERCENT_DEFAULT,
    ).coerceIn(STATUS_BAR_ICON_SIZE_PERCENT_RANGE),
)

internal class StatusBarAdjustmentSettingsStore(context: Context) {
    private val local = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)
    var settings = readStatusBarAdjustmentSettings(local)
        private set

    fun syncRemote(service: XposedService) {
        val remote = service.getRemotePreferences(REMOTE_PREFERENCE_GROUP)
        settings = if (remote.contains(KEY_STATUS_BAR_ICON_SIZE_PERCENT))
            readStatusBarAdjustmentSettings(remote)
        else readStatusBarAdjustmentSettings(local)
        write(local)
        write(remote)
    }

    fun update(service: XposedService?, transform: (StatusBarAdjustmentSettings) -> StatusBarAdjustmentSettings) {
        settings = transform(readStatusBarAdjustmentSettings(local)).let {
            it.copy(
                iconSizePercent = it.iconSizePercent.coerceIn(STATUS_BAR_ICON_SIZE_PERCENT_RANGE),
            )
        }
        write(local)
        service?.getRemotePreferences(REMOTE_PREFERENCE_GROUP)?.let(::write)
    }

    private fun write(preferences: SharedPreferences) {
        preferences.edit()
            .putFloat(KEY_STATUS_BAR_ICON_SIZE_PERCENT, settings.iconSizePercent)
            .apply()
    }
}
