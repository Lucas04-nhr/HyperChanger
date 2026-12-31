package top.lucas04.hyperchanger.liquidglass

import android.content.SharedPreferences

/** Settings that belong to one hooked app. */
object ScopedSettings {
    const val KEY_REMOVE_WATCH_FACE_TRIAL_LIMIT = "remove_watch_face_trial_limit"

    @JvmStatic
    fun key(packageName: String, setting: String): String = "scope.$packageName.$setting"

    @JvmStatic
    fun getBoolean(preferences: SharedPreferences?, packageName: String, setting: String, defaultValue: Boolean): Boolean {
        if (preferences == null) return defaultValue
        val scopedKey = key(packageName, setting)
        return if (preferences.contains(scopedKey)) preferences.getBoolean(scopedKey, defaultValue)
        else defaultValue
    }
}
