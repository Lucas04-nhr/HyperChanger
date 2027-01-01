// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.libxposed.service.XposedService
import io.github.local.esimh4ui.ThemeConfig
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController

internal const val UI_PREFS = "ui_prefs"
internal const val NIGHT_MODE = "night_mode"
internal const val DYNAMIC_COLOR = "dynamic_color_MIUIX"
internal const val LEGACY_THEME_MODE = "theme_mode"
internal const val KEY_APP_MONET_ENABLED = "app_theme_monet_enabled"
internal const val KEY_APP_COLOR_THEME = "app_theme_color_theme"
internal const val KEY_APP_CUSTOM_COLOR = "app_theme_custom_color"
internal const val APP_COLOR_SYSTEM = "system"
internal const val APP_COLOR_CUSTOM = "custom"
internal const val APP_COLOR_MONO = "mono"
private const val DEFAULT_APP_CUSTOM_COLOR = 0xFF6376B5.toInt()

internal data class AppColorPreset(val id: String, val labelKey: String, val name: String, val seed: Int)

// Each seed generates a complete Miuix tonal palette for both light and dark modes.
internal val appColorPresets = listOf(
    AppColorPreset("mist_blue", "theme_mist_blue", "雾岚蓝", 0xFF557FA8.toInt()),
    AppColorPreset("jade", "theme_jade", "青玉", 0xFF448575.toInt()),
    AppColorPreset("moss", "theme_moss", "苔庭绿", 0xFF71854C.toInt()),
    AppColorPreset("amber", "theme_amber", "暖琥珀", 0xFFB0833D.toInt()),
    AppColorPreset("apricot", "theme_apricot", "杏霞", 0xFFC17C5B.toInt()),
    AppColorPreset("rose", "theme_rose", "玫瑰砂", 0xFFAD6E85.toInt()),
    AppColorPreset("wisteria", "theme_wisteria", "藤烟紫", 0xFF8973B0.toInt()),
    AppColorPreset("indigo", "theme_indigo", "暮靛", 0xFF6376B5.toInt()),
    AppColorPreset("slate", "theme_slate", "岩雾", 0xFF73858A.toInt()),
    AppColorPreset("mono", "theme_mono", "黑白极简", 0xFF777777.toInt()),
)

internal data class AppThemeSettings(
    val colorTheme: String = APP_COLOR_SYSTEM,
    val customColor: Int = DEFAULT_APP_CUSTOM_COLOR,
) {
    fun normalized() = copy(
        colorTheme = colorTheme.takeIf { it == APP_COLOR_SYSTEM || it == APP_COLOR_CUSTOM || appColorPresets.any { preset -> preset.id == it } }
            ?: APP_COLOR_SYSTEM,
        customColor = customColor or 0xFF000000.toInt(),
    )

    fun seedColor(previewColor: Int?): Int? = when (colorTheme) {
        APP_COLOR_CUSTOM -> previewColor ?: customColor
        else -> appColorPresets.firstOrNull { it.id == colorTheme }?.seed
    }
}

internal fun readAppThemeSettings(p: SharedPreferences) = AppThemeSettings(
    colorTheme = p.getString(KEY_APP_COLOR_THEME, APP_COLOR_SYSTEM) ?: APP_COLOR_SYSTEM,
    customColor = p.getInt(KEY_APP_CUSTOM_COLOR, DEFAULT_APP_CUSTOM_COLOR),
).normalized()

internal object AppThemePreferences {
    fun write(p: SharedPreferences, value: AppThemeSettings) {
        val normalized = value.normalized()
        p.edit()
            .putString(KEY_APP_COLOR_THEME, normalized.colorTheme)
            .putInt(KEY_APP_CUSTOM_COLOR, normalized.customColor)
            .apply()
    }

