package top.lucas04.hyperchanger.liquidglass

/** Shared recipe multipliers; 100 preserves the renderer's original per-style defaults. */
data class NavigationMaterial(
    val blur: Int = 100,
    val opacity: Int = 100,
    val refraction: Int = 100,
    val thickness: Int = 100,
    val highlight: Int = 100,
    val dispersion: Boolean? = null,
    val selectionOpacity: Int = 100,
    val pressBoost: Int = 100,
) {
    fun alpha(original: Float): Float = (original * opacity / 100f).coerceIn(0f, 1f)
    fun light(original: Float): Float = (original * highlight / 100f).coerceIn(0f, 1f)
}

object NavigationMaterialSettings {
    fun defaults(style: NavigationStyle): NavigationMaterial = when (style) {
        NavigationStyle.HYPER_OS_FLOATING -> NavigationMaterial(
            blur = 244, opacity = 42, refraction = 0, thickness = 0,
            highlight = 160, selectionOpacity = 169, dispersion = false,
        )
        NavigationStyle.HARMONY_OS_FLOATING -> NavigationMaterial(
            blur = 160, opacity = 110, refraction = 61, thickness = 140,
            highlight = 155, dispersion = true,
        )
        else -> NavigationMaterial()
    }
}
