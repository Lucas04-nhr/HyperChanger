// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import org.junit.Assert.assertEquals
import org.junit.Test

class LogPrivacyTest {
    @Test fun onlyFixedEventLabelsLeaveTheDevice() {
        val entry = ModuleLogEntry("id", 0, 12L, 5, "token=synthetic", "password: synthetic\nBearer opaque")
        assertEquals("[12 5/other] message omitted\n", exportLogLine(entry))
        assertEquals("[12 5/Gallery] installation failed\n", exportLogLine(entry.copy(
            tag = "Gallery", text = "Could not install hook: https://example.invalid/?key=synthetic")))
    }
}
