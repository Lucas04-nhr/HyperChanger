// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.Context
import io.github.libxposed.service.XposedService

internal object ConsentSettings {
    private const val MASTER = "master_before_withdrawal"
    private fun prefs(context: Context) = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)

    @JvmStatic
    fun rememberMaster(context: Context) {
        val saved = prefs(context)
        if (!saved.contains(MASTER)) {
            val enabled = ModuleSafetySettingsStore(context).settings.enabled
            saved.edit().putBoolean(MASTER, enabled).apply()
        }
    }

    @Synchronized
    fun sync(context: Context, service: XposedService) {
        ModuleSafetySettingsStore(context).syncRemote(service)
    }

    @JvmStatic
    fun reconcile(context: Context, accepted: Boolean) {
        if (!prefs(context).contains(MASTER)) return
        Thread({ applyMaster(context, accepted) }, "HyperChanger-Consent").start()
    }

    @JvmStatic
    fun applyMaster(context: Context, accepted: Boolean): Boolean {
        val remote = synchronized(this) {
            val saved = prefs(context)
            if (!saved.contains(MASTER) || accepted != Onboarding.isAccepted(context)) return false
            val service = HookApplication.service.value
            val enabled = accepted && saved.getBoolean(MASTER, false)
            val synced = runCatching {
                ModuleSafetySettingsStore(context).update(service) { it.copy(enabled = enabled) }
            }.onFailure { ModuleLog.w("Consent", "Could not sync the master switch", it) }.isSuccess
            if (accepted) saved.edit().remove(MASTER).apply()
            synced && service != null
        }
        if (!accepted) runCatching { PortalOcrModelStore.get(context).cancelDownload() }
        val staged = runCatching { stageGalleryNativeConfig(context, GalleryPhotoHookSettingsStore(context).settings) }.getOrDefault(false)
        return remote && staged
    }
}
