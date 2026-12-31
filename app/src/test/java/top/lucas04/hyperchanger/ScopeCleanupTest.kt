// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import org.junit.Assert.assertEquals
import org.junit.Test

class ScopeCleanupTest {
    private val allowed = "com.android.systemui,com.android.camera"

    @Test
    fun removesOnlyObsoletePackagesOnce() {
        val current = listOf("system", "com.android.systemui", "com.android.camera.old", "system")
        assertEquals(listOf("system", "com.android.camera.old"), obsoleteScopePackages(current, allowed))
    }

    @Test
    fun leavesDisabledPackagesAlone() {
        assertEquals(emptyList<String>(), obsoleteScopePackages(listOf("com.android.camera"), allowed))
        assertEquals(emptyList<String>(), obsoleteScopePackages(emptyList(), allowed))
    }

    @Test
    fun ignoresOrderWhenScopeMatches() {
        val current = listOf("com.android.camera", "com.android.systemui")
        assertEquals(emptyList<String>(), obsoleteScopePackages(current, allowed))
    }
}
