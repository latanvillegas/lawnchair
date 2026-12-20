package app.lawnchair.ui.preferences.destinations

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import app.lawnchair.ui.preferences.navigation.AppDrawer
import app.lawnchair.ui.preferences.navigation.General
import app.lawnchair.ui.preferences.navigation.GeneralAdvancedIcons
import app.lawnchair.ui.preferences.navigation.HomeScreen
import app.lawnchair.ui.preferences.navigation.Quickstep
import com.android.launcher3.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class SettingsSearchIndexTest {
    @Test
    fun matchesWordsAcrossTitleAndSectionIgnoringCaseAndAccents() {
        assertThat(SettingsSearchIndex.matches("TAMANO CAJON", "Tamaño de los iconos", "Cajón de aplicaciones")).isTrue()
        assertThat(SettingsSearchIndex.matches("saturacion iconos", "Saturación de los iconos", "Pantalla de inicio")).isTrue()
        assertThat(SettingsSearchIndex.matches("brightness drawer", "Icon brightness", "App drawer")).isTrue()
        assertThat(SettingsSearchIndex.matches("brightness home", "Icon brightness", "App drawer")).isFalse()
        assertThat(SettingsSearchIndex.matches("  ", "Icon brightness", "App drawer")).isFalse()
    }

    @Test
    fun indexUsesRealRoutesAndHidesUnavailableSections() {
        val all = SettingsSearchIndex.entries(showDrawer = true, showRecents = true)
        val sizes = all.filter { it.title == R.string.icon_sizes }.map { it.root }
        assertThat(sizes).containsExactly(HomeScreen, AppDrawer)
        assertThat(all.any { it.root == General && it.destination == GeneralAdvancedIcons }).isTrue()
        val restricted = SettingsSearchIndex.entries(showDrawer = false, showRecents = false)
        assertThat(restricted.any { it.root == AppDrawer || it.root == Quickstep }).isFalse()
    }
}
