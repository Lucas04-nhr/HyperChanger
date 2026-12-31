// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The native reader takes the records of hyperpatch.bin in a fixed order and ignores a file it cannot parse,
 * so a different length or order silently turns the launcher features off. tools/tests/launcher_config_test.cpp
 * reads the same sample file with the parser that runs in the launcher.
 */
class HomeLauncherNativeConfigTest {
    private val samples = File("../tools/tests/launcher_config.txt").readLines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .associate { it.substringBefore(' ') to it.substringAfter(' ') }

    private val material = HomeMaterialSettings(
        enabled = true, blur = 10, refraction = 20, softLight = 30, saturation = 40, brightness = 50, opacity = 60,
    )

    private fun check(name: String, blob: ByteArray) =
        assertEquals(name, samples[name], blob.joinToString("") { "%02x".format(it) })

    @Test
    fun defaults() = check("defaults", buildHomeLauncherBlob(0, 0))

    @Test
    fun stockGlass() = check("stock_glass", buildHomeLauncherBlob(0, 0, fullGlass = HomeGlassNativeSettings()))

    @Test
    fun materialAndDockIcon() = check(
        "material",
        buildHomeLauncherBlob(0, 0, material = material.copy(dockIcon = HomeDockIconSettings(true, -12))),
    )

    @Test
    fun everything() = check(
        "everything",
        buildHomeLauncherBlob(
            clearMode = 1,
            folderColumns = 5,
            folderRowSpacing = -7,
            folderRowSpacingEnabled = true,
            material = material.copy(dockIcon = HomeDockIconSettings(true, 30)),
            multiSplitEnabled = true,
            fullGlass = HomeGlassNativeSettings(
                HomeGlassNativeRecord(true, listOf(90, -10, 20, 30, 40, 50, 60, 70, 80, -90, 15, -150, 25, 35, -45)),
            ),
            widgets = WidgetSettings(unlockHyperOs = true, androidStack = true, androidGlass = true),
            folderViewport = HomeFolderViewportSettings(fullscreenBlur = -32, edgeBlur = true),
            appearance = HomeAppearanceSettings(iconTenths = 15, radius = -20, blur = 25),
            menu = ShortcutMenuNative(
                blur = -5,
                dim = 60,
                glass = HomeGlassNativeRecord(true, listOf(110, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14)),
                colorMode = 3,
            ),
        ),
    )

    @Test
    fun everySampleIsChecked() =
        assertEquals(setOf("defaults", "stock_glass", "material", "everything"), samples.keys)
}
