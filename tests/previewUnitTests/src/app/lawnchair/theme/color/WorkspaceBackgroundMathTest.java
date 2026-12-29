package app.lawnchair.theme.color;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WorkspaceBackgroundMathTest {
    @Test
    public void amoledIsOpaqueAndZeroOpacityRevealsWallpaper() {
        assertEquals(0xff000000, WorkspaceBackgroundMath.pureThemeColor(true));
        assertEquals(0xffffffff, WorkspaceBackgroundMath.pureThemeColor(false));
        assertEquals(0xff000000, WorkspaceBackgroundMath.withOpacity(0xff000000, 1f));
        assertEquals(0, WorkspaceBackgroundMath.withOpacity(0xff000000, 0f));
        assertEquals(0x80123456, WorkspaceBackgroundMath.withOpacity(0xff123456, 0.5f));
        // Same endpoints mean open, close, and cancelled drawer gestures cannot reveal wallpaper.
        float home = WorkspaceBackgroundMath.transitionProgressForState(0xff000000, true, false);
        float drawer = WorkspaceBackgroundMath.transitionProgressForState(0xff000000, false, true);
        assertEquals(1f, home, 0f);
        assertEquals(1f, drawer, 0f);
        for (int frame = 0; frame <= 100; frame++) {
            float progress = home + (drawer - home) * frame / 100f;
            assertEquals(0xff000000, WorkspaceBackgroundMath.withOpacity(0xff000000, progress));
        }
        assertEquals(1f, WorkspaceBackgroundMath.transitionProgressForState(0xffffffff, true, false), 0f);
        assertEquals(1f, WorkspaceBackgroundMath.transitionProgressForState(0xffffffff, false, true), 0f);
        assertEquals(0f, WorkspaceBackgroundMath.transitionProgressForState(0xffffffff, false, false), 0f);
        // Recents and other states continue using the original fade.
        assertEquals(0f, WorkspaceBackgroundMath.transitionProgressForState(0xff000000, false, false), 0f);
        // Explicit translucent, transparent and other custom backgrounds keep their original behavior.
        assertEquals(0f, WorkspaceBackgroundMath.transitionProgressForState(0x80000000, false, true), 0f);
        assertEquals(0f, WorkspaceBackgroundMath.transitionProgressForState(0x00000000, false, true), 0f);
        assertEquals(0f, WorkspaceBackgroundMath.transitionProgressForState(0xff123456, false, true), 0f);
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
