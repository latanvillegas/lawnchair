package app.lawnchair.util

import kotlin.math.roundToInt

/** Shared limits for icon-size preferences, including imported or restored values. */
object IconSizeFactor {
    val range = 0.5f..2f

    @JvmStatic
    fun normalize(factor: Float): Float = if (factor.isFinite()) {
        factor.coerceIn(range)
    } else {
        1f
    }

    @JvmStatic
    fun scale(baseSize: Int, factor: Float): Int =
        (baseSize.coerceAtLeast(1) * normalize(factor)).roundToInt().coerceAtLeast(1)
}
