// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.SharedPreferences

/** Include getter defaults so a page writing its defaults does not count as an edit. */
internal fun restartRecommendationSnapshot(group: String, preferences: SharedPreferences): Map<String, *> {
    if (group != REMOTE_PREFERENCE_GROUP) return preferences.all.toMap()
    val values = preferences.all.toMutableMap()
    val p = object : SharedPreferences by preferences {
        override fun getBoolean(key: String, defValue: Boolean): Boolean =
            preferences.getBoolean(key, defValue).also { values[key] = it }
        override fun getInt(key: String, defValue: Int): Int =
            preferences.getInt(key, defValue).also { values[key] = it }
        override fun getFloat(key: String, defValue: Float): Float =
            preferences.getFloat(key, defValue).also { values[key] = it }
        override fun getLong(key: String, defValue: Long): Long =
            preferences.getLong(key, defValue).also { values[key] = it }
        override fun getString(key: String, defValue: String?): String? =
            preferences.getString(key, defValue).also { values[key] = it }
        override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? =
            preferences.getStringSet(key, defValues).also { values[key] = it?.toSet() }
    }
    readControlCenterCarrierSettings(p)
    readControlCenterClockSettings(p)
    readControlCenterTopContentSettings(p)
    readControlCenterHeaderHeightOffset(p)
    readCcTileLayoutSettings(p)
    readCcTileLayoutLandscapeSettings(p)
    readControlCenterMultiPageSettings(p)
    readControlCenterMediaBigCoverSettings(p)
    readControlCenterFocusModeSettings(p)
    readLockscreenBottomSettings(p)
    readLockscreenCurtainUnlockSettings(p)
    readLockscreenWidgetExtendedSettings(p)
    readLockscreenWidgetBackgroundShape(p)
    readControlCenterTopButtonsPlacement(p)
    readControlCenterTopButtonsGeometry(p)
    ContactsDialerSettings.read(p)
    PortalSettings.read(p)
    readWidgetGlassSettings(p)
    readWidgetSettings(p)
    readSidebarSettings(p)
    readSidebarToolboxGlassSettings(p)
    readSidebarAppearanceSettings(p)
    readSidebarColumnSpacingSettings(p)
    readSidebarShapeSettings(p)
    readSidebarIconCountSettings(p)
    readSidebarFeatureSettings(p)
    readPersonalAssistantSettings(p)
    readHomeDockIconSettings(p)
    readHomeFolderSettings(p)
    readHomeFolderViewport(p)
    readHomeAppearance(p)
    readShortcutMenu(p)
    readGalleryPhotoHookSettings(p)
    readHomeMaterialSettings(p)
    readHomeGlassSurface(p)
    readHomeMultiSplitSettings(p)
    readHomeRecentsSettings(p)
    p.toDynamicIslandAppearanceSettings()
    MultiSmallIslandSettings.read(p)
    readIslandWidthSettings(p)
    readLiftToWakeSchedulePreferences(p)
    p.getBoolean(KEY_UNLOCK_ALL_FOCUS, false)
    p.toNotificationIslandSettings()
    readNotificationStackBlurSettings(p)
    readSettingsAppPreferences(p)
    readSettingsEntryIconRevision(p)
    readSettingsModuleEntryIconSettings(p)
    readSettingsAdvancedColorStyleSettings(p)
    readSettingsTitleBarBlurSettings(p)
    readSettingsLayoutSettings(p)
    values[KEY_SETTINGS_FLOATING_SEARCH_PARAMETERS] = readSettingsFloatingSearchSettings(p).parameters()
    readSettingsAppScopePreferences(p)
    readMiSettingsPreferences(p)
    readSoundEffectPreferences(p)
    readSuperXiaoAiPreferences(p)
    readSuperXiaoAiInputGlassSettings(p)
    readSystemUpdatePreferences(p)
    readSystemUpdateUiSettings(p)
    readSystemUpdateTitleBarBlurSettings(p)
    readSoftGlassSettings(p)
    readLockscreenShortcutBackgroundSettings(p)
    readExpandedIslandGlassSettings(p)
    readExpandedIslandLiquidGlassSettings(p)
    readExpandedIslandGradientSettings(p)
    readLandscapeIslandShiftSettings(p)
    volumePanelUsesGlobalGlass(p)
    readNotificationTextColorSettings(p)
    p.readRearScreenWallpaperLimitSettings()
    p.isRearScreenThemeApplyFixEnabled()
    p.readRearScreenGestureSettings()
    p.isRearAllowAllActivities()
    p.getBoolean(KEY_LOCKSCREEN_NOTIFICATION_BOTTOM_OFFSET_ENABLED, false)
    p.getInt(KEY_LOCKSCREEN_NOTIFICATION_BOTTOM_OFFSET, 0)
    p.getBoolean(KEY_LOCKSCREEN_CLOCK_HORIZONTAL_MOVE, false)
    return values
}
