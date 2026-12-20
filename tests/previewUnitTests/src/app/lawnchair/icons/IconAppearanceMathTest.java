package app.lawnchair.icons;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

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
    }

    @Test
    public void spacingNeverBecomesNegative() {
        assertEquals(15, IconAppearanceMath.spacing(10, 1.5f));
        assertEquals(0, IconAppearanceMath.spacing(-10, 1f));
    }
}
