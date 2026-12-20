package app.lawnchair.icons

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.preferences2.firstCached
import app.lawnchair.theme.color.ColorOption
import com.android.launcher3.BubbleTextView
import com.android.launcher3.LauncherSettings
import com.android.launcher3.Utilities
import com.android.launcher3.graphics.PreloadIconDrawable
import com.android.launcher3.icons.FastBitmapDrawable
import com.android.launcher3.icons.PlaceHolderIconDrawable
import com.android.launcher3.model.data.ItemInfo
import kotlin.math.roundToInt

/** Render-only appearance. Never mutates cached icons, source bitmap pixels or icon state. */
data class IconAppearance(
    val brightness: Float = 1f,
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val opacity: Float = 1f,
    val labelBrightness: Float = 1f,
    val labelOpacity: Float = 1f,
    val labelSpacing: Float = 1f,
    val labelWeight: Int = 0,
    val labelShadow: Int = 0,
    val labelColor: Int? = null,
) {
    val hasIconChanges: Boolean
        get() = brightness != 1f || saturation != 1f || contrast != 1f || opacity != 1f

    fun hasLabelColorChanges(): Boolean = labelBrightness != 1f || labelOpacity != 1f || labelColor != null

    private val layerPaint: Paint? by lazy(LazyThreadSafetyMode.NONE) {
        if (!hasIconChanges) null else Paint().apply {
            val matrix = ColorMatrix().apply { setSaturation(saturation) }
            val offset = 127.5f * (1f - contrast)
            matrix.postConcat(ColorMatrix(floatArrayOf(
                contrast * brightness, 0f, 0f, 0f, offset * brightness,
                0f, contrast * brightness, 0f, 0f, offset * brightness,
                0f, 0f, contrast * brightness, 0f, offset * brightness,
                0f, 0f, 0f, 1f, 0f,
            )))
            colorFilter = ColorMatrixColorFilter(matrix)
            alpha = (opacity * 255f).roundToInt()
        }
    }

    fun drawIcon(canvas: Canvas, icon: Drawable) {
        val paint = layerPaint
        // Download progress, archived/disabled appearance and profile badges retain their
        // native visual semantics. Notification dots are always drawn outside this layer.
        if (paint == null || icon is PreloadIconDrawable || icon is PlaceHolderIconDrawable ||
            icon is FastBitmapDrawable && (icon.isDisabled || icon.badge != null)
        ) {
            icon.draw(canvas)
            return
        }
        val bounds = icon.bounds
        if (bounds.isEmpty) {
            icon.draw(canvas)
            return
        }
        // Include the drawable's pressed/hover scale without creating a full-screen layer.
        val extraX = bounds.width() * 0.25f
        val extraY = bounds.height() * 0.25f
        val count = canvas.saveLayer(
            bounds.left - extraX, bounds.top - extraY,
            bounds.right + extraX, bounds.bottom + extraY, paint,
        )
        try {
            icon.draw(canvas)
        } finally {
            canvas.restoreToCount(count)
        }
    }

    fun modifyLabelColor(original: Int, visibility: Float): Int =
        IconAppearanceMath.labelColor(labelColor ?: original, labelBrightness, labelOpacity, visibility)

    fun spacing(base: Int): Int = IconAppearanceMath.spacing(base, labelSpacing)

    /** A compound drawable only; BubbleTextView.getIcon() still returns the original. */
    fun wrap(icon: Drawable): Drawable = if (hasIconChanges && icon is FastBitmapDrawable) {
        // DrawableWrapper.setDrawable synchronizes its child to the wrapper's initial empty
        // bounds. Snapshot before construction and restore the compound drawable's dimensions.
        val originalBounds = Rect(icon.bounds)
        object : DrawableWrapper(icon) {
            override fun draw(canvas: Canvas) = drawIcon(canvas, icon)
        }.apply { bounds = originalBounds }
    } else icon

    companion object {
        @JvmField val DEFAULT = IconAppearance()

        fun normalize(value: Float, min: Float, max: Float): Float =
            IconAppearanceMath.normalize(value, min, max)

        @JvmStatic
        fun forDisplay(context: Context, display: Int, item: ItemInfo?): IconAppearance {
            val prefs = PreferenceManager2.getInstance(context)
            val dock = item?.container == LauncherSettings.Favorites.CONTAINER_HOTSEAT ||
                item?.container == LauncherSettings.Favorites.CONTAINER_HOTSEAT_PREDICTION
            val group = when (display) {
                BubbleTextView.DISPLAY_WORKSPACE -> if (dock) prefs.dockIconAppearance else prefs.homeIconAppearance
                BubbleTextView.DISPLAY_ALL_APPS, BubbleTextView.DISPLAY_PREDICTION_ROW,
                BubbleTextView.DISPLAY_DRAWER_FOLDER -> prefs.drawerIconAppearance
                BubbleTextView.DISPLAY_FOLDER -> prefs.folderIconAppearance
                else -> return DEFAULT
            }
            val option = if (group == prefs.drawerIconAppearance) group.labelColor.firstCached(prefs) else ColorOption.Default
            val color = when (option) {
                ColorOption.Default -> null
                is ColorOption.CustomColor -> option.color
                else -> {
                    val entry = option.colorPreferenceEntry
                    if (Utilities.isDarkTheme(context)) entry.darkColor(context) else entry.lightColor(context)
                }
            }
            return IconAppearance(
                brightness = normalize(group.brightness.firstCached(prefs), 0.5f, 1.5f),
                saturation = normalize(group.saturation.firstCached(prefs), 0f, 1.5f),
                contrast = normalize(group.contrast.firstCached(prefs), 0.5f, 1.5f),
                opacity = normalize(group.opacity.firstCached(prefs), 0.3f, 1f),
                labelBrightness = normalize(group.labelBrightness.firstCached(prefs), 0.5f, 1.5f),
                labelOpacity = normalize(group.labelOpacity.firstCached(prefs), 0.3f, 1f),
                labelSpacing = normalize(group.labelSpacing.firstCached(prefs), 0.5f, 1.5f),
                labelWeight = group.labelWeight.firstCached(prefs).coerceIn(0, 2),
                labelShadow = group.labelShadow.firstCached(prefs).coerceIn(0, 2),
                labelColor = color,
            )
        }
    }
}