    fun sync(local: SharedPreferences, remote: SharedPreferences): AppThemeSettings {
        val localValue = readAppThemeSettings(local)
        val remoteValue = readAppThemeSettings(remote)
        return AppThemeSettings(
            colorTheme = if (remote.contains(KEY_APP_COLOR_THEME)) remoteValue.colorTheme else localValue.colorTheme,
            customColor = if (remote.contains(KEY_APP_CUSTOM_COLOR)) remoteValue.customColor else localValue.customColor,
        ).normalized().also { write(local, it); write(remote, it) }
    }
}

/** App appearance stays separate from HookSettings and its serialization. */
internal class AppThemeSettingsStore(context: Context) {
    private val local = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)
    val monetPalette = AppMonetPaletteSettingsStore(context)
    val monetColorSpec = AppMonetColorSpecSettingsStore(context)
    val monetNotice = AppMonetNoticeSettingsStore(context)
    var settings by mutableStateOf(readAppThemeSettings(local)); private set
    // Dialog previews are transient; cancel and page disposal restore the saved color.
    var previewColor by mutableStateOf<Int?>(null)

    fun observe(): () -> Unit {
        val disposePalette = monetPalette.observe()
        val disposeColorSpec = monetColorSpec.observe()
        val disposeNotice = monetNotice.observe()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in setOf(KEY_APP_COLOR_THEME, KEY_APP_CUSTOM_COLOR)) {
                settings = readAppThemeSettings(local)
            }
        }
        local.registerOnSharedPreferenceChangeListener(listener)
        settings = readAppThemeSettings(local)
        return {
            local.unregisterOnSharedPreferenceChangeListener(listener)
            disposePalette()
            disposeColorSpec()
            disposeNotice()
        }
    }

    fun syncRemote(service: XposedService) {
        settings = AppThemePreferences.sync(local, service.getRemotePreferences(REMOTE_PREFERENCE_GROUP))
        // Read the legacy combined id before palette synchronization normalizes it.
        monetColorSpec.syncRemote(service)
        monetPalette.syncRemote(service)
        monetNotice.syncRemote(service)
    }

    fun update(service: XposedService?, value: AppThemeSettings) {
        val normalized = value.normalized()
        AppThemePreferences.write(local, normalized)
        settings = normalized
        service?.getRemotePreferences(REMOTE_PREFERENCE_GROUP)?.let { AppThemePreferences.write(it, normalized) }
    }
}

internal fun nightModeFor(mode: String?): Int = when (mode) {
    "light" -> ThemeConfig.NIGHT_LIGHT
    "dark" -> ThemeConfig.NIGHT_DARK
    else -> ThemeConfig.NIGHT_FOLLOW_SYSTEM
}

internal fun migratedTheme(current: Map<String, *>, legacy: Map<String, *>): Map<String, Any> = buildMap {
    if (NIGHT_MODE !in current) put(NIGHT_MODE, nightModeFor(legacy[LEGACY_THEME_MODE] as? String))
    if (DYNAMIC_COLOR !in current) put(DYNAMIC_COLOR, legacy[KEY_APP_MONET_ENABLED] as? Boolean ?: false)
}

internal const val BAR_FLOATING = "bar_floating"
internal const val LIQUID_GLASS = "liquid_glass"
internal const val PREDICTIVE_BACK = "predictive_back"

internal fun migratedNavigation(current: Map<String, *>, legacy: Map<String, *>): Map<String, Any> = buildMap {
    val style = legacy["navigation_style"] as? String
    if (BAR_FLOATING !in current) put(BAR_FLOATING, style in setOf("hyper_os_floating", "miuix_floating", "harmony_os_floating", "liquid_glass"))
    if (LIQUID_GLASS !in current) put(LIQUID_GLASS, style == "liquid_glass")
    if (PREDICTIVE_BACK !in current) put(PREDICTIVE_BACK,
        if (legacy["predictive_back_enabled"] == false) ThemeConfig.BACK_NONE else ThemeConfig.BACK_AOSP)
}

