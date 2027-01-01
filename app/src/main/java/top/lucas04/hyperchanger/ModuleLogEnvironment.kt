// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import android.content.Context
import java.io.File

internal data class LogArchive(val file: File, val refreshed: Boolean)

internal fun prepareLogArchive(context: Context): LogArchive {
    val repo = ModuleLogRepository(context)
    val refreshed = runCatching { repo.refresh() }.getOrDefault(false)
    return LogArchive(repo.exportZip(DiagnosticReport.create(context)), refreshed)
}
