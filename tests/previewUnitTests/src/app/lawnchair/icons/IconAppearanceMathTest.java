package app.lawnchair.icons;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import app.lawnchair.util.IconSizeFactor;
import app.lawnchair.util.SettingsSearchMatcher;

public class IconAppearanceMathTest {
    @Test
    public void neutralColorPreservesAllChannels() {
        assertEquals(0xb41e3c5a, IconAppearanceMath.labelColor(0xb41e3c5a, 1f, 1f, 1f));
    }

    @Test
    public void opacityAndVisibilityComposeAndBrightnessClamps() {
        assertEquals(0x40964bff, IconAppearanceMath.labelColor(0xff6432c8, 1.5f, 0.5f, 0.5f));
        assertEquals(0x00ffffff, IconAppearanceMath.labelColor(0xffffffff, 1f, 1f, 0f));
    }

    @Test
    public void invalidAndOutOfRangeFactorsAreNormalized() {
        assertEquals(1f, IconAppearanceMath.normalize(Float.NaN, 0f, 1.5f), 0f);
        assertEquals(1f, IconAppearanceMath.normalize(Float.POSITIVE_INFINITY, 0.3f, 1f), 0f);
        assertEquals(0.5f, IconAppearanceMath.normalize(-2f, 0.5f, 1.5f), 0f);
        assertEquals(1.5f, IconAppearanceMath.normalize(4f, 0.5f, 1.5f), 0f);
        assertEquals(2.6f, IconSizeFactor.normalize(3f), 0f);
        assertEquals(208, IconSizeFactor.scale(80, 2.6f));
    }

    @Test
    public void spacingNeverBecomesNegative() {
        assertEquals(15, IconAppearanceMath.spacing(10, 1.5f));
        assertEquals(0, IconAppearanceMath.spacing(-10, 1f));
    }
    @Test
    public void enlargedDrawerRecoversMarginWithoutClipping() {
        int desired = IconSizeFactor.scale(80, 2f);
        IconSizeFactor.DrawerInsets fitted = IconSizeFactor.fitDrawerInsets(1200, 6, desired, 200, 80, 80);
        assertEquals(160, desired);
        assertEquals(40, fitted.getMargin());
        assertEquals(desired, (1200 - fitted.getMargin() * 2 - fitted.getLeft() - fitted.getRight()) / 6);
        IconSizeFactor.DrawerInsets small = IconSizeFactor.fitDrawerInsets(600, 6, desired, 40, 30, 30);
        assertEquals(0, small.getMargin() + small.getLeft() + small.getRight());
        int large = IconSizeFactor.scale(80, 2.6f);
        IconSizeFactor.DrawerInsets tablet = IconSizeFactor.fitDrawerInsets(1600, 6, large, 200, 80, 80);
        assertEquals(large, (1600 - tablet.getMargin() * 2 - tablet.getLeft() - tablet.getRight()) / 6);
    }

    @Test
    public void workspaceEnlargementUsesExactSpaceInsteadOfDiscreteIconSteps() {
        assertEquals(160, IconSizeFactor.fitWorkspaceIcon(160, 180, 200, 20));
        assertEquals(140, IconSizeFactor.fitWorkspaceIcon(160, 140, 200, 20));
        assertEquals(130, IconSizeFactor.fitWorkspaceIcon(160, 180, 150, 20));
        assertEquals(208, IconSizeFactor.fitWorkspaceIcon(208, 240, 260, 30));
    }
    @Test
    public void settingsSearchMatchesLocalizedTitlesAndSections() {
        assertEquals(true, SettingsSearchMatcher.matches("TAMANO CAJON", "Tamaño de los iconos", "Cajón de aplicaciones"));
        assertEquals(true, SettingsSearchMatcher.matches("saturacion iconos", "Saturación de los iconos", "Pantalla de inicio"));
        assertEquals(true, SettingsSearchMatcher.matches("fondo inicio", "Color de fondo de inicio", "Pantalla de inicio"));
        assertEquals(true, SettingsSearchMatcher.matches("opacidad fondo inicio", "Opacidad del fondo de inicio", "Pantalla de inicio"));
        assertEquals(true, SettingsSearchMatcher.matches("amoled", "Negro AMOLED (#000000)", "Pantalla de inicio"));
        assertEquals(true, SettingsSearchMatcher.matches("brightness drawer", "Icon brightness", "App drawer"));
        assertEquals(false, SettingsSearchMatcher.matches("brightness home", "Icon brightness", "App drawer"));
        assertEquals(false, SettingsSearchMatcher.matches("  ", "Icon brightness", "App drawer"));
        assertEquals(false, SettingsSearchMatcher.matches("!!!", "Icon brightness", "App drawer"));
    }
}
