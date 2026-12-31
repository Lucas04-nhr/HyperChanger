package top.lucas04.hyperchanger.liquidglass

/** Floating navigation corner adjustment. */
object NavigationCornerSettings {
    const val MIN = -96
    const val MAX = 0
    data class Settings(val enabled: Boolean = false, val value: Int = 0) {
        val radiusFactor: Float get() = if (enabled) 1f + value.coerceIn(MIN, MAX) / 96f else 1f
    }
    fun supports(style: NavigationStyle): Boolean = NavigationScaleSettings.supports(style)
}
