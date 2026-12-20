package app.lawnchair.util

import kotlin.math.roundToInt

/** Shared limits for icon-size preferences, including imported or restored values. */
object IconSizeFactor {
    val range = 0.5f..2.6f

    @JvmStatic
    fun normalize(factor: Float): Float = if (factor.isFinite()) {
        factor.coerceIn(range)
    } else {
        1f
    }

    @JvmStatic
    fun scale(baseSize: Int, factor: Float): Int =
        (baseSize.coerceAtLeast(1) * normalize(factor)).roundToInt().coerceAtLeast(1)

    data class DrawerInsets(val margin: Int, val left: Int, val right: Int)

    /**
     * Prefer the requested enlarged icon over automatic tablet centering when it fits the
     * display. Reduce derived insets only as much as needed; never change the stored preference.
     */
    @JvmStatic
    fun fitDrawerInsets(width: Int, columns: Int, requested: Int, margin: Int, left: Int, right: Int): DrawerInsets {
        val available = width.coerceAtLeast(1).toLong()
        val count = columns.coerceAtLeast(1).toLong()
        val budget = (available - count * requested.coerceAtLeast(1)).coerceAtLeast(0)
        val safeLeft = left.coerceAtLeast(0).toLong()
        val safeRight = right.coerceAtLeast(0).toLong()
        val sidePadding = safeLeft + safeRight
        val fittedMargin = minOf(margin.coerceAtLeast(0).toLong(), ((budget - sidePadding).coerceAtLeast(0)) / 2)
        val remaining = budget - fittedMargin * 2
        if (sidePadding <= remaining) return DrawerInsets(fittedMargin.toInt(), safeLeft.toInt(), safeRight.toInt())
        val fittedLeft = (remaining * safeLeft / sidePadding).toInt()
        return DrawerInsets(fittedMargin.toInt(), fittedLeft, (remaining - fittedLeft).toInt())
    }

    /** Exact geometric fit, independent of AOSP's predefined icon-size steps. */
    @JvmStatic
    fun fitWorkspaceIcon(requested: Int, cellWidth: Int, cellHeight: Int, labelHeight: Int): Int =
        minOf(requested, cellWidth, cellHeight - labelHeight.coerceAtLeast(0)).coerceAtLeast(1)
}
