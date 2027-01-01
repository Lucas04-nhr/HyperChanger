// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/** The gradient of the app icon and name over the background effect, here and on the first-run start page. */
@Composable
internal fun rememberNameBrush(isDark: Boolean): Brush =
    remember(isDark) {
        Brush.linearGradient(
            if (isDark) {
                listOf(Color(0xFFC3B8FF), Color(0xFFF2B6D9))
            } else {
                listOf(Color(0xFF3B2DB8), Color(0xFFA0609E))
            },
        )
    }

/** Fills what is drawn, such as an icon's glyph, with [brush]. */
internal fun Modifier.brushTint(brush: Brush): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(brush, blendMode = BlendMode.SrcIn)
    }
