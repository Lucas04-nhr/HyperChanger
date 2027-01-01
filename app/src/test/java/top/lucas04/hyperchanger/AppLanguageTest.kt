// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {
    @Test fun explicitScriptTakesPrecedenceOverRegion() {
        for (tag in listOf("zh-Hant", "zh-Hant-CN", "zh-TW", "zh-HK", "zh-MO")) {
            assertEquals(tag, "zh-Hant", appLanguage(Locale.forLanguageTag(tag)))
        }
        for (tag in listOf("zh", "zh-CN", "zh-SG", "zh-Hans-HK", "zh-Hans-TW")) {
            assertEquals(tag, "zh-Hans", appLanguage(Locale.forLanguageTag(tag)))
        }
        assertEquals("ja", appLanguage(Locale.JAPAN))
        assertEquals("en", appLanguage(Locale.US))
    }

    @Test fun migratesOnlyBuiltInsWithoutAnOverrideOnce() {
        for ((old, tag) in mapOf("zh" to "zh-Hans", "ja" to "ja", "en" to "en", "zh-TW" to "zh-Hant")) {
            assertEquals(tag, migratedLanguage(false, false, old))
            assertNull(migratedLanguage(true, false, old))
            assertNull(migratedLanguage(false, true, old))
        }
        for (old in listOf(null, "system", "custom")) assertNull(migratedLanguage(false, false, old))
    }
}
