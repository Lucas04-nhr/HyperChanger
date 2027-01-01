// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.SharedPreferences

/** Observe the storage boundary so settings saved by nested pages are covered too. */
internal class RestartRecommendationTracker(
    preferences: List<Pair<String, SharedPreferences>>,
    private val snapshotValues: (String, SharedPreferences) -> Map<String, *> = { _, prefs -> prefs.all.toMap() },
    private val onChanged: (Set<ScopeApplication>) -> Unit,
) : AutoCloseable {
    @Volatile private var ignoringChanges = false
    private val sources = preferences.map { (group, prefs) -> Source(group, prefs) }

    private fun snapshot(group: String, prefs: SharedPreferences): Map<String, *> =
        runCatching { snapshotValues(group, prefs) }.getOrElse { prefs.all.toMap() }

    private inner class Source(val group: String, val prefs: SharedPreferences) {
        var snapshot: Map<String, *> = emptyMap<String, Any?>()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            // A remote load can write hundreds of keys. withoutTracking takes one
            // final baseline, so rebuilding every settings snapshot per key is wasted work.
            if (ignoringChanges) return@OnSharedPreferenceChangeListener
            val current = snapshot(group, prefs)
            val changedKeys = (snapshot.keys + current.keys).filter { snapshot[it] != current[it] }
            snapshot = current
            if (!ignoringChanges) {
                val scopes = changedKeys.flatMap { restartScopesForPreference(group, it) }.toMutableSet()
                if (group == REMOTE_PREFERENCE_GROUP && changedKeys.any { it.startsWith("soft_glass_parameters_v3_") }
                    && readSidebarSettings(prefs).let { it.glass.enabled && it.useGlobal }) scopes += ScopeApplication.SECURITY_CENTER
                if (group == REMOTE_PREFERENCE_GROUP && changedKeys.any { it.startsWith("soft_glass_parameters_v3_") }) {
                    if (readWidgetGlassSettings(prefs).let { it.glass.enabled && it.useGlobal }) scopes += ScopeApplication.PERSONAL_ASSISTANT
                }
                if (scopes.isNotEmpty()) onChanged(scopes)
            }
        }
    }

    fun start() {
        sources.forEach { source ->
            source.snapshot = snapshot(source.group, source.prefs)
            source.prefs.registerOnSharedPreferenceChangeListener(source.listener)
        }
    }

    /** Loading remote values is a baseline refresh, not a user edit. */
    fun withoutTracking(block: () -> Unit) {
        ignoringChanges = true
        try {
            block()
        } finally {
            sources.forEach { it.snapshot = snapshot(it.group, it.prefs) }
            ignoringChanges = false
        }
    }

    /** Suspend variant allowing remote sync work to run on Dispatchers.IO without blocking UI. */
    suspend fun <T> withoutTrackingSuspend(block: suspend () -> T): T {
        ignoringChanges = true
        return try {
            block()
        } finally {
            sources.forEach { it.snapshot = snapshot(it.group, it.prefs) }
            ignoringChanges = false
        }
    }

    override fun close() {
        sources.forEach { it.prefs.unregisterOnSharedPreferenceChangeListener(it.listener) }
    }
}

internal fun cameraAndGalleryRestartScopes(before: CameraSettings, after: CameraSettings) = buildSet {
    if (before.leicaUi != after.leicaUi) add(ScopeApplication.CAMERA)
    if (before.galleryAllWatermarks != after.galleryAllWatermarks || before.watermark != after.watermark ||
        before.customWatermarkModel != after.customWatermarkModel || before.galleryPaletteUnlocked != after.galleryPaletteUnlocked
    ) {
        add(ScopeApplication.GALLERY)
        add(ScopeApplication.MEDIA_EDITOR)
    }
    if (before.mediaEditorAllFilters != after.mediaEditorAllFilters || before.mediaEditorAppearance != after.mediaEditorAppearance) {
        add(ScopeApplication.MEDIA_EDITOR)
    }
}

