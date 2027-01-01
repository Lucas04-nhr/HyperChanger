// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal val MiuixCardCornerRadius = 26.dp

@Composable
internal fun SeamlessCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MiuixCardCornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    colors: CardColors = CardDefaults.defaultColors(io.github.local.esimh4ui.miuixCardColor()),
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    showIndication: Boolean = false,
    holdDownState: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick == null && onLongPress == null && pressFeedbackType == PressFeedbackType.None &&
        !showIndication && !holdDownState) {
        MiuixCard(modifier, cornerRadius, insideMargin, colors, content)
    } else {
        MiuixCard(modifier, cornerRadius, insideMargin, colors, pressFeedbackType, showIndication,
            holdDownState, onClick, onLongPress, content)
    }
}
