package app.lawnchair.theme.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PureRgbAccentTest {

    @Test
    fun purePresetsKeepTheirExactArgbValues() {
        val presets = listOf(
            ColorOption.PureRed to 0xFFFF0000.toInt(),
            ColorOption.PureGreen to 0xFF00FF00.toInt(),
            ColorOption.PureBlue to 0xFF0000FF.toInt(),
            ColorOption.PureCyan to 0xFF00FFFF.toInt(),
            ColorOption.PureYellow to 0xFFFFFF00.toInt(),
            ColorOption.PureMagenta to 0xFFFF00FF.toInt(),
        )

        presets.forEach { (preset, expected) ->
            assertEquals(expected, preset.pureRgbAccent)
            assertEquals(expected, ColorOption.CustomColor(expected).pureRgbAccent)
        }
    }

    @Test
    fun nonPureColorsDoNotOptIn() {
        val options = listOf(
            ColorOption.SystemAccent,
            ColorOption.PureBlack,
            ColorOption.PureWhite,
            ColorOption.Default,
            ColorOption.LawnchairBlue,
            ColorOption.CustomColor(0xFFF32020),
            ColorOption.CustomColor(0xFF00BAD6),
            ColorOption.CustomColor(0xFFFE0000),
            ColorOption.CustomColor(0x8000FFFF),
            ColorOption.CustomColor(0xFF000000),
            ColorOption.CustomColor(0xFFFFFFFF),
        )

        options.forEach { assertNull(it.pureRgbAccent) }
    }
}
