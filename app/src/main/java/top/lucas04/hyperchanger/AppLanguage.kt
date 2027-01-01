// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.local.esimh4ui.LanguageSetting
import java.util.Locale

internal const val LANGUAGE_MIGRATED = "app_language_migrated"

internal fun appLanguage(locale: Locale?): String = when {
    locale != null && locale.language == "zh" -> if (locale.script == "Hant" ||
        (locale.script.isEmpty() && locale.country in setOf("TW", "HK", "MO"))) "zh-Hant" else "zh-Hans"
    locale?.language == "ja" -> "ja"
    else -> "en"
}

internal fun migratedLanguage(alreadyMigrated: Boolean, hasOverride: Boolean, selection: String?): String? {
    if (alreadyMigrated || hasOverride) return null
    return when (selection) {
        "zh", "zh-CN", "zh-Hans" -> "zh-Hans"
        "zh-Hant", "zh-TW", "zh-HK", "zh-MO" -> "zh-Hant"
        "en", "ja" -> selection
        else -> null
    }
}

internal fun migrateAppLanguage(context: Context) {
    val prefs = context.getSharedPreferences("languages", Context.MODE_PRIVATE)
    val manager = context.getSystemService(LocaleManager::class.java) ?: return
    val done = prefs.getBoolean(LANGUAGE_MIGRATED, false)
    if (done) return
    val tag = migratedLanguage(done, !manager.applicationLocales.isEmpty, prefs.all["selected"] as? String)
    if (tag != null) manager.applicationLocales = LocaleList.forLanguageTags(tag)
    prefs.edit().putBoolean(LANGUAGE_MIGRATED, true).apply()
}

@Composable
internal fun ApplicationLanguagePreference() {
    val context = LocalContext.current
    OverlayDropdownPreference(
        title = tr("language", "应用语言"),
        items = LanguageSetting.labels(context).toList(),
        selectedIndex = LanguageSetting.current(context),
        showValueOnEnd = true,
        onSelectedIndexChange = { LanguageSetting.apply(context, it) },
    )
}
