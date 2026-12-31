// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package btm.m.os4.systemuihook

import btm.m.liquidglass.ScopedSettings

private val RETIRED_KEYS = setOf(
    "gms_unlock_features",
    "gms_quick_share_island",
    "rear_mini_player_enabled",
    "app_navigation_grid_mode",
    "app_navigation_vertical_offset_enabled",
    "app_navigation_vertical_offset_dp",
)
private val RETIRED_PREFIXES = listOf("airdrop_", "sogou_ime_xiaomi_", "navigation_material_")

/**
 * Settings of removed features. Presets exported by older versions still contain them; without this list
 * an import would store them and the next export would write them again.
 * Only needed for old presets: remove it once presets store just the settings that differ from the default.
 */
internal fun isRetiredSetting(key: String): Boolean =
    key in RETIRED_KEYS || RETIRED_PREFIXES.any(key::startsWith) ||
        key.startsWith("scope.") &&
        key != ScopedSettings.key("com.mi.health", ScopedSettings.KEY_REMOVE_WATCH_FACE_TRIAL_LIMIT)
