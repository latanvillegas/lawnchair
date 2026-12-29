package app.lawnchair.ui.preferences.components.colorpreference

import android.content.Context
import android.graphics.Color
import androidx.compose.ui.res.stringResource
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.theme.color.ColorOption
import app.lawnchair.theme.color.tokens.ColorTokens
import com.android.launcher3.R
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.dagger.LauncherAppComponent
import com.android.launcher3.dagger.LauncherAppSingleton
import com.android.launcher3.util.DaggerSingletonObject
import javax.inject.Inject

@LauncherAppSingleton
class ColorPreferenceModelList @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val models = mutableMapOf<String, ColorPreferenceModel>()

    init {
        val prefs = PreferenceManager2.getInstance(context)
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.workspaceBackgroundColor,
                labelRes = R.string.workspace_background_color,
                fixedCustomColors = true,
                dynamicEntries = listOf(
                    ColorPreferenceEntry<ColorOption>(
                        ColorOption.Default,
                        { stringResource(R.string.workspace_background_original) },
                        { Color.TRANSPARENT },
                        { Color.TRANSPARENT },
                    ),
                    ColorPreferenceEntry<ColorOption>(
                        ColorOption.CustomColor(Color.BLACK),
                        { stringResource(R.string.workspace_background_amoled) },
                        { Color.BLACK },
                        { Color.BLACK },
                    ),
                ),
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.drawerIconAppearance.labelColor,
                labelRes = R.string.drawer_label_color,
                dynamicEntries = dynamicColorsWithDefault,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.accentColor,
                labelRes = R.string.accent_color,
                dynamicEntries = dynamicColors,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.strokeColorStyle,
                labelRes = R.string.qsb_hotseat_stroke_color,
                dynamicEntries = dynamicColors,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.hotseatBackgroundColor,
                labelRes = R.string.hotseat_bg_color_label,
                dynamicEntries = dynamicColorsWithDefault,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.appDrawerBackgroundColor,
                labelRes = R.string.app_drawer_bg_color_label,
                dynamicEntries = listOf(
                    ColorPreferenceEntry<ColorOption>(
                        ColorOption.CustomColor(Color.BLACK),
                        { stringResource(R.string.workspace_background_amoled) },
                        { Color.BLACK },
                        { Color.BLACK },
                    ),
                ) + dynamicColorsWithDefault.map { entry ->
                    if (entry.value == ColorOption.SystemAccent) {
                        ColorPreferenceEntry(entry.value, entry.label, entry.lightColor) { ctx ->
                            ColorTokens.SurfaceDark.resolveColor(ctx)
                        }
                    } else {
                        entry
                    }
                },
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.workProfileTabBackgroundColor,
                labelRes = R.string.work_profile_tab_background_label,
                dynamicEntries = dynamicColors,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.notificationDotColor,
                labelRes = R.string.notification_dots_color,
                dynamicEntries = dynamicColorsWithDefault,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.notificationDotTextColor,
                labelRes = R.string.notification_dots_text_color,
                dynamicEntries = dynamicColorsWithDefault,
            ),
        )
        registerModel(
            ColorPreferenceModel(
                prefObject = prefs.folderColor,
                labelRes = R.string.folder_preview_bg_color_label,
                dynamicEntries = dynamicColorsWithDefault,
            ),
        )
    }

    operator fun get(key: String): ColorPreferenceModel = models.getValue(key)

    private fun registerModel(model: ColorPreferenceModel) {
        models[model.prefObject.key.name] = model
    }

    companion object {
        val INSTANCE = DaggerSingletonObject(LauncherAppComponent::getColorPreferenceModelList)
    }
}
