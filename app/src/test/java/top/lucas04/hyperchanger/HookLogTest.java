// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import org.junit.Test;

public class HookLogTest {
    private static final String SYSTEM_UI = "com.android.systemui";

    private static String line(int pid, String message) {
        return "12-28 10:00:00.123  " + pid + "  1250 I HyperChanger: " + message + "\n";
    }

    @Test
    public void readsInstalledHooksByProcess() {
        Map<String, Map<String, String>> hooks = HookLog.parse("--------- beginning of system\n"
                + line(1234, SYSTEM_UI + ": signal icons installed")
                + line(1234, SYSTEM_UI + ": volume panel installed")
                + line(2000, "com.miui.securitycenter:ui: sidebar installed"));
        assertEquals(Map.of("signal icons", "", "volume panel", ""), hooks.get(SYSTEM_UI));
        assertEquals(Map.of("sidebar", ""), hooks.get("com.miui.securitycenter:ui"));
        assertEquals(2, hooks.size());
    }

    @Test
    public void namesTheReasonOfAFailure() {
        Map<String, String> hooks = HookLog.parse(line(1234, SYSTEM_UI + ": signal icons failed")
                + line(1234, "java.lang.ClassNotFoundException: com.android.systemui.Missing")
                + line(1234, "\tat java.lang.Class.forName(Class.java:1)")
                + line(1234, SYSTEM_UI + ": volume panel failed")
                + line(1234, SYSTEM_UI + ": recorder island installed")).get(SYSTEM_UI);
        assertEquals("java.lang.ClassNotFoundException: com.android.systemui.Missing", hooks.get("signal icons"));
        assertEquals("failed", hooks.get("volume panel"));
        assertEquals("", hooks.get("recorder island"));
    }

    @Test
    public void doesNotMixUpProcesses() {
        Map<String, Map<String, String>> hooks = HookLog.parse(line(1, SYSTEM_UI + ": signal icons failed")
                + line(2, "java.lang.NoSuchMethodException: other"));
        assertEquals("failed", hooks.get(SYSTEM_UI).get("signal icons"));
    }

    @Test
    public void aNewProcessReplacesTheOldResults() {
        Map<String, String> hooks = HookLog.parse(line(1234, SYSTEM_UI + ": signal icons failed")
                + line(5678, SYSTEM_UI + ": volume panel installed")).get(SYSTEM_UI);
        assertEquals(Map.of("volume panel", ""), hooks);
    }

    @Test
    public void ignoresOtherLines() {
        assertTrue(HookLog.parse("").isEmpty());
        assertTrue(HookLog.parse(line(1, "could not show the volume of apps")).isEmpty());
    }
    @Test
    public void readsModuleLoggerLabels() {
        Map<String, Map<String, String>> hooks = HookLog.parse("[HyperChanger][Gallery] Gallery AI gate hooks installed: 3\n"
                + "[HyperChanger][HyperSystemUIHook] Could not install clock size refresh hook");
        assertEquals("", hooks.get("Gallery").get("Gallery AI gate hooks"));
        assertEquals("failed", hooks.get("HyperSystemUIHook").get("clock size refresh hook"));
    }
}
