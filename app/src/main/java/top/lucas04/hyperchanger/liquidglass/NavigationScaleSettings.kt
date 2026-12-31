package top.lucas04.hyperchanger.liquidglass

/** Floating navigation dimensions; integer hundredths preserve 0.01% precision. */
object NavigationScaleSettings {
    const val MIN = -10000
    const val MAX = 10000

    data class Settings(
        val widthEnabled: Boolean = false,
        val widthHundredths: Int = 0,
        val heightEnabled: Boolean = false,
        val heightHundredths: Int = 0,
    ) {
        val widthFactor: Float get() = factor(widthEnabled, widthHundredths)
        val heightFactor: Float get() = factor(heightEnabled, heightHundredths)
    }

    fun supports(style: NavigationStyle): Boolean = style == NavigationStyle.LIQUID_GLASS ||
        style == NavigationStyle.HYPER_OS_FLOATING || style == NavigationStyle.HARMONY_OS_FLOATING
    private fun factor(enabled: Boolean, value: Int): Float = if (enabled) 1f + value.coerceIn(MIN, MAX) / 10000f else 1f
}
