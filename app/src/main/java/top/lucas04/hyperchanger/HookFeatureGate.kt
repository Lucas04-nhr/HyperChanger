// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import io.github.libxposed.api.XposedModule
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Installs hooks only once the feature that needs them is turned on.
 *
 * An entry whose feature is on is installed while it is registered, in the order of the calls. Any
 * other entry waits without a log message or a retry, and is checked again after a preference change.
 * An installed entry is never removed: the hook callbacks keep their own checks, so turning a feature
 * off still takes effect at once.
 */
internal class HookFeatureGate(private val module: XposedModule, private val logTag: String) {
    private class Entry(val name: String, val enabled: () -> Boolean, val install: () -> Boolean)

    private val lock = Any()
    private val registeredNames = mutableSetOf<String>()
    private val pending = mutableListOf<Entry>()
    private val evaluationPosted = AtomicBoolean()
    private val handler by lazy { Handler(Looper.getMainLooper()) }
    // SharedPreferences only holds listeners weakly.
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    /**
     * Registers [name] once; later calls with the same name do nothing. [install] returns false while
     * its target is not available yet, which keeps the entry waiting.
     */
    fun register(
        name: String,
        preferences: SharedPreferences,
        enabled: (SharedPreferences) -> Boolean,
        install: () -> Boolean,
    ) {
        val entry = Entry(name, { enabled(preferences) }, install)
        synchronized(lock) {
            if (!registeredNames.add(name)) return
            pending.add(entry)
            if (listener == null) {
                listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> scheduleEvaluation() }
                    .also(preferences::registerOnSharedPreferenceChangeListener)
            }
        }
        evaluate(entry)
    }

    private fun scheduleEvaluation() {
        if (!evaluationPosted.compareAndSet(false, true)) return
        handler.post {
            evaluationPosted.set(false)
            synchronized(lock) { pending.toList() }.forEach(::evaluate)
        }
    }

    private fun evaluate(entry: Entry) {
        val enabled = runCatching { entry.enabled() }.onFailure { error ->
            HookModuleLogger.log(module, ModuleLog.WARN, logTag, "Could not read the condition of ${entry.name}", error)
        }.getOrDefault(false)
        if (!enabled) return
        // Claim the entry first and install outside the lock: installing can load classes, and class
        // discovery can register more entries from another thread.
        if (!synchronized(lock) { pending.remove(entry) }) return
        val installed = runCatching { entry.install() }.onFailure { error ->
            HookModuleLogger.log(module, ModuleLog.WARN, logTag, "Could not install ${entry.name}", error)
        }.getOrDefault(true)
        if (!installed) synchronized(lock) { pending.add(entry) }
    }
}
