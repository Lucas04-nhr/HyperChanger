// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.SharedPreferences
import org.json.JSONObject
import top.lucas04.hyperchanger.liquidglass.ScopedSettings

internal const val LEGACY_STACKED_SIGNAL_IMPL = "os4100_stacked_signal_impl_v1"
internal const val KEY_CUSTOM_STACKED_SIGNAL_MIGRATED = "custom_stacked_signal_migrated"

// Before preset v3 a missing implementation meant the system style, not the custom renderer.
internal fun SharedPreferences.customStackedSignalEnabled(): Boolean =
    getBoolean(KEY_STACKED_MOBILE_SIGNAL_ENABLED, false) &&
        (getBoolean(KEY_CUSTOM_STACKED_SIGNAL_MIGRATED, false) || getInt(LEGACY_STACKED_SIGNAL_IMPL, 0) == 1)

internal fun SharedPreferences.Editor.putCustomStackedSignal(enabled: Boolean): SharedPreferences.Editor =
    remove(LEGACY_STACKED_SIGNAL_IMPL)
        .putBoolean(KEY_CUSTOM_STACKED_SIGNAL_MIGRATED, true)
        .putBoolean(KEY_STACKED_MOBILE_SIGNAL_ENABLED, enabled)

internal const val KEY_UNLOCK_XIAOMI_18_REAR_SCREEN_AI = "unlock_xiaomi_18_rear_screen_ai"
internal val rearScreenSwitch = MergedSwitch(KEY_UNLOCK_XIAOMI_18_REAR_SCREEN_AI, "remove_custom_rear_screen_restrictions")
internal val widgetCatalogSwitch = MergedSwitch(KEY_WIDGET_CATALOG, "widgets_v1_android_stack")

/** The local marker prevents a stale remote value from undoing an offline edit or preset import. */
internal class MergedSwitch(val key: String, val retired: String) {
    val migrated = "${key}_migrated"

    @Synchronized
    fun migrateLocal(local: SharedPreferences) {
        if (!local.contains(retired)) return
        val enabled = local.getBoolean(key, false) ||
            (!local.getBoolean(migrated, false) && local.getBoolean(retired, false))
        local.edit().putBoolean(key, enabled).remove(retired).apply()
    }

    @Synchronized
    fun sync(local: SharedPreferences, remote: SharedPreferences) {
        if (!local.getBoolean(migrated, false)) {
            val enabled = local.getBoolean(key, false) || local.getBoolean(retired, false) ||
                remote.getBoolean(key, false) || remote.getBoolean(retired, false)
            local.edit().putBoolean(key, enabled).remove(retired).putBoolean(migrated, true).apply()
        }
        remote.edit().putBoolean(key, local.getBoolean(key, false)).remove(retired).apply()
    }

    fun mergePreset(values: JSONObject) {
        val legacy = values.remove(retired) as? JSONObject
        val enabled = values.optJSONObject(key)?.optBoolean("value", false) == true ||
            legacy?.optBoolean("value", false) == true
        values.put(key, JSONObject().put("type", "boolean").put("value", enabled))
    }
}

internal const val LEGACY_CAMERA_MASTER = "master_enabled"
internal const val LEGACY_LEICA_UI = "leica_ui"
internal val retiredCameraKeys = setOf(
    LEGACY_CAMERA_MASTER, LEGACY_LEICA_UI, "preserve_native_focal_lengths", "instant_mode",
    "camera_all_xiaomi18_features", "camera_remove_model_limitation", "camera_custom_focal_lengths",
    "camera_focal_length_source", "camera_focal_length_preset", "camera_legendary_image_v1",
    "camera_all_watermarks", "camera_front_watermarks", "camera_shutter_sound_enabled",
    "camera_shutter_sound_id", "camera_shutter_selection_revision",
)

