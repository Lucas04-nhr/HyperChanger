// SPDX-License-Identifier: AGPL-3.0-or-later

package top.lucas04.hyperchanger

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

@Composable
@ReadOnlyComposable
internal fun usesMochiGlass(followAppGlassMaterial: Boolean = true): Boolean =
    (!followAppGlassMaterial || LocalAppGlassMaterial.current == AppGlassMaterial.GLASS) &&
        LocalAppLiquidGlassVersion.current == AppLiquidGlassVersion.V27 &&
        isRuntimeShaderSupported()

@Composable
internal fun Modifier.drawAppGlassBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    highlight: (() -> Highlight?)? = { Highlight.Default },
    shadow: (() -> Shadow?)? = { Shadow.Default },
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    exportedMochiLayer: GraphicsLayer? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    foregroundBackdrop: Backdrop? = null,
    useMochi: Boolean = true,
    thick: Boolean = false,
    glassAlpha: Float = 1f,
    followAppGlassMaterial: Boolean = true,
    mochiTint: Color? = null,
): Modifier {
    val page = LocalMiuixBackdrop.current
    // Only a matching page layer can replace the caller's source. Custom previews own their samples.
    if (useMochi && usesMochiGlass(followAppGlassMaterial) && page != null &&
        backdrop === LocalToolbarBackdrop.current && exportedBackdrop == null && foregroundBackdrop == null
    ) {
        val outline = shape()
        val glassShape = remember(outline) {
            if (outline is CornerBasedShape) {
                GlassShape(outline.topStart, outline.topEnd, outline.bottomEnd, outline.bottomStart)
            } else {
                val radius = CornerSize(50)
                GlassShape(radius, radius, radius, radius)
            }
        }
        val base = if (layerBlock == null) this else graphicsLayer(block = layerBlock)
        return base.glassPanel(
            backdrop = page,
            shape = glassShape,
            alpha = glassAlpha,
            material = GlassFloatingToolbarDefaults.material().translucentHyperGlass(),
            stroke = GlassFloatingToolbarDefaults.stroke(),
        )
    }
    return drawBackdrop(
        backdrop = backdrop,
        shape = shape,
        effects = effects,
        highlight = highlight,
        shadow = shadow,
        innerShadow = innerShadow,
        layerBlock = layerBlock,
        exportedBackdrop = exportedBackdrop,
        onDrawSurface = onDrawSurface,
    )
}
