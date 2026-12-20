package app.lawnchair.ui.preferences.components.colorpreference

import androidx.annotation.StringRes
import androidx.datastore.preferences.core.Preferences
import app.lawnchair.theme.color.ColorOption
import com.patrykmichalik.opto.domain.Preference

data class ColorPreferenceModel(
    val prefObject: Preference<ColorOption, String, Preferences.Key<String>>,
    @StringRes val labelRes: Int,
    val dynamicEntries: List<ColorPreferenceEntry<ColorOption>>,
    val fixedCustomColors: Boolean = false,
) {
    val staticEntries: List<ColorPreferenceEntry<ColorOption>>
        get() = if (fixedCustomColors) staticColors.map { exactEntry(it.value) } else staticColors

    fun entryFor(option: ColorOption): ColorPreferenceEntry<ColorOption> =
        dynamicEntries.firstOrNull { it.value == option }
            ?: if (fixedCustomColors) exactEntry(option) else option.colorPreferenceEntry

    private fun exactEntry(option: ColorOption): ColorPreferenceEntry<ColorOption> {
        val entry = option.colorPreferenceEntry
        return if (option is ColorOption.CustomColor) {
            ColorPreferenceEntry(option, entry.label, { option.color }, { option.color })
        } else {
            entry
        }
    }
}
