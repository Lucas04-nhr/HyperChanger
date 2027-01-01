// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.app.Application
import android.content.ComponentName
import android.content.res.Configuration
import io.github.local.esimh4ui.AppRestart
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class HookApplication : Application(), XposedServiceHelper.OnServiceListener, AppRestart.EntryPoint {
    override fun restartComponent() = ComponentName(this, MainActivity::class.java)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshAppLanguage(this)
    }

    private val scopeCleanupStarted = AtomicBoolean()
    internal val nativeBoseSupport by lazy { NativeBoseSupportStore(this) }

    override fun onCreate() {
        super.onCreate()
        Onboarding.initialize(this)
        migrateAppLanguage(this)
        refreshAppLanguage(this)
        initializeAppTheme(this)
        ModuleLogger.attachApp(this)
        ModuleLogRepository.scheduleCleanup(this)
        Thread { runCatching { ModuleLogRepository(this).cleanup() } }.start()
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        serviceState.value = service
        Thread({
            if (scopeCleanupStarted.compareAndSet(false, true)) {
                runCatching {
                    val obsolete = obsoleteScopePackages(service.getScope(), BuildConfig.HOOK_SCOPE)
                    if (obsolete.isNotEmpty()) service.removeScope(obsolete)
                }.onFailure { ModuleLog.w("Scope", "Could not clean up obsolete scope entries", it) }
            }
            runCatching {
                AppInterfaceStyleSettings.sync(getSharedPreferences(REMOTE_PREFERENCE_GROUP, MODE_PRIVATE),
                    service.getRemotePreferences(REMOTE_PREFERENCE_GROUP))
            }.onFailure { ModuleLog.w("AppInterfaceStyle", "Could not sync app interface style", it) }
            runCatching { ModuleHomeIconStyleSettings.syncRemote(this, service) }
                .onFailure { ModuleLog.w("ModuleHomeIconStyle", "Could not sync module home icon style", it) }
            runCatching {
                AppGlassMaterialSettings.sync(getSharedPreferences(REMOTE_PREFERENCE_GROUP, MODE_PRIVATE),
                    service.getRemotePreferences(REMOTE_PREFERENCE_GROUP))
                AppLiquidGlassVersionSettings.sync(getSharedPreferences(REMOTE_PREFERENCE_GROUP, MODE_PRIVATE),
                    service.getRemotePreferences(REMOTE_PREFERENCE_GROUP))
            }.onFailure { ModuleLog.w("AppGlassMaterial", "Could not sync app glass material", it) }
            runCatching { nativeBoseSupport.syncRemote(service) }
                .onFailure { ModuleLog.w("NativeBose", "Could not sync native BOSE device list", it) }
            runCatching { PersonalAssistantSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("PersonalAssistant", "Could not sync personal assistant settings", it) }
            runCatching { SidebarFeatureSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("SidebarFeatures", "Could not sync temperature settings", it) }
            runCatching { WidgetSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("Widgets", "Could not sync widget settings", it) }
            runCatching { WidgetGlassSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("WidgetGlass", "Could not sync widget settings", it) }
            runCatching { SidebarSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("Sidebar", "Could not sync sidebar settings", it) }
            runCatching { SidebarToolboxGlassSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("SidebarToolboxGlass", "Could not sync sidebar toolbox glass settings", it) }
            runCatching { SidebarAppearanceSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("SidebarAppearance", "Could not sync sidebar appearance settings", it) }
            runCatching { SidebarShapeSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("SidebarShape", "Could not sync sidebar shape settings", it) }
            runCatching { SidebarColumnSpacingSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("SidebarSpacing", "Could not sync sidebar column spacing", it) }
            runCatching { SidebarIconCountSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("SidebarIconCount", "Could not sync sidebar icon count settings", it) }
            runCatching { PortalSettings.syncRemote(this, service) }
                .onFailure { ModuleLog.w("Portal", "Could not sync Portal settings", it) }
            runCatching { ContactsDialerSettings.syncRemote(this, service) }
                .onFailure { ModuleLog.w("ContactsDialer", "Could not sync dialer setting", it) }
            runCatching { ModuleHotReloadSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("HotReload", "Could not sync hot reload setting", it) }
            runCatching { ConsentSettings.sync(this, service) }
                .onFailure { ModuleLog.w("ModuleSafety", "Could not sync safety settings", it) }
            runCatching { CustomDepthWallpaperSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("CustomDepthWallpaper", "Could not sync custom depth wallpaper settings", it) }
            runCatching { VideoDepthSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("VideoDepth", "Could not sync video depth settings", it) }
            runCatching { DynamicWallpaperPortSettingsStore(this).syncRemote(service) }
                .onFailure { ModuleLog.w("DynamicWallpaperPort", "Could not sync dynamic wallpaper port settings", it) }
            runCatching { InteractiveWallpaperRemote.publish(this, service) }
                .onFailure { ModuleLog.w("InteractiveWallpaper", "Could not sync interactive wallpaper", it) }
        }, "hc-remote-sync").start()
        Thread({
            runCatching { MiSmartCardSettings(this).syncRemote(service) }
                .onFailure { ModuleLog.w("MiSmartCard", "Could not publish card faces", it) }
        }, "hc-card-publish").start()
    }

    override fun onServiceDied(service: XposedService) {
        nativeBoseSupport.onServiceDied(service)
        if (serviceState.value === service) serviceState.value = null
    }

    companion object {
        private val serviceState = MutableStateFlow<XposedService?>(null)
        val service = serviceState.asStateFlow()
    }
}
