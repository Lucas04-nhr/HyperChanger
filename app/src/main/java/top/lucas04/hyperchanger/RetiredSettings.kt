// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import top.lucas04.hyperchanger.liquidglass.ScopedSettings

private val RETIRED_KEYS = setOf(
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
