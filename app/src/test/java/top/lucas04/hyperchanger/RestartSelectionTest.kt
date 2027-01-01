// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import org.junit.Assert.assertEquals
import org.junit.Test

class RestartSelectionTest {
    private val camera = ScopeApplication.CAMERA
    private val gallery = ScopeApplication.GALLERY

    @Test
    fun recommendAfterSelectAllReplacesBulkSelection() {
        val all = RestartSelection(automatic = ScopeApplication.entries.toSet())
        assertEquals(setOf(camera), all.recommend(setOf(camera)).selected)
    }

    @Test
    fun refreshPreservesManualChoicesAndDropsOldRecommendations() {
        val mixed = RestartSelection().toggle(camera).recommend(setOf(camera, gallery))
        assertEquals(setOf(camera), mixed.recommend(emptySet()).selected)
    }

    @Test
    fun completionClearsOnlyFinishedAppsAndAllowsAnotherScan() {
        val mixed = RestartSelection().toggle(camera).recommend(setOf(camera, gallery))
        val remaining = mixed.remove(setOf(camera))
        assertEquals(setOf(gallery), remaining.selected)
        assertEquals(setOf(camera), remaining.recommend(setOf(camera)).selected)
    }

    @Test
    fun processListMatchesOnlyTheExactPackageAndUidIncludingChildProcesses() {
        val processes = parseRestartProcesses("""
            PID UID NAME
            1 10001 com.android.camera
            50 10001 com.android.camera:service
            51 10001 com.android.camera.other
            52 110001 com.android.camera
            53 10001 com.android.camera
            invalid 10001 com.android.camera
        """.trimIndent())
        assertEquals(listOf(50, 53), processes.filter { it.belongsTo(camera.packageName, 10001) }.map { it.pid })
    }
}
