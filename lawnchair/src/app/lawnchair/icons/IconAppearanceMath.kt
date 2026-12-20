package app.lawnchair.icons

import kotlin.math.roundToInt

/** The platform-independent portion of the actual appearance renderer. */
object IconAppearanceMath {
    @JvmStatic
    fun normalize(value: Float, min: Float, max: Float): Float =
        if (value.isFinite()) value.coerceIn(min, max) else 1f

    @JvmStatic
    fun labelColor(argb: Int, brightness: Float, opacity: Float, visibility: Float): Int {
        fun channel(shift: Int) = (((argb ushr shift) and 255) * brightness).roundToInt().coerceIn(0, 255)
        val alpha = (((argb ushr 24) and 255) * opacity * visibility).roundToInt().coerceIn(0, 255)
        return (alpha shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    @JvmStatic
    fun spacing(base: Int, factor: Float): Int = (base * factor).roundToInt().coerceAtLeast(0)
}
