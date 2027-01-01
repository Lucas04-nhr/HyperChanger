// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.local.esimh4ui.ThemeConfig
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController

internal const val UI_PREFS = "ui_prefs"
internal const val NIGHT_MODE = "night_mode"
internal const val DYNAMIC_COLOR = "dynamic_color_MIUIX"
internal const val LEGACY_THEME_MODE = "theme_mode"
internal const val KEY_APP_MONET_ENABLED = "app_theme_monet_enabled"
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

internal val themeDefaults: Map<String, Any> = mapOf(
    NIGHT_MODE to ThemeConfig.NIGHT_FOLLOW_SYSTEM, DYNAMIC_COLOR to false,
    "miuix_version" to 4, "amoled_background" to false, "show_texture" to false,
    "bar_glass" to true, "progressive_blur" to true, BAR_FLOATING to false, LIQUID_GLASS to false,
    PREDICTIVE_BACK to ThemeConfig.BACK_AOSP, "back_exit_direction" to 0,
    "bg_blur" to 0, "bg_dim" to 20, "card_alpha" to 85,
)

internal fun themeValues(input: Map<String, *>): Map<String, Any> = buildMap {
    for ((key, default) in themeDefaults) {
        val value = input[key] ?: continue
        if (default is Boolean && value is Boolean) put(key, value)
        if (default is Int && value is Int) {
            val range = when (key) {
                "miuix_version" -> 2..4
                PREDICTIVE_BACK -> 0..4
                "bg_blur" -> 0..25
                "bg_dim" -> 0..80
                "card_alpha" -> 40..100
                else -> 0..2
            }
            if (value in range) put(key, value)
        }
    }
}

internal object AppTheme {
    var revision by mutableStateOf(0)
        private set
    val dynamic: Boolean get() {
        revision
        return ThemeConfig.dynamicColor
    }

    fun refresh() { revision = ThemeConfig.version() }

    fun apply(context: Context, values: Map<String, *>) {
        for ((key, value) in themeValues(values)) {
            when (key) {
                NIGHT_MODE -> ThemeConfig.setNightMode(context, value as Int)
                DYNAMIC_COLOR -> ThemeConfig.setDynamicColor(context, value as Boolean)
                "miuix_version" -> ThemeConfig.setMiuixVersion(context, value as Int)
                "amoled_background" -> ThemeConfig.setAmoledBackground(context, value as Boolean)
                "show_texture" -> ThemeConfig.setShowTexture(context, value as Boolean)
                "bar_glass" -> ThemeConfig.setBarGlass(context, value as Boolean)
                "progressive_blur" -> ThemeConfig.setProgressiveBlur(context, value as Boolean)
                BAR_FLOATING -> ThemeConfig.setBarFloating(context, value as Boolean)
                LIQUID_GLASS -> ThemeConfig.setLiquidGlass(context, value as Boolean)
                PREDICTIVE_BACK -> ThemeConfig.setPredictiveBack(context, value as Int)
                "back_exit_direction" -> ThemeConfig.setBackExitDirection(context, value as Int)
                "bg_blur" -> ThemeConfig.setBgBlur(context, value as Int)
                "bg_dim" -> ThemeConfig.setBgDim(context, value as Int)
                "card_alpha" -> ThemeConfig.setCardAlpha(context, value as Int)
            }
        }
        refresh()
    }
}

@Composable
internal fun appThemeController(): ThemeController {
    val dynamic = AppTheme.dynamic
    return remember(dynamic, AppTheme.revision) {
        ThemeController(if (dynamic) ColorSchemeMode.MonetSystem else ColorSchemeMode.System)
    }
}