internal fun initializeAppTheme(context: Context) {
    val prefs = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
    if (listOf(NIGHT_MODE, DYNAMIC_COLOR, BAR_FLOATING, LIQUID_GLASS, PREDICTIVE_BACK).any { !prefs.contains(it) }) {
        val legacy = context.getSharedPreferences(REMOTE_PREFERENCE_GROUP, Context.MODE_PRIVATE)
        val missing = migratedTheme(prefs.all, legacy.all) + migratedNavigation(prefs.all, legacy.all)
        val editor = prefs.edit()
        (missing[NIGHT_MODE] as? Int)?.let { editor.putInt(NIGHT_MODE, it) }
        (missing[DYNAMIC_COLOR] as? Boolean)?.let { editor.putBoolean(DYNAMIC_COLOR, it) }
        (missing[BAR_FLOATING] as? Boolean)?.let { editor.putBoolean(BAR_FLOATING, it) }
        (missing[LIQUID_GLASS] as? Boolean)?.let { editor.putBoolean(LIQUID_GLASS, it) }
        (missing[PREDICTIVE_BACK] as? Int)?.let { editor.putInt(PREDICTIVE_BACK, it) }
        editor.apply()
    }
    ThemeConfig.load(context)
    ThemeConfig.applyNightMode(context)
}

// ThemeConfig fields are not Compose state. Observe changes without storing a second preference value.
internal object AppTheme {
    var revision by mutableStateOf(0)
        private set
    val mode: String get() {
        revision
        return when (ThemeConfig.nightMode) {
            ThemeConfig.NIGHT_LIGHT -> "light"
            ThemeConfig.NIGHT_DARK -> "dark"
            else -> "system"
        }
    }
    val dynamic: Boolean get() {
        revision
        return ThemeConfig.dynamicColor
    }

    fun update(context: Context, night: Int? = null, dynamic: Boolean? = null,
               floating: Boolean? = null, liquid: Boolean? = null, back: Int? = null) {
        if (floating != null && floating != ThemeConfig.barFloating) ThemeConfig.setBarFloating(context, floating)
        if (liquid != null && liquid != ThemeConfig.liquidGlass) ThemeConfig.setLiquidGlass(context, liquid)
        if (back != null && back in 0..4 && back != ThemeConfig.predictiveBack) ThemeConfig.setPredictiveBack(context, back)
        if (night != null && night in 0..2 && night != ThemeConfig.nightMode) ThemeConfig.setNightMode(context, night)
        if (dynamic != null && dynamic != ThemeConfig.dynamicColor) ThemeConfig.setDynamicColor(context, dynamic)
        revision = ThemeConfig.version()
    }
}

@Composable
internal fun appThemeController(appThemeStore: AppThemeSettingsStore): ThemeController {
    val context = LocalContext.current
    val mode = AppTheme.mode
    val dynamic = AppTheme.dynamic
    val appThemeSettings = appThemeStore.settings
    val appMonetPalette = appThemeStore.monetPalette.effectivePalette(appThemeSettings.colorTheme)
    val appMonetColorSpec = appThemeStore.monetColorSpec.effectiveSpec
    val appThemeSeed = appThemeSettings.seedColor(appThemeStore.previewColor)
        // Miuix ignores palette/spec when keyColor is null; explicit choices use the system accent.
        ?: if (appThemeStore.monetPalette.selection != null || appThemeStore.monetColorSpec.selection != null) {
            context.getColor(android.R.color.system_accent1_500)
        } else null
    return remember(mode, dynamic, appThemeSettings, appThemeSeed, appMonetPalette, appMonetColorSpec) {
        val standardMode = when (mode) {
            "light" -> ColorSchemeMode.Light
            "dark" -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.System
        }
        val monetMode = when (mode) {
            "light" -> ColorSchemeMode.MonetLight
            "dark" -> ColorSchemeMode.MonetDark
            else -> ColorSchemeMode.MonetSystem
        }
        ThemeController(
            colorSchemeMode = if (dynamic) monetMode else standardMode,
            keyColor = appThemeSeed?.let { Color(it) },
            paletteStyle = appMonetPalette.style,
            colorSpec = appMonetColorSpec.spec,
        )
    }
}
