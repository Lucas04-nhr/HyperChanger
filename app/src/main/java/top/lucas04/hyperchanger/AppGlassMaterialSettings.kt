// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import androidx.compose.runtime.*
import top.yukonga.miuix.kmp.blur.Backdrop as MiuixBackdrop
import top.yukonga.miuix.kmp.material.GlassMaterial

internal val LocalMiuixBackdrop = compositionLocalOf<MiuixBackdrop?> { null }

@Composable
@ReadOnlyComposable
internal fun isHyperOsGlassEnabled(): Boolean =
    io.github.local.esimh4ui.ThemeConfig.useGlass()

@Composable
internal fun GlassMaterial.translucentHyperGlass(
    blurScale: Float = 0.5f,
    opacityScale: Float = 0.5f,
): GlassMaterial = remember(this, blurScale, opacityScale) {
    val alphaFactor = opacityScale.coerceIn(0f, 1f)
    copy(
        blurRadius = blurRadius * blurScale.coerceIn(0f, 1f),
        first = first.copy(color = first.color.copy(alpha = (first.color.alpha * alphaFactor).coerceIn(0f, 1f))),
        second = second?.let { it.copy(color = it.color.copy(alpha = (it.color.alpha * alphaFactor).coerceIn(0f, 1f))) },
        third = third?.let { it.copy(color = it.color.copy(alpha = (it.color.alpha * alphaFactor).coerceIn(0f, 1f))) },
    )
}
