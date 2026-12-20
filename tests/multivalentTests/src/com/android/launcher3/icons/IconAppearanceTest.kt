package com.android.launcher3.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import app.lawnchair.icons.IconAppearance
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class IconAppearanceTest {
    @Test
    fun neutralStyleDoesNotChangeColorOrWrapDrawable() {
        val style = IconAppearance.DEFAULT
        val color = Color.argb(180, 30, 60, 90)
        val drawable = ColorDrawable(color)
        assertThat(style.hasIconChanges).isFalse()
        assertThat(style.hasLabelColorChanges()).isFalse()
        assertThat(style.modifyLabelColor(color, 1f)).isEqualTo(color)
        assertThat(style.wrap(drawable)).isSameInstanceAs(drawable)
        assertThat(style.spacing(12)).isEqualTo(12)
    }

    @Test
    fun labelOpacityComposesWithExistingVisibility() {
        val style = IconAppearance(labelBrightness = 1.5f, labelOpacity = 0.5f)
        val result = style.modifyLabelColor(Color.rgb(100, 50, 200), 0.5f)
        assertThat(Color.alpha(result)).isEqualTo(64)
        assertThat(Color.red(result)).isEqualTo(150)
        assertThat(Color.green(result)).isEqualTo(75)
        assertThat(Color.blue(result)).isEqualTo(255)
        assertThat(Color.alpha(style.modifyLabelColor(Color.WHITE, 0f))).isEqualTo(0)
    }

    @Test
    fun restoredFactorsClampSafely() {
        assertThat(IconAppearance.normalize(Float.NaN, 0f, 1.5f)).isEqualTo(1f)
        assertThat(IconAppearance.normalize(Float.POSITIVE_INFINITY, 0.3f, 1f)).isEqualTo(1f)
        assertThat(IconAppearance.normalize(-2f, 0.5f, 1.5f)).isEqualTo(0.5f)
        assertThat(IconAppearance.normalize(4f, 0.5f, 1.5f)).isEqualTo(1.5f)
        assertThat(IconAppearance(labelSpacing = 1.5f).spacing(10)).isEqualTo(15)
    }

    @Test
    fun saturationWrapperRetainsBoundsAndDrawsVisibleGrayscalePixels() {
        val input = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        val output = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        try {
            input.eraseColor(Color.RED)
            val icon = FastBitmapDrawable(input).apply { bounds = Rect(2, 2, 14, 14) }
            val wrapper = IconAppearance(saturation = 0f).wrap(icon)
            assertThat(wrapper.bounds).isEqualTo(Rect(2, 2, 14, 14))
            assertThat(icon.bounds).isEqualTo(wrapper.bounds)
            wrapper.draw(Canvas(output))
            val pixel = output.getPixel(8, 8)
            assertThat(Color.alpha(pixel)).isEqualTo(255)
            assertThat(Color.red(pixel)).isGreaterThan(0)
            assertThat(Color.red(pixel)).isEqualTo(Color.green(pixel))
            assertThat(Color.green(pixel)).isEqualTo(Color.blue(pixel))
            assertThat(input.getPixel(4, 4)).isEqualTo(Color.RED)
        } finally {
            input.recycle()
            output.recycle()
        }
    }

    @Test
    fun renderingChangesPixelsWithoutMutatingSourceDrawable() {
        val drawable = ColorDrawable(Color.rgb(100, 80, 60)).apply { setBounds(0, 0, 8, 8) }
        val output = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            IconAppearance(brightness = 0.5f, opacity = 0.5f).drawIcon(canvas, drawable)
            val pixel = output.getPixel(4, 4)
            assertThat(Color.alpha(pixel)).isIn(127..129)
            assertThat(Color.red(pixel)).isIn(49..51)
            assertThat(Color.green(pixel)).isIn(39..41)
            assertThat(Color.blue(pixel)).isIn(29..31)
            assertThat(drawable.color).isEqualTo(Color.rgb(100, 80, 60))
            assertThat(drawable.alpha).isEqualTo(255)
        } finally {
            output.recycle()
        }
    }
}
