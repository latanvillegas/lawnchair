package app.lawnchair.theme

import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import app.lawnchair.theme.color.ColorOption
import com.android.launcher3.LauncherRootView
import com.android.launcher3.LauncherState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class WorkspaceBackgroundIntegrationTest {
    @Test
    fun fixedBlackAndWallpaperRoundTripThroughExistingColorOption() {
        val black = ColorOption.CustomColor(Color.BLACK)
        assertEquals("custom|#ff000000", black.toString())
        assertEquals(black, ColorOption.fromString(black.toString()))
        assertSame(ColorOption.Default, ColorOption.fromString(ColorOption.Default.toString()))
        assertSame(ColorOption.SystemAccent, ColorOption.fromString(ColorOption.SystemAccent.toString()))
        assertEquals(true, black.isPureThemeEndpoint)
        assertEquals(true, ColorOption.CustomColor(Color.WHITE).isPureThemeEndpoint)
        assertEquals(false, ColorOption.CustomColor(Color.RED).isPureThemeEndpoint)
    }

    @Test
    fun onlyHomeRelatedStatesRetainTheBackground() {
        listOf(
            LauncherState.NORMAL,
            LauncherState.SPRING_LOADED,
            LauncherState.EDIT_MODE,
            LauncherState.HINT_STATE,
            LauncherState.HINT_STATE_TWO_BUTTON,
        ).forEach { assertEquals(1f, LauncherRootView.workspaceBackgroundProgressForState(it), 0f) }
        listOf(
            LauncherState.ALL_APPS,
            LauncherState.OVERVIEW,
            LauncherState.OVERVIEW_MODAL_TASK,
            LauncherState.OVERVIEW_SPLIT_SELECT,
            LauncherState.QUICK_SWITCH_FROM_HOME,
            LauncherState.BACKGROUND_APP,
        ).forEach { assertEquals(0f, LauncherRootView.workspaceBackgroundProgressForState(it), 0f) }
    }
}
