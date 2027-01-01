// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraLeicaMigrationTest {
    private fun migrate(master: Boolean?, leica: Boolean?, current: Boolean? = null): Boolean {
        val values = buildMap {
            if (master != null) put("master_enabled", master)
            if (leica != null) put("leica_ui", leica)
            if (current != null) put("camera_67_leica_ui", current)
        }
        return migrateCameraLeicaUi(values::get)
    }

    @Test
    fun bothLegacySwitchesMustBeEnabled() {
        assertTrue(migrate(true, true))
        assertFalse(migrate(true, false))
        assertFalse(migrate(false, true))
        assertFalse(migrate(false, false))
    }

    @Test
    fun missingLegacyKeysDefaultToDisabled() {
        assertFalse(migrate(null, true))
        assertFalse(migrate(true, null))
        assertFalse(migrate(null, false))
        assertFalse(migrate(false, null))
        assertFalse(migrate(null, null))
    }

    @Test
    fun currentSwitchTakesPrecedence() {
        assertTrue(migrate(false, false, current = true))
        assertFalse(migrate(true, true, current = false))
        assertTrue(migrate(null, null, current = true))
    }
}
