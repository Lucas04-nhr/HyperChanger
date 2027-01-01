// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.*

@Composable
internal fun InterfaceSliderPreference(value: Float, onValueChange: (Float) -> Unit,
            modifier: Modifier = Modifier, title: String? = null, valueText: String? = null,
    onClick: (() -> Unit)? = null, enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null) {
    top.yukonga.miuix.kmp.preference.SliderPreference(value, onValueChange, modifier = modifier,
        title = title, valueText = valueText, onClick = onClick, enabled = enabled,
        valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished)
}

@Composable
internal fun InterfaceSwitchPreference(
    checked: Boolean, onCheckedChange: (Boolean) -> Unit, title: String,
    modifier: Modifier = Modifier,
    titleColor: BasicComponentColors = BasicComponentDefaults.titleColor(),
    summary: String? = null,
    summaryColor: BasicComponentColors = BasicComponentDefaults.summaryColor(),
    startAction: (@Composable () -> Unit)? = null,
    endActions: @Composable RowScope.() -> Unit = {},
    bottomAction: (@Composable () -> Unit)? = null,
    switchColors: SwitchColors = SwitchDefaults.switchColors(),
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    holdDownState: Boolean = false, enabled: Boolean = true,
) {
    top.yukonga.miuix.kmp.preference.SwitchPreference(checked, onCheckedChange, title, modifier, titleColor,
        summary, summaryColor, startAction, endActions, bottomAction, switchColors, insideMargin, holdDownState, enabled)
}

@Composable
internal fun InterfaceArrowPreference(
    title: String, modifier: Modifier = Modifier,
    titleColor: BasicComponentColors = BasicComponentDefaults.titleColor(),
    summary: String? = null,
    summaryColor: BasicComponentColors = BasicComponentDefaults.summaryColor(),
    startAction: (@Composable () -> Unit)? = null,
    endActions: @Composable RowScope.() -> Unit = {},
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    onClick: (() -> Unit)? = null, holdDownState: Boolean = false, enabled: Boolean = true,
) {
    top.yukonga.miuix.kmp.preference.ArrowPreference(title, modifier, titleColor, summary, summaryColor,
        startAction, endActions, bottomAction, insideMargin, onClick, holdDownState, enabled)
}