// The retired home_clock_second group was never included in presets. Its "enabled" key
// is also used by device profiles and must not be retired across groups.
private val RETIRED_KEYS = setOf(
    LEGACY_THEME_MODE, KEY_APP_MONET_ENABLED,
    "app_theme_color_theme", "app_theme_custom_color", "app_theme_monet_palette", "app_theme_monet_color_spec",
    "app_theme_monet_notice_dismissed", "app_theme_monet_notice_dismiss_count", "app_interface_style",
    "module_home_icon_style", "app_glass_material", "app_liquid_glass_version",
    "selected", "packs", "completed", "completed_version",
    "navigation_style", "navigation_label_mode", "app_shared_view_animation_enabled",
    "predictive_back_enabled", "predictive_back_progress",
    LEGACY_STACKED_SIGNAL_IMPL,
    "fw_allow_multiple_freeform",
    "fw_force_allow_freeform",
    "fw_remember_freeform_state",
    "fw_freeform_background_activity",
    "fw_volume_safe_mode",
    "fw_volume_instant_adjust",
    "fw_force_dark_all_apps",
    "fw_enhance_recents_visibility",
    "fw_use_native_installer",
    "fw_disable_pin_verify_72h",
    "fw_disable_device_name_check",
    "fw_quick_screenshot",
    "fw_screenshot_anywhere",
    "mi_settings_show_more_fps",
    "os4100_screen_recorder_island_v1",
    "os4100_multi_app_volume_opt_v1",
    "os4100_hide_volume_entry_v1",
    "screenrecorder_more_frame_rates",
    "screenrecorder_more_bit_rates",
    "screenrecorder_config",
    "screenrecorder_save_path",
    "hide_status_bar_wifi_standard",
    "hide_status_bar_network_activity",
    "status_bar_clock_custom_enabled",
    "status_bar_clock_two_lines",
    "status_bar_clock_first_format",
    "status_bar_clock_second_format",
    "status_bar_clock_first_size_percent",
    "status_bar_clock_second_size_percent",
    "status_bar_clock_line_gap_percent",
    "status_bar_clock_alignment",
    "status_bar_clock_second_power",
    "status_bar_seconds_mode",
    "status_bar_seconds_duration_seconds",
    "status_bar_battery_percent_mode",
    "control_center_battery_percent_mode",
    "control_center_signal_battery_percent_left",
    "hide_status_bar_clock_text",
    "hide_global_gesture_handle",
    "desktop_version_notice_dismissed",
    "home_icon_size_tenths",
    "home_material_enabled",
    "home_multi_split_enabled",
    "home_predictive_back_to_home",
    "install_mode",
    "gms_unlock_features",
    "gms_quick_share_island",
    rearScreenSwitch.retired,
    widgetCatalogSwitch.retired,
    "screenshot_hide_status_bar",
    "screenshot_hide_dynamic_island",
    "rear_mini_player_allow_all_activities",
    "subscreen_inject_left_swipe_gesture",
    "subscreen_custom_launch_package",
    "music_controls_whitelist_apps",
    "enable_music_controls_whitelist_hook",
    "enable_music_controls_force_update",
    "rear_screen_theme_apply_fix",
    "rear_mini_player_enabled",
    "app_navigation_grid_mode",
    "app_navigation_vertical_offset_enabled",
    "app_navigation_vertical_offset_dp",
    "hmc_engine",
    "hmc_next_v1_settings",
    "rear_screen_lyrics",
    "disable_face_unlock_icon",
    "unlock_focus_auth",
    "cloud_control_enabled",
    "html_viewer_disable_cloud_control",
    "securitycenter_root_check_diagnostics",
    "securitycenter_rooted_check_diagnostics",
    "trustservice_mrm_diagnostics",
    "environment_detection_enabled",
    "sidebar_feature_v1_remove_video_temp_limit",
)
private val retiredIslandDraftKeys = IslandSimulationType.entries.mapTo(mutableSetOf()) { "${it.key}_rear_screen" }

private val RETIRED_PREFIXES = listOf(
    "rear_screenshot_shell_",
    "rear_wallpaper_limit_",
    "airdrop_",
    "sogou_ime_xiaomi_",
    "navigation_material_",
    "dock_",
    "home_custom_icons_",
    "home_dock_",
    "home_folder_",
    "home_full_glass_",
    "home_glass_",
    "home_ios_launch_",
    "home_launch_curve_",
    "home_recents_",
    "home_shortcut_menu_",
    "ios_notification_",
    "immersive_notification_",
    "lockscreen_capsule_",
    "lockscreen_music_",
    "lockscreen_mini_player_",
    "mini_player_",
    "face_unlock_island",
    "island_collapsed_smoothing_",
    "island_spacing_",
    "power_battery_",
    "joyose_",
)

/** Files of removed features in the module's files directory. Older ZIP presets still contain them. */
internal fun isRetiredResource(path: String): Boolean =
    path.startsWith("camera_watermarks/") || path.startsWith("camera_shutter_sounds/") ||
        path.startsWith("lyric_library/") || path.startsWith("home_custom_icons/") ||
        path.startsWith("rear_screenshot_shells/")

/**
 * Settings of removed features. Presets exported by older versions still contain them; without this list
 * an import would store them and the next export would write them again.
 * Only needed for old presets: remove it once presets store just the settings that differ from the default.
 */
internal fun isRetiredSetting(key: String): Boolean =
    key in retiredCameraKeys || key in RETIRED_KEYS || key in retiredIslandDraftKeys || RETIRED_PREFIXES.any(key::startsWith) ||
        key.startsWith("scope.") &&
        key != ScopedSettings.key("com.mi.health", ScopedSettings.KEY_REMOVE_WATCH_FACE_TRIAL_LIMIT)
