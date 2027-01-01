// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.SharedPreferences

/**
 * Tells which SystemUI hooks the current settings need. Defaults must match the hook callbacks.
 * Safety mode is checked separately by the installers.
 */
internal object SystemUiHookConditions {
    // Same keys and defaults as HookSettings, where they are private.
    private const val KEY_CLOCK_ENABLED = "clock_enabled"
    private const val KEY_PADDING_END_ENABLED = "padding_end_enabled"
    private const val KEY_PADDING_START_ENABLED = "padding_start_enabled"
    private const val KEY_PADDING_TOP_ENABLED = "padding_top_enabled"
    private const val KEY_HEIGHT_ENABLED = "height_enabled"
    private const val KEY_VOLUME_PANEL_MATERIAL_ENABLED = "volume_panel_material_enabled"
    private const val KEY_KEEP_SOFT_GLASS_AFTER_GLOBAL_THEME = "keep_soft_glass_after_global_theme"
    private const val KEY_HIDE_CONTROL_CENTER_EDIT_BUTTON = "hide_control_center_edit_button"

    private fun SharedPreferences.on(key: String) = getBoolean(key, false)
    private fun SharedPreferences.nonZero(key: String) = getInt(key, 0) != 0

    // Shared materials.

    fun softGlass(p: SharedPreferences) = readSoftGlassSettings(p).enabled
    fun clearFrost(p: SharedPreferences) = readClearFrostSettings(p).enabled
    fun classicControlCenter(p: SharedPreferences) = readClassicControlCenterSettings(p).enabled
    fun unifiedNotificationMaterial(p: SharedPreferences) = p.on(KEY_UNIFY_NOTIFICATION_MATERIAL)
    fun headsUpSoftGlass(p: SharedPreferences) = p.on(KEY_HEADS_UP_NOTIFICATION_SOFT_GLASS)
    fun glassRecipe(p: SharedPreferences) = softGlass(p) || unifiedNotificationMaterial(p)
    fun glassOrClassicShade(p: SharedPreferences) = softGlass(p) || classicControlCenter(p)
    fun anyShadeMaterial(p: SharedPreferences) = glassOrClassicShade(p) || clearFrost(p)
    fun blendColors(p: SharedPreferences) = anyShadeMaterial(p) || unifiedNotificationMaterial(p)

    // Volume panel.

    fun volumeMaterial(p: SharedPreferences) = p.getBoolean(KEY_VOLUME_PANEL_MATERIAL_ENABLED, true)
    private fun volumeDimensions(p: SharedPreferences) = VolumePanelLayoutPreferences.read(p).let {
        it.sizeEnabled && (it.width != 0 || it.height != 0) || it.cornerEnabled && it.corner != 0
    }
    private fun volumeButtons(p: SharedPreferences) =
        VolumePanelLayoutPreferences.read(p).let { it.hideRinger || it.hideExpand }

    /** Resources.getDimension and its pixel variants; see replacementDp. */
    fun dimensions(p: SharedPreferences) = volumeMaterial(p) || volumeDimensions(p) ||
        readIslandWidthSettings(p).enabled ||
        p.nonZero(KEY_NOTIFICATION_CORNER_RADIUS_OFFSET) ||
        p.on(KEY_CLOCK_ENABLED) || p.on(KEY_HEIGHT_ENABLED) ||
        p.on(KEY_PADDING_END_ENABLED) || p.on(KEY_PADDING_START_ENABLED) || p.on(KEY_PADDING_TOP_ENABLED)

    // Control center radius. An enlarged small tile uses the media card offset.

    fun topButtonsRadius(s: ControlCenterRadiusSettings) = s.enabled && (s.topButtons != 0 || s.mediaCard != 0)
    fun mediaCardRadius(s: ControlCenterRadiusSettings) = s.enabled && s.mediaCard != 0
    fun sliderRadius(s: ControlCenterRadiusSettings) = s.enabled && s.sliders != 0
    fun deviceCenterRadius(s: ControlCenterRadiusSettings) = s.enabled && s.deviceCenter != 0
    fun expandedPanelRadius(s: ControlCenterRadiusSettings) = s.enabled && s.expandedPanel != 0
    fun drawableRadius(s: ControlCenterRadiusSettings) = sliderRadius(s) || deviceCenterRadius(s)
    fun materialStyleRadius(s: ControlCenterRadiusSettings) =
        s.enabled && s.topButtons != 0 || drawableRadius(s)
    private fun anyRadius(s: ControlCenterRadiusSettings) =
        topButtonsRadius(s) || drawableRadius(s) || expandedPanelRadius(s)

    // Control center tiles.

    /** The 5G and GMS tiles, the only ones added to the stock tile list. */
    fun stockCustomTiles(p: SharedPreferences) =
        p.nonZero(KEY_CONTROL_CENTER_5G_TILE_MODE) || p.on(KEY_CONTROL_CENTER_GMS_TILE_ENABLED)

