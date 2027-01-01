// SPDX-License-Identifier: AGPL-3.0-or-later

package top.lucas04.hyperchanger

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.captionBarPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog as MiuixWindowDialog

internal val DialogTextHorizontalInset = 0.dp

@Composable
fun WindowDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: Color = DialogDefaults.titleColor(),
    summary: String? = null,
    summaryColor: Color = DialogDefaults.summaryColor(),
    backgroundColor: Color = DialogDefaults.backgroundColor(),
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    defaultWindowInsetsPadding: Boolean = true,
    includeImePadding: Boolean = true,
    imeBottomSafetyFraction: Float = 0f,
    titleTextAlign: TextAlign = TextAlign.Center,
    summaryTextAlign: TextAlign = TextAlign.Center,
    content: @Composable () -> Unit,
) {
    val safety = LocalWindowInfo.current.containerDpSize.height * imeBottomSafetyFraction.coerceIn(0f, 1f)
    MiuixWindowDialog(
        show = show,
        modifier = if (defaultWindowInsetsPadding && !includeImePadding) {
            modifier.navigationBarsPadding().captionBarPadding()
        } else modifier,
        backgroundColor = backgroundColor,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        outsideMargin = DpSize(outsideMargin.width, outsideMargin.height + safety),
        insideMargin = insideMargin,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding && includeImePadding,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (!title.isNullOrEmpty()) {
                    Text(title, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), color = titleColor,
                        style = MiuixTheme.textStyles.title4, textAlign = titleTextAlign)
                }
                if (!summary.isNullOrEmpty()) {
                    Text(summary, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), color = summaryColor,
                        style = MiuixTheme.textStyles.body1, textAlign = summaryTextAlign)
                }
            }
            Box(Modifier.fillMaxWidth()) { content() }
        }
    }
}

@Composable
internal fun AppNoticeDialog(
    show: Boolean,
    title: String,
    summary: String?,
    onDismissRequest: () -> Unit,
) {
    WindowDialog(show = show, title = title, summary = summary) {
        GlassDialogButton(onDismissRequest, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColorsPrimary()) {
            Text(tr("确定", "确定"))
        }
    }
}

@Composable
internal fun AppConfirmationDialog(
    show: Boolean,
    title: String,
    summary: String?,
    confirmLabel: String,
    onDismissRequest: () -> Unit,
    destructive: Boolean = false,
    cancelLabel: String = tr("取消", "取消"),
    confirmEnabled: Boolean = true,
    blurTransition: Boolean = false,
    onConfirm: () -> Unit,
) {
    val motion = if (blurTransition) {
        val blur by animateFloatAsState(
            targetValue = if (show) 0f else 8f,
            animationSpec = tween(215, delayMillis = if (show) 48 else 0),
            label = "confirmationBlur",
        )
        Modifier.graphicsLayer {
            val radius = blur.dp.toPx()
            renderEffect = if (radius > .5f) BlurEffect(radius, radius, TileMode.Clamp) else null
        }
    } else Modifier
    WindowDialog(show = show, title = title, summary = summary, modifier = motion, onDismissRequest = onDismissRequest) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassDialogButton(onDismissRequest, Modifier.weight(1f)) { Text(cancelLabel) }
            GlassDialogButton(
                onClick = { onConfirm(); onDismissRequest() },
                modifier = Modifier.weight(1f),
                enabled = confirmEnabled,
                colors = if (destructive) ButtonDefaults.buttonColors(contentColor = MiuixTheme.colorScheme.error)
                    else ButtonDefaults.buttonColorsPrimary(),
            ) { Text(confirmLabel) }
        }
    }
}

@Composable
fun GlassDialogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    top.yukonga.miuix.kmp.basic.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 999.dp,
        colors = colors,
        content = content,
    )
}
