package app.lawnchair.ui.preferences.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.ui.preferences.components.colorpreference.ColorPreference
import app.lawnchair.ui.preferences.components.controls.ClickablePreference
import app.lawnchair.ui.preferences.components.controls.ListPreference
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import app.lawnchair.ui.preferences.components.controls.SliderPreference
import app.lawnchair.ui.preferences.components.layout.ExpandAndShrink
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import com.android.launcher3.R

@Composable
fun IconAppearancePreferences(
    style: PreferenceManager2.IconAppearancePreferences,
    showLabels: Boolean,
    allowLabelColor: Boolean = false,
) {
    PreferenceGroup(heading = stringResource(R.string.icon_appearance)) {
        SliderPreference(
            label = stringResource(R.string.icon_brightness),
            adapter = style.brightness.getAdapter(),
            valueRange = 0.5f..1.5f,
            step = 0.05f,
            showAsPercentage = true,
        )
        SliderPreference(
            label = stringResource(R.string.icon_saturation),
            adapter = style.saturation.getAdapter(),
            valueRange = 0f..1.5f,
            step = 0.05f,
            showAsPercentage = true,
        )
        SliderPreference(
            label = stringResource(R.string.icon_contrast),
            adapter = style.contrast.getAdapter(),
            valueRange = 0.5f..1.5f,
            step = 0.05f,
            showAsPercentage = true,
        )
        SliderPreference(
            label = stringResource(R.string.icon_opacity),
            adapter = style.opacity.getAdapter(),
            valueRange = 0.3f..1f,
            step = 0.05f,
            showAsPercentage = true,
        )
    }
    ExpandAndShrink(visible = showLabels) {
        PreferenceGroup(heading = stringResource(R.string.label_appearance)) {
            SliderPreference(
                label = stringResource(R.string.label_brightness),
                adapter = style.labelBrightness.getAdapter(),
                valueRange = 0.5f..1.5f,
                step = 0.05f,
                showAsPercentage = true,
            )
            SliderPreference(
                label = stringResource(R.string.label_opacity),
                adapter = style.labelOpacity.getAdapter(),
                valueRange = 0.3f..1f,
                step = 0.05f,
                showAsPercentage = true,
            )
            SliderPreference(
                label = stringResource(R.string.label_spacing),
                adapter = style.labelSpacing.getAdapter(),
                valueRange = 0.5f..1.5f,
                step = 0.05f,
                showAsPercentage = true,
            )
            if (allowLabelColor) ColorPreference(preference = style.labelColor)
            ListPreference(
                label = stringResource(R.string.label_weight),
                adapter = style.labelWeight.getAdapter(),
                entries = listOf(
                    ListPreferenceEntry(0) { stringResource(R.string.managed_by_lawnchair) },
                    ListPreferenceEntry(1) { stringResource(R.string.label_weight_medium) },
                    ListPreferenceEntry(2) { stringResource(R.string.label_weight_bold) },
                ),
            )
            ListPreference(
                label = stringResource(R.string.label_shadow),
                adapter = style.labelShadow.getAdapter(),
                entries = listOf(
                    ListPreferenceEntry(0) { stringResource(R.string.managed_by_lawnchair) },
                    ListPreferenceEntry(1) { stringResource(R.string.label_shadow_on) },
                    ListPreferenceEntry(2) { stringResource(R.string.label_shadow_off) },
                ),
            )
        }
    }
    PreferenceGroup {
        ClickablePreference(
            label = stringResource(R.string.reset_icon_appearance),
            confirmationText = stringResource(R.string.reset_icon_appearance_confirm),
            onClick = style::reset,
        )
    }
}
