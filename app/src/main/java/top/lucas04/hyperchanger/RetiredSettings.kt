// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.SharedPreferences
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

private val RETIRED_KEYS = setOf(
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
    "home_recents_clear_mode",
    "home_folder_columns",
    "home_folder_custom_columns",
    "home_folder_row_spacing",
    "home_folder_row_spacing_enabled",
    "install_mode",
    "gms_unlock_features",
    "gms_quick_share_island",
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
private val RETIRED_PREFIXES = listOf(
    "airdrop_",
    "sogou_ime_xiaomi_",
    "navigation_material_",
    "dock_",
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
internal fun isRetiredResource(path: String): Boolean = path.startsWith("lyric_library/")

/**
 * Settings of removed features. Presets exported by older versions still contain them; without this list
 * an import would store them and the next export would write them again.
 * Only needed for old presets: remove it once presets store just the settings that differ from the default.
 */
internal fun isRetiredSetting(key: String): Boolean =
    key in RETIRED_KEYS || RETIRED_PREFIXES.any(key::startsWith) ||
        key.startsWith("scope.") &&
        key != ScopedSettings.key("com.mi.health", ScopedSettings.KEY_REMOVE_WATCH_FACE_TRIAL_LIMIT)
