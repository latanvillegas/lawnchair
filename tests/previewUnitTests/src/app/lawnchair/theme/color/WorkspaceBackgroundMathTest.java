package app.lawnchair.theme.color;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WorkspaceBackgroundMathTest {
    @Test
    public void amoledIsOpaqueAndZeroOpacityRevealsWallpaper() {
        assertEquals(0xff000000, WorkspaceBackgroundMath.withOpacity(0xff000000, 1f));
        assertEquals(0, WorkspaceBackgroundMath.withOpacity(0xff000000, 0f));
        assertEquals(0x80123456, WorkspaceBackgroundMath.withOpacity(0xff123456, 0.5f));
    }

    @Test
    public void opacityClampsAndPreservesCustomAlpha() {
        assertEquals(0x40123456, WorkspaceBackgroundMath.withOpacity(0x80123456, 0.5f));
        assertEquals(0x00123456, WorkspaceBackgroundMath.withOpacity(0xff123456, -1f));
        assertEquals(0xff123456, WorkspaceBackgroundMath.withOpacity(0xff123456, 2f));
        assertEquals(0xff123456, WorkspaceBackgroundMath.withOpacity(0xff123456, Float.NaN));
    }

    @Test
    public void opaqueBackgroundChoosesTextWithoutWallpaperInfluence() {
        assertFalse(WorkspaceBackgroundMath.prefersDarkText(0xff000000, 0xffffffff, true));
        assertTrue(WorkspaceBackgroundMath.prefersDarkText(0xffffffff, 0xff000000, false));
    }

    @Test
    public void partialOpacityUsesCompositeAndTransparentKeepsOriginalHints() {
        assertTrue(WorkspaceBackgroundMath.prefersDarkText(0x00000000, 0xff000000, true));
        assertFalse(WorkspaceBackgroundMath.prefersDarkText(0x00ffffff, 0xffffffff, false));
        assertFalse(WorkspaceBackgroundMath.prefersDarkText(0xe6000000, 0xffffffff, true));
        assertTrue(WorkspaceBackgroundMath.prefersDarkText(0xe6ffffff, 0xff000000, false));
    }
}
