// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import android.content.SharedPreferences
import io.github.libxposed.service.XposedService

private const val HOME_GLASS_PREFIX = "home_full_glass_v1_"

internal data class HomeGlassSurfaceSettings(
    val useGlobal: Boolean = false,
    val glass: SoftGlassSettings = SoftGlassSettings().resetParameters(),
)

internal fun readHomeGlassSurface(p: SharedPreferences) = HomeGlassSurfaceSettings(
    useGlobal = p.getBoolean(HOME_GLASS_PREFIX + "use_global", false),
    glass = readSoftGlassSettings(p, HOME_GLASS_PREFIX),
)

internal fun SoftGlassSettings.homeNativeRecord(enabled: Boolean): HomeGlassNativeRecord {
    val glass = normalized()
    return HomeGlassNativeRecord(enabled, listOf(glass.refractionBlur) +
        softGlassParameters.map { glass.adjustments[it.key] ?: if (it.key == "darker") -100 else 0 })
}

internal fun resolveHomeGlassNativeSettings(p: SharedPreferences): HomeGlassNativeSettings {
    val selected = readHomeGlassSurface(p)
    val glass = (if (selected.useGlobal) readSoftGlassSettings(p) else selected.glass).normalized()
    // The surface's own gate controls activation, independently of SystemUI.
    // Keep the UI's absolute multiplier on the wire (100 = stock amount).
    // The native publisher converts it to a delta exactly once.
    return HomeGlassNativeSettings(glass.homeNativeRecord(p.getBoolean(KEY_HOME_MATERIAL_ENABLED, false)))
}

internal fun homeGlassFollowsGlobal(p: SharedPreferences): Boolean =
    p.getBoolean(KEY_HOME_MATERIAL_ENABLED, false) && readHomeGlassSurface(p).useGlobal

internal fun stageGlobalHomeGlass(context: Context) {
    val p = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)
    if (homeGlassFollowsGlobal(p) || shortcutMenuFollowsGlobal(p)) stageHomeRecentsNativeConfig(context, readHomeRecentsSettings(p))
}

internal class HomeGlassSettingsStore(private val local: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE))

    fun read() = readHomeGlassSurface(local)

    fun syncRemote(service: XposedService) = syncPreferences(service.getRemotePreferences(REMOTE_PREFERENCE_GROUP))

    internal fun syncPreferences(remote: SharedPreferences) {
        local.edit().apply {
            remote.all.forEach { (key, value) ->
                if (key.startsWith(HOME_GLASS_PREFIX) && !local.contains(key)) {
                    when (value) { is Boolean -> putBoolean(key, value); is Int -> putInt(key, value) }
                }
            }
        }.apply()
        write(local, read())
        write(remote, read())
    }

    fun update(service: XposedService?, transform: (HomeGlassSurfaceSettings) -> HomeGlassSurfaceSettings) {
        val value = transform(read()).let { it.copy(glass = it.glass.normalized()) }
        write(local, value)
        service?.getRemotePreferences(REMOTE_PREFERENCE_GROUP)?.let { write(it, value) }
    }

    private fun write(p: SharedPreferences, value: HomeGlassSurfaceSettings) {
        p.edit().apply {
            putBoolean(HOME_GLASS_PREFIX + "use_global", value.useGlobal)
            // Only glass controls belong to the launcher; View backdrop controls are excluded.
            putInt(HOME_GLASS_PREFIX + "refraction_blur", value.glass.refractionBlur)
            softGlassParameters.forEach {
                putInt(HOME_GLASS_PREFIX + if (it.key == "edge_feather") "edge_feather_inverse" else it.key,
                    value.glass.adjustments[it.key] ?: if (it.key == "darker") -100 else 0)
            }
        }.apply()
    }
}
