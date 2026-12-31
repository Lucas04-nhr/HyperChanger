// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
package top.lucas04.hyperchanger

import android.content.Context

internal object UnlockIslandRuntime {
    fun getContext(loader: ClassLoader): Context? = runCatching {
        loader.loadClass("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as? Context
    }.getOrNull()

    private val translations = HashMap<String, Map<String, String>>()
    fun tr(context: Context, key: String, fallback: String): String {
        val locale = context.resources.configuration.locales.get(0)?.language.orEmpty()
        if (locale !in setOf("en", "ja")) return fallback
        val strings = synchronized(translations) {
            translations.getOrPut(locale) {
                runCatching {
                    val module = context.createPackageContext(BuildConfig.APPLICATION_ID, Context.CONTEXT_IGNORE_SECURITY)
                    val strings = org.json.JSONObject(module.assets.open("languages/$locale.json").bufferedReader().use { it.readText() }).getJSONObject("strings")
                    buildMap { strings.keys().forEach { put(it, strings.optString(it)) } }
                }.getOrDefault(emptyMap())
            }
        }
        return strings[key].orEmpty().ifEmpty { fallback }
    }
}