    /** The connectivity card or a tile group is part of the custom tile layout. */
    private fun widgetTiles(p: SharedPreferences): Boolean {
        val portrait = readCcTileLayoutSettings(p)
        if (!portrait.enabled) return false
        if (portrait.tiles.any { isCcWidgetId(it.id) }) return true
        val landscape = readCcTileLayoutLandscapeSettings(p)
        return !landscape.adaptive && landscape.tiles.any { isCcWidgetId(it.id) }
    }

    fun customTiles(p: SharedPreferences) = stockCustomTiles(p) || widgetTiles(p)

    // Users of class discovery. They wait for classes of the lazily loaded SystemUI plugin.

    /** Every feature behind ControlCenterHooks.onHeaderClassLoaded. */
    private fun controlCenterPanelFeatures(p: SharedPreferences): Boolean {
        if (readControlCenterHeaderHeightOffset(p) != 0) return true
        if (readControlCenterCarrierSettings(p).let { it.customEnabled || it.hdMode != 0 || it.hideMode != 0 }) return true
        if (readControlCenterTopContentSettings(p).mode != CONTROL_CENTER_TOP_CONTENT_DEFAULT) return true
        // Also covers the focus mode card, the connectivity card, tile groups and their back router,
        // which all need the custom tile layout.
        if (readCcTileLayoutSettings(p).enabled) return true
        if (readControlCenterMediaBigCoverSettings(p).enabled) return true
        // The notification material hooks of the classic panel also run with the old control center.
        if (readClassicControlCenterSettings(p).let { it.enabled || it.unlockClassicInSystemUi }) return true
        if (readSettingsAppScopePreferences(p).oldControlCenter) return true
        return readControlCenterTileSmoothing(p) != 0 ||
            p.on(KEY_CC_RADIUS_ENABLED) && readControlCenterSmallTileRadius(p) != 0
    }

    private fun mediaCardFeatures(p: SharedPreferences) =
        p.on(KEY_HIDE_SYSTEM_MEDIA_SOURCE_ICON) || p.on(KEY_HIDE_MEDIA_ISLAND_SOURCE_ICON) ||
            p.nonZero(KEY_SYSTEM_MEDIA_INFO_VERTICAL_OFFSET) || p.nonZero(KEY_MEDIA_ISLAND_INFO_VERTICAL_OFFSET) ||
            p.nonZero(KEY_MEDIA_TITLE_ARTIST_SPACING) || p.nonZero(KEY_MEDIA_COVER_CORNER_RADIUS_OFFSET) ||
            p.on(KEY_DISABLE_MEDIA_ISLAND_BOTTOM_GLOW)

    private fun focusWhitelist(p: SharedPreferences) =
        p.on(KEY_REMOVE_FOCUS_AND_ISLAND_WHITELIST_LIMIT) || p.on(KEY_UNLOCK_ALL_FOCUS)

    /** Every feature behind installDynamicIslandHooks, except the island simulation bridge. */
    private fun islandFeatures(p: SharedPreferences) =
        readIslandWidthSettings(p).enabled ||
            // The liquid glass mode also needs the custom background.
            p.on(KEY_EXPANDED_ISLAND_BACKGROUND_ENABLED) || p.on(KEY_EXPANDED_ISLAND_GRADIENT_ENABLED) ||
            p.on(KEY_EXPANDED_ISLAND_CORNER_RADIUS_ENABLED) ||
            p.on(KEY_SMALL_ISLAND_MEDIA_ICON_CORNER_RADIUS_ENABLED) || p.on(KEY_SMALL_ISLAND_MEDIA_ICON_SCALE_ENABLED) ||
            p.on(KEY_REMOVE_DYNAMIC_ISLAND_MEDIA_MINI_BAR_WHITELIST_LIMIT) ||
            mediaCardFeatures(p) || focusWhitelist(p) ||
            MultiSmallIslandSettings.isAnyEnabled(p) || isLandscapeIslandShiftAnyEnabled(p)

    /**
     * BaseDexClassLoader.findClass may stay untouched only while all of these are off. Extend this list
     * whenever handleLoadedClass in HyperSystemUiModule gets a new consumer.
     */
    fun classDiscovery(p: SharedPreferences) =
        p.on(KEY_KEEP_SOFT_GLASS_AFTER_GLOBAL_THEME) ||
            volumeMaterial(p) || volumeDimensions(p) || volumeButtons(p) ||
            anyRadius(ControlCenterRadiusPreferences.read(p)) ||
            controlCenterPanelFeatures(p) ||
            p.on(KEY_HIDE_CONTROL_CENTER_EDIT_BUTTON) || readControlCenterTopButtonsGlassSettings(p).enabled ||
            PowerMenuSettings.isMultiFunctionEnabled(p) ||
            unifiedNotificationMaterial(p) ||
            islandFeatures(p)
}
