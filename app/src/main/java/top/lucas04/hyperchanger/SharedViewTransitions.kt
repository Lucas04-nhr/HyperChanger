// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import androidx.compose.runtime.Composable

@Composable
internal fun SharedViewArrowPreference(
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    InterfaceArrowPreference(title = title, summary = summary, enabled = enabled, startAction = startAction, onClick = onClick)
}