internal fun restartScopesForPreference(group: String, key: String): Set<ScopeApplication> {
    if (key == "initialized" || key.endsWith("_migrated") || key.contains("_migrated_v")) return emptySet()
    if (group == CAMERA_PREFERENCE_GROUP) {
        return when (key) {
            CAMERA_LEICA_UI -> setOf(ScopeApplication.CAMERA)
            GalleryModuleConfig.KEY_GALLERY_ALL_WATERMARKS, GalleryModuleConfig.KEY_GALLERY_PALETTE_UNLOCKED,
            GalleryModuleConfig.KEY_CUSTOM_WATERMARK_MODEL, GALLERY_WATERMARK_BRAND,
            GALLERY_WATERMARK_SUFFIXES, GALLERY_XIAOMI_WATERMARK_SUFFIX -> setOf(ScopeApplication.GALLERY, ScopeApplication.MEDIA_EDITOR)
            else -> if (key.startsWith("media_editor_")) setOf(ScopeApplication.MEDIA_EDITOR) else emptySet()
        }
    }
    if (group == DEVICE_PROFILE_PREFERENCES || group == SETTINGS_APPEARANCE_PREFERENCES) {
        return setOf(ScopeApplication.SETTINGS)
    }
    if (group != REMOTE_PREFERENCE_GROUP) return emptySet()

    if (isRetiredSetting(key)) return emptySet()
    // Module UI and saved preset libraries do not change any hooked application.
    if (key == KEY_SHARED_VIEW_ANIMATION || key == KEY_APP_MONET_PALETTE || key == KEY_APP_MONET_COLOR_SPEC ||
        key == KEY_APP_MONET_NOTICE_DISMISSED || key == KEY_APP_MONET_NOTICE_DISMISS_COUNT
    ) return emptySet()
    if (key in setOf(
            "navigation_style", "navigation_label_mode", KEY_APP_COLOR_THEME, KEY_APP_CUSTOM_COLOR, "predictive_back_enabled",
            "predictive_back_progress", "hide_app_icon", "user_shade_presets_v1", "soft_glass_custom_presets_v1",
            KEY_CLEAR_FROST_PRESETS, KEY_CLEAR_FROST_APPLIED_PRESET,
        )) return emptySet()

    if (key.startsWith("scope.")) {
        return ScopeApplication.entries.filter { key.startsWith("scope.${it.packageName}.") }.toSet()
    }
    return when {
        key.startsWith("custom_depth_wallpaper_") -> setOf(
            ScopeApplication.SYSTEM_UI,
            ScopeApplication.WALLPAPER,
            ScopeApplication.AOD,
            ScopeApplication.THEME_MANAGER,
        )
        key.startsWith("contacts_dialer_background_") -> setOf(ScopeApplication.CONTACTS_DIALER)
        key in setOf(KEY_REMOVE_ASSISTANT_WALLPAPER_BLUR, KEY_ASSISTANT_CUSTOM_WALLPAPER_BLUR,
            KEY_ASSISTANT_WALLPAPER_BLUR_RADIUS, KEY_ASSISTANT_BACKGROUND_MODE,
            KEY_ASSISTANT_BACKGROUND_IMAGE, KEY_ASSISTANT_BACKGROUND_NAME) -> setOf(ScopeApplication.PERSONAL_ASSISTANT)
        key == KEY_REMOVE_HOTSPOT_TEMP_LIMIT -> setOf(ScopeApplication.SETTINGS)
        key.startsWith(WIDGET_SETTINGS_PREFIX) -> setOf(ScopeApplication.PERSONAL_ASSISTANT)
        key.startsWith(ASSISTANT_WIDGET_GLASS_PREFIX) -> setOf(ScopeApplication.PERSONAL_ASSISTANT)
        key.startsWith(SIDEBAR_PREFIX) -> setOf(ScopeApplication.SECURITY_CENTER)
        key.startsWith(SIDEBAR_TOOLBOX_GLASS_PREFIX) -> setOf(ScopeApplication.SECURITY_CENTER)
        key.startsWith(SIDEBAR_COLUMN_SPACING_PREFIX) -> setOf(ScopeApplication.SECURITY_CENTER)
        key.startsWith(SIDEBAR_SHAPE_PREFIX) -> setOf(ScopeApplication.SECURITY_CENTER)
        key.startsWith(SIDEBAR_APPEARANCE_PREFIX) -> setOf(ScopeApplication.SECURITY_CENTER)
        key.startsWith(SIDEBAR_ICON_COUNT_PREFIX) -> setOf(ScopeApplication.SECURITY_CENTER)
        key.startsWith("portal_") -> setOf(ScopeApplication.PORTAL)
        key.startsWith("settings_") || key in setOf(
            "unlock_never_screen_timeout", "show_google_service_entry", "show_saved_wifi_passwords",
        ) -> setOf(ScopeApplication.SETTINGS)
        key.startsWith("audio_") -> setOf(ScopeApplication.SOUND_EFFECT)
        key.startsWith("system_update_") -> setOf(ScopeApplication.SYSTEM_UPDATE)
        key.startsWith("super_xiaoai_") -> setOf(ScopeApplication.SUPER_XIAOAI_IME)
        key == KEY_UNLOCK_XIAOMI_18_REAR_SCREEN_AI ->
            setOf(ScopeApplication.SUBSCREEN_CENTER, ScopeApplication.THEME_MANAGER, ScopeApplication.PERSONAL_ASSISTANT)
        key.startsWith("raster_wallpaper_") -> setOf(ScopeApplication.SYSTEM_UI, ScopeApplication.WALLPAPER)
        key.startsWith("lockscreen_") || key.startsWith("lift_to_wake_") ||
            key == "hyperchanger_lockscreen_clock_horizontal_offset_v2" ->
            setOf(ScopeApplication.SYSTEM_UI, ScopeApplication.AOD)
        else -> setOf(ScopeApplication.SYSTEM_UI)
    }
}
