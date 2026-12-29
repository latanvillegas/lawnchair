package app.lawnchair.theme

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import app.lawnchair.theme.color.ColorOption
import app.lawnchair.theme.color.MonetColorSchemeCompat
import app.lawnchair.theme.color.tokens.ColorTokens
import app.lawnchair.util.resolveAllAppsBaseColor
import com.android.launcher3.R
import com.android.launcher3.util.Themes
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class AmoledThemeTest {

    @Test
    fun darkComposeSurfacesAreBlackWithoutChangingAccents() {
        val original = darkColorScheme(primary = Color.Yellow, secondary = Color.Cyan)
        val scheme = original.withAmoledSurfaces(isDark = true)

        listOf(
            scheme.background,
            scheme.surface,
            scheme.surfaceBright,
            scheme.surfaceDim,
            scheme.surfaceContainerHighest,
            scheme.surfaceContainerHigh,
            scheme.surfaceContainer,
            scheme.surfaceContainerLow,
            scheme.surfaceContainerLowest,
        ).forEach { assertEquals(Color.Black, it) }

        assertEquals(Color.Transparent, scheme.surfaceTint)
        assertEquals(original.primary, scheme.primary)
        assertEquals(original.secondary, scheme.secondary)
        assertEquals(original.onSurface, scheme.onSurface)
        assertEquals(original.surfaceVariant, scheme.surfaceVariant)
        assertEquals(original.outlineVariant, scheme.outlineVariant)
    }

    @Test
    fun lightComposeSurfacesAreWhiteWithoutChangingAccents() {
        val original = lightColorScheme(primary = Color.Yellow, secondary = Color.Cyan)
        val scheme = original.withAmoledSurfaces(isDark = false)
        listOf(
            scheme.background, scheme.surface, scheme.surfaceBright, scheme.surfaceDim,
            scheme.surfaceContainerHighest, scheme.surfaceContainerHigh, scheme.surfaceContainer,
            scheme.surfaceContainerLow, scheme.surfaceContainerLowest,
        ).forEach { assertEquals(Color.White, it) }
        assertEquals(Color.Transparent, scheme.surfaceTint)
        assertEquals(original.primary, scheme.primary)
        assertEquals(original.secondary, scheme.secondary)
        assertEquals(original.onSurface, scheme.onSurface)
        assertEquals(original.surfaceVariant, scheme.surfaceVariant)
        assertEquals(original.outlineVariant, scheme.outlineVariant)
    }

    @Test
    fun launcherDarkVariantsUseBlackBackgroundTokens() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scheme = MonetColorSchemeCompat(0xff007fff.toInt())
        val darkModes = listOf(UiColorMode.Dark, UiColorMode.Dark_DarkText, UiColorMode.Dark_DarkPrimaryColor)
        val backgrounds = listOf(
            ColorTokens.Surface,
            ColorTokens.SurfaceContainerLow,
            ColorTokens.SurfaceContainerHighest,
            ColorTokens.SurfaceDimColor,
            ColorTokens.SurfaceBrightColor,
            ColorTokens.ColorBackground,
            ColorTokens.ColorBackgroundFloating,
            ColorTokens.ColorPrimary,
            ColorTokens.AllAppsHeaderProtectionColor,
            ColorTokens.FolderBackgroundColor,
            ColorTokens.PopupColorPrimary,
            ColorTokens.PopupColorSecondary,
            ColorTokens.PopupShadeFirst,
            ColorTokens.PopupShadeSecond,
            ColorTokens.PopupShadeThird,
            ColorTokens.OverviewScrimColor,
            ColorTokens.BottomSheetBackgroundColorBlurFallback,
        )

        darkModes.forEach { mode ->
            backgrounds.forEach { token ->
                assertEquals(Color.Black.toArgb(), token.resolveColor(context, scheme, mode))
            }
            assertEquals(0x66000000, ColorTokens.AllAppsScrimColor.resolveColor(context, scheme, mode))
            assertEquals(0x51000000, ColorTokens.shade_panel_fg_color.resolveColor(context, scheme, mode))
            assertEquals(0x51000000, ColorTokens.shade_panel_bg_color.resolveColor(context, scheme, mode))
            assertEquals(
                ColorTokens.Accent1_100.resolveColor(context, scheme, mode),
                ColorTokens.ColorAccent.resolveColor(context, scheme, mode),
            )
        }

        backgrounds.forEach { token ->
            assertEquals(Color.White.toArgb(), token.resolveColor(context, scheme, UiColorMode.Light))
        }
    }

    @Test
    fun drawerSystemColorFollowsThemeAndPreservesExplicitColors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fallback = Color.White.toArgb()
        assertEquals(Color.Black.toArgb(), resolveAllAppsBaseColor(context, ColorOption.SystemAccent, fallback, true))
        assertEquals(Color.Black.toArgb(), resolveAllAppsBaseColor(context, ColorOption.Default, fallback, true))
        assertEquals(fallback, resolveAllAppsBaseColor(context, ColorOption.Default, fallback, false))
        val custom = ColorOption.CustomColor(0xff336699)
        assertEquals(custom.color, resolveAllAppsBaseColor(context, custom, fallback, true))
        assertEquals(custom.color, resolveAllAppsBaseColor(context, custom, fallback, false))
        assertEquals(Color.White.toArgb(), resolveAllAppsBaseColor(context, ColorOption.SystemAccent, Color.Red.toArgb(), false))
    }

    @Test
    fun xmlDarkVariantsUseBlackBackgrounds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        listOf(
            R.style.AppTheme_Dark,
            R.style.AppTheme_Dark_DarkText,
            R.style.AppTheme_Dark_DarkMainColor,
        ).forEach { style ->
            val themed = ContextThemeWrapper(context, style)
            assertEquals(Color.Black.toArgb(), Themes.getAttrColor(themed, android.R.attr.colorBackground))
            assertEquals(Color.Black.toArgb(), Themes.getAttrColor(themed, android.R.attr.colorBackgroundFloating))
        }
        listOf(R.style.AppTheme, R.style.AppTheme_DarkText, R.style.AppTheme_DarkMainColor).forEach { style ->
            val themed = ContextThemeWrapper(context, style)
            assertEquals(Color.White.toArgb(), Themes.getAttrColor(themed, android.R.attr.colorBackground))
            assertEquals(Color.White.toArgb(), Themes.getAttrColor(themed, android.R.attr.colorBackgroundFloating))
        }
    }
}
