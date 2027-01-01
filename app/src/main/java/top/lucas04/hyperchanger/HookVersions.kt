// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

import android.content.SharedPreferences

/**
 * Remembers which hook code each installed version had. After an update that did not change the hooks,
 * apps that still run those of the previous version do not have to be restarted.
 */
internal class HookVersions(private val preferences: SharedPreferences) {
    /** Call it whenever the app starts. [fingerprint] identifies the hook code, see app/build.gradle.kts. */
    fun record(versionCode: Long, fingerprint: String) {
        val known = recorded(versionCode)
        if (fingerprint !in known) preferences.edit().putStringSet(versionCode.toString(), known + fingerprint).apply()
    }

    /** False for versions that were never started, and for local builds that shared a number but not the hooks. */
    fun hasSameHooks(versionCode: Long, fingerprint: String) = recorded(versionCode) == setOf(fingerprint)

    private fun recorded(versionCode: Long): Set<String> =
        preferences.getStringSet(versionCode.toString(), null).orEmpty().toSet()
}
