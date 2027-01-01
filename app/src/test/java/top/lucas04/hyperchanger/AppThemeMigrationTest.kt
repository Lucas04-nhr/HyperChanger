// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeMigrationTest {
    @Test fun mapsLegacyModesAndDefaults() {
        for ((mode, expected) in listOf("system" to 0, "light" to 1, "dark" to 2, "other" to 0, null to 0)) {
            assertEquals(expected, nightModeFor(mode))
        }
        assertEquals(mapOf(NIGHT_MODE to 0, DYNAMIC_COLOR to false),
            migratedTheme(emptyMap<String, Any>(), mapOf(KEY_APP_MONET_ENABLED to "true")))
    }

    @Test fun fillsOnlyMissingKeysOnce() {
        val legacy = mapOf(LEGACY_THEME_MODE to "dark", KEY_APP_MONET_ENABLED to true)
        val existing = mapOf(NIGHT_MODE to 1)
        val missing = migratedTheme(existing, legacy)
        assertEquals(mapOf(DYNAMIC_COLOR to true), missing)
        assertTrue(migratedTheme(existing + missing, legacy).isEmpty())
        assertEquals(mapOf(NIGHT_MODE to 2), migratedTheme(mapOf(DYNAMIC_COLOR to false), legacy))
    }

    @Test fun migratesNavigationOnlyOnce() {
        for ((style, floating) in mapOf("hyper_os" to false, "color_os" to false, "hyper_os_floating" to true,
            "miuix_floating" to true, "harmony_os_floating" to true, "liquid_glass" to true)) {
            val legacy = mapOf("navigation_style" to style, "predictive_back_enabled" to false)
            val migrated = migratedNavigation(emptyMap<String, Any>(), legacy)
            assertEquals(mapOf(BAR_FLOATING to floating, LIQUID_GLASS to (style == "liquid_glass"), PREDICTIVE_BACK to 3), migrated)
            assertTrue(migratedNavigation(migrated, legacy).isEmpty())
            assertEquals(mapOf(LIQUID_GLASS to (style == "liquid_glass")),
                migratedNavigation(mapOf(BAR_FLOATING to false, PREDICTIVE_BACK to 1), legacy))
        }
    }

    @Test fun themePresetKeepsOnlySupportedParameters() {
        assertEquals(themeDefaults, themeValues(themeDefaults))
        val accepted = mapOf("miuix_version" to 3, "bar_glass" to false, "card_alpha" to 40, "bg_dim" to 80)
        val rejected = mapOf("language" to "ja", "background" to "file", "app_theme_custom_color" to 123,
            "bg_blur" to -1, "back_exit_direction" to 3, "predictive_back" to false, "bar_floating" to "true")
        assertEquals(accepted, themeValues(accepted + rejected))
    }
}
