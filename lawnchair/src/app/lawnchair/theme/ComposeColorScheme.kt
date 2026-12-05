package app.lawnchair.theme

import androidx.annotation.FloatRange
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.core.graphics.ColorUtils
import androidx.core.math.MathUtils
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Set the luminance(tone) of this color. Chroma may decrease because chroma has a different maximum
 * for any given hue and luminance.
 *
 * @param newLuminance 0 <= newLuminance <= 100; invalid values are corrected.
 */
internal fun Color.setLuminance(@FloatRange(from = 0.0, to = 100.0) newLuminance: Float): Color {
    if ((newLuminance < 0.0001) or (newLuminance > 99.9999)) {
        // aRGBFromLstar() from monet ColorUtil.java
        val y = 100 * labInvf((newLuminance + 16) / 116)
        val component = delinearized(y)
        return Color(
            /* red = */
            component,
            /* green = */
            component,
            /* blue = */
            component,
        )
    }

    val sLAB = this.convert(ColorSpaces.CieLab)
    return Color(
        /* luminance = */
        newLuminance,
        /* a = */
        sLAB.component2(),
        /* b = */
        sLAB.component3(),
        colorSpace = ColorSpaces.CieLab,
    )
        .convert(ColorSpaces.Srgb)
}

/** Helper method from monet ColorUtils.java */
private fun labInvf(ft: Float): Float {
    val e = 216f / 24389f
    val kappa = 24389f / 27f
    val ft3 = ft * ft * ft
    return if (ft3 > e) {
        ft3
    } else {
        (116 * ft - 16) / kappa
    }
}

/**
 * Helper method from monet ColorUtils.java
 *
 * Delinearizes an RGB component.
 *
 * @param rgbComponent 0.0 <= rgb_component <= 100.0, represents linear R/G/B channel
 * @return 0 <= output <= 255, color channel converted to regular RGB space
 */
private fun delinearized(rgbComponent: Float): Int {
    val normalized = rgbComponent / 100
    val delinearized =
        if (normalized <= 0.0031308) {
            normalized * 12.92
        } else {
            1.055 * normalized.toDouble().pow(1.0 / 2.4) - 0.055
        }
    return MathUtils.clamp((delinearized * 255.0).roundToInt(), 0, 255)
}

/**
 * Pure RGB accent overrides Monet's shaded accent roles only for explicit RGB presets.
 * Neutral surfaces remain pure black/white; foregrounds use whichever gives better contrast.
 */
@Composable
fun dev.kdrag0n.monet.theme.ColorScheme.toComposeColorScheme(
    isDark: Boolean,
    pureAccent: Int? = null,
): ColorScheme = remember(this, isDark, pureAccent) {
    val vivid = pureAccent?.let(::Color)
    val onVivid = pureAccent?.let {
        if (ColorUtils.calculateLuminance(it) > 0.179) Color.Black else Color.White
    }

    val neutral4 = neutral(40).setLuminance(4f)
    val neutral6 = neutral(40).setLuminance(6f)
    val neutral12 = neutral(40).setLuminance(12f)
    val neutral17 = neutral(40).setLuminance(17f)
    val neutral22 = neutral(40).setLuminance(22f)
    val neutral24 = neutral(40).setLuminance(24f)
    val neutral87 = neutral(40).setLuminance(87f)
    val neutral92 = neutral(40).setLuminance(92f)
    val neutral94 = neutral(40).setLuminance(94f)
    val neutral96 = neutral(40).setLuminance(96f)
    val neutral98 = neutral(40).setLuminance(98f)

    if (isDark) {
        val scheme = darkColorScheme(
            primary = (vivid ?: primary(80)),
            onPrimary = (onVivid ?: primary(20)),
            primaryContainer = (vivid ?: primary(30)),
            onPrimaryContainer = (onVivid ?: primary(90)),
            inversePrimary = (vivid ?: primary(40)),
            secondary = (vivid ?: secondary(80)),
            onSecondary = (onVivid ?: secondary(20)),
            secondaryContainer = (vivid ?: secondary(30)),
            onSecondaryContainer = (onVivid ?: secondary(90)),
            tertiary = (vivid ?: tertiary(80)),
            onTertiary = (onVivid ?: tertiary(20)),
            background = Color.Black,
            onBackground = Color.White,
            surface = Color.Black,
            onSurface = Color.White,
            surfaceVariant = Color.Black,
            onSurfaceVariant = Color.White,
            inverseSurface = neutral(90),
            inverseOnSurface = neutral(20),
            outline = neutralVariant(60),
            outlineVariant = neutralVariant(30),
            scrim = neutral(0),
            surfaceBright = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerHighest = Color.Black,
            surfaceContainerHigh = Color.Black,
            surfaceContainer = Color.Black,
            surfaceContainerLow = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceTint = if (vivid != null) Color.Black else primary(80),
        )
        if (vivid != null && onVivid != null) {
            scheme.copy(tertiaryContainer = vivid, onTertiaryContainer = onVivid)
        } else {
            scheme
        }
    } else {
        lightColorScheme(
            primary = (vivid ?: primary(40)),
            onPrimary = (onVivid ?: primary(100)),
            primaryContainer = (vivid ?: primary(90)),
            onPrimaryContainer = (onVivid ?: primary(10)),
            inversePrimary = (vivid ?: primary(80)),
            secondary = (vivid ?: secondary(40)),
            onSecondary = (onVivid ?: secondary(100)),
            secondaryContainer = (vivid ?: secondary(90)),
            onSecondaryContainer = (onVivid ?: secondary(10)),
            tertiary = (vivid ?: tertiary(40)),
            onTertiary = (onVivid ?: tertiary(100)),
            tertiaryContainer = (vivid ?: tertiary(90)),
            onTertiaryContainer = (onVivid ?: tertiary(10)),
            background = Color.White,
            onBackground = Color.Black,
            surface = Color.White,
            onSurface = Color.Black,
            surfaceVariant = Color.White,
            onSurfaceVariant = Color.Black,
            inverseSurface = neutral(20),
            inverseOnSurface = neutral(95),
            outline = neutralVariant(50),
            outlineVariant = neutralVariant(80),
            scrim = neutral(0),
            surfaceBright = Color.White,
            surfaceDim = Color.White,
            surfaceContainerHighest = Color.White,
            surfaceContainerHigh = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceTint = if (vivid != null) Color.White else primary(40),
        )
    }
}
