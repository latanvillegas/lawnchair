package app.lawnchair.ui.preferences.destinations

import android.content.Context
import androidx.annotation.StringRes
import app.lawnchair.ui.preferences.navigation.About
import app.lawnchair.ui.preferences.navigation.AppDrawer
import app.lawnchair.ui.preferences.navigation.AppDrawerHiddenApps
import app.lawnchair.ui.preferences.navigation.BackupAndRestore
import app.lawnchair.ui.preferences.navigation.Dock
import app.lawnchair.ui.preferences.navigation.ExperimentalFeatures
import app.lawnchair.ui.preferences.navigation.Folders
import app.lawnchair.ui.preferences.navigation.General
import app.lawnchair.ui.preferences.navigation.GeneralAdvancedIcons
import app.lawnchair.ui.preferences.navigation.GeneralIconPack
import app.lawnchair.ui.preferences.navigation.GeneralIconShape
import app.lawnchair.ui.preferences.navigation.GeneralThemedIcons
import app.lawnchair.ui.preferences.navigation.Gestures
import app.lawnchair.ui.preferences.navigation.HomeScreen
import app.lawnchair.ui.preferences.navigation.HomeScreenGrid
import app.lawnchair.ui.preferences.navigation.HomeScreenPopupEditor
import app.lawnchair.ui.preferences.navigation.Predictions
import app.lawnchair.ui.preferences.navigation.PreferenceRootRoute
import app.lawnchair.ui.preferences.navigation.PreferenceRoute
import app.lawnchair.ui.preferences.navigation.Quickstep
import app.lawnchair.ui.preferences.navigation.Search
import app.lawnchair.ui.preferences.navigation.Smartspace
import com.android.launcher3.R
import app.lawnchair.util.SettingsSearchMatcher

/** Search metadata references existing resources and routes; it never copies preference values. */
data class SettingsSearchEntry(
    val root: PreferenceRootRoute,
    @param:StringRes val section: Int,
    @param:StringRes val title: Int,
    val destination: PreferenceRoute = root,
)

object SettingsSearchIndex {
    fun normalize(value: String): String = SettingsSearchMatcher.normalize(value)

    fun matches(query: String, title: String, section: String): Boolean =
        SettingsSearchMatcher.matches(query, title, section)

    fun query(context: Context, query: String, showDrawer: Boolean, showRecents: Boolean): List<SettingsSearchEntry> =
        entries(showDrawer, showRecents)
            .filter { matches(query, context.getString(it.title), context.getString(it.section)) }
            .sortedBy { !matches(query, context.getString(it.title), "") }

    fun entries(showDrawer: Boolean, showRecents: Boolean): List<SettingsSearchEntry> = buildList<SettingsSearchEntry> {
        fun addSection(
            root: PreferenceRootRoute,
            @StringRes section: Int,
            vararg labels: Int,
            destination: PreferenceRoute = root,
        ) {
            labels.distinct().forEach { add(SettingsSearchEntry(root, section, it, destination)) }
        }
        addSection(
            General,
            R.string.general_label,
            R.string.general_label,
            R.string.privacy_network_title,
            R.string.privacy_crash_upload,
            R.string.home_screen_rotation_label,
            R.string.updater,
            R.string.auto_updater_label,
            R.string.live_information_label,
            R.string.font_label,
            R.string.fontWorkspace,
            R.string.fontHeading,
            R.string.fontHeadingMedium,
            R.string.fontBody,
            R.string.fontBodyMedium,
            R.string.colors,
            R.string.notification_dots,
            R.string.show_notification_count,
            R.string.color_style_label,
            R.string.theme_label,
            R.string.accent_color,
            R.string.notification_dots_color,
            R.string.notification_dots_text_color,
        )
        addSection(
            HomeScreen,
            R.string.home_screen_label,
            R.string.home_screen_label,
            R.string.auto_add_shortcuts_label,
            R.string.gesture_double_tap,
            R.string.infinite_scrolling_label,
            R.string.pan_to_move_icon_label,
            R.string.pan_to_move_sensitivity_label,
            R.string.home_screen_actions,
            R.string.remove_all_views_from_home_screen,
            R.string.minus_one,
            R.string.minus_one_enable,
            R.string.app_closing_animation,
            R.string.wallpaper,
            R.string.wallpaper_scrolling_label,
            R.string.wallpaper_depth_effect_label,
            R.string.show_sys_ui_scrim,
            R.string.horizontal_padding_label,
            R.string.vertical_padding_label,
            R.string.home_screen_lock,
            R.string.status_bar_label,
            R.string.show_status_bar,
            R.string.dark_status_bar_label,
            R.string.status_bar_clock_label,
            R.string.icon_sizes,
            R.string.show_labels,
            R.string.label_size,
            R.string.reset_custom_icons,
            R.string.force_rounded_widgets,
            R.string.allow_widget_overlap,
            R.string.widget_unlimited_size_label,
            R.string.force_widget_resize_label,
            R.string.widget_padding_label,
            R.string.home_screen_text_color,
            R.string.workspace_background_title,
            R.string.workspace_background_color,
            R.string.workspace_background_original,
            R.string.workspace_background_amoled,
            R.string.workspace_background_opacity,
            R.string.workspace_background_reset,
            R.string.icon_appearance,
            R.string.icon_brightness,
            R.string.icon_saturation,
            R.string.icon_contrast,
            R.string.icon_opacity,
            R.string.label_appearance,
            R.string.label_brightness,
            R.string.label_opacity,
            R.string.label_spacing,
            R.string.label_weight,
            R.string.label_shadow,
            R.string.reset_icon_appearance,
        )
        addSection(
            Dock,
            R.string.dock_label,
            R.string.dock_label,
            R.string.show_hotseat_title,
            R.string.hotseat_background,
            R.string.show_labels,
            R.string.hotseat_bg_corner_radius,
            R.string.hotseat_bg_alpha,
            R.string.hotseat_bg_horizontal_inset_left,
            R.string.hotseat_bg_horizontal_inset_right,
            R.string.hotseat_bg_vertical_inset_top,
            R.string.hotseat_bg_vertical_inset_bottom,
            R.string.dock_icons,
            R.string.dock_rows,
            R.string.dock_pages,
            R.string.hotseat_bottom_space_label,
            R.string.page_indicator_height,
            R.string.preview_label,
            R.string.icon_appearance,
            R.string.icon_brightness,
            R.string.icon_saturation,
            R.string.icon_contrast,
            R.string.icon_opacity,
            R.string.label_appearance,
            R.string.label_brightness,
            R.string.label_opacity,
            R.string.label_spacing,
            R.string.label_weight,
            R.string.label_shadow,
            R.string.reset_icon_appearance,
            R.string.hotseat_bg_color_label,
            R.string.search_bar_settings,
        )
        if (showDrawer) addSection(
            AppDrawer,
            R.string.app_drawer_label,
            R.string.app_drawer_label,
            R.string.background_opacity,
            R.string.work_profile_tab_container_background_label,
            R.string.pref_all_apps_search_bar_background,
            R.string.app_drawer_columns,
            R.string.row_height_label,
            R.string.app_drawer_indent_label,
            R.string.top_padding_label,
            R.string.icon_sizes,
            R.string.show_labels,
            R.string.label_size,
            R.string.twoline_label,
            R.string.pref_all_apps_remember_position_title,
            R.string.pref_all_apps_show_scrollbar_title,
            R.string.icon_appearance,
            R.string.icon_brightness,
            R.string.icon_saturation,
            R.string.icon_contrast,
            R.string.icon_opacity,
            R.string.label_appearance,
            R.string.label_brightness,
            R.string.label_opacity,
            R.string.label_spacing,
            R.string.label_weight,
            R.string.label_shadow,
            R.string.reset_icon_appearance,
            R.string.app_drawer_bg_color_label,
            R.string.work_profile_tab_background_label,
            R.string.drawer_label_color,
            R.string.search_bar_settings,
        )
        addSection(
            Folders,
            R.string.folders_label,
            R.string.folders_label,
            R.string.folder_shape_label,
            R.string.folder_preview_bg_opacity_label,
            R.string.folder_bg_opacity_label,
            R.string.max_folder_columns,
            R.string.max_folder_rows,
            R.string.show_labels,
            R.string.label_size,
            R.string.icon_appearance,
            R.string.icon_brightness,
            R.string.icon_saturation,
            R.string.icon_contrast,
            R.string.icon_opacity,
            R.string.label_appearance,
            R.string.label_brightness,
            R.string.label_opacity,
            R.string.label_spacing,
            R.string.label_weight,
            R.string.label_shadow,
            R.string.reset_icon_appearance,
            R.string.folder_preview_bg_color_label,
        )
        addSection(
            Gestures,
            R.string.gestures_label,
            R.string.gestures_label,
            R.string.gesture_double_tap,
            R.string.gesture_swipe_up,
            R.string.gesture_swipe_down,
            R.string.gesture_two_finger_swipe_up,
            R.string.gesture_two_finger_swipe_down,
            R.string.gesture_home_tap,
            R.string.gesture_back_tap,
            R.string.sleep_mode_label,
        )
        addSection(
            Smartspace,
            R.string.smartspace_widget,
            R.string.smartspace_widget,
            R.string.smartspace_widget_toggle_label,
            R.string.what_to_show,
            R.string.smartspace_mode_label,
            R.string.preview_label,
            R.string.smartspace_date_and_time,
            R.string.smartspace_date,
            R.string.smartspace_time,
            R.string.smartspace_time_format,
            R.string.smartspace_calendar,
            R.string.smartspacer_settings,
            R.string.maximum_number_of_targets,
            R.string.open_smartspacer_settings,
        )
        if (showRecents) addSection(
            Quickstep,
            R.string.quickstep_label,
            R.string.quickstep_label,
            R.string.action_share,
            R.string.action_lens,
            R.string.recents_lock_unlock,
            R.string.recents_clear_all,
            R.string.custom_translucent_background_alpha_label,
            R.string.translucent_background_alpha,
            R.string.window_corner_radius_label,
            R.string.override_window_corner_radius_label,
            R.string.taskbar_label,
            R.string.enable_taskbar_experimental,
        )
        addSection(
            BackupAndRestore,
            R.string.backup_and_restore_label,
            R.string.backup_and_restore_label,
            R.string.create_backup,
            R.string.restore_backup,
            R.string.restore_nova_backup,
        )
        addSection(
            ExperimentalFeatures,
            R.string.experimental_features_label,
            R.string.experimental_features_label,
            R.string.workspace_label,
            R.string.font_picker_label,
            R.string.workspace_increase_max_grid_size_label,
            R.string.show_deck_layout,
            R.string.folder_animation_speed_label,
            R.string.always_use_default_home_page_label,
            R.string.wallpaper_blur,
            R.string.wallpaper_background_blur,
            R.string.wallpaper_background_blur_factor,
            R.string.internal_label,
            R.string.gesturenavcontract_label,
            R.string.vibration_feedback_level_label,
        )
        addSection(
            General,
            R.string.general_label,
            R.string.icon_pack,
            destination = GeneralIconPack,
        )
        addSection(
            General,
            R.string.general_label,
            R.string.themed_icon_title,
            R.string.themed_icons_source_title,
            R.string.what_to_apply_first,
            R.string.enforce_themed_icons_title,
            R.string.transparent_background_icons_label,
            destination = GeneralThemedIcons,
        )
        addSection(
            General,
            R.string.general_label,
            R.string.icon_shape_label,
            destination = GeneralIconShape(),
        )
        addSection(
            General,
            R.string.general_label,
            R.string.advanced_icon_settings_title,
            R.string.always_reload_icons_label,
            R.string.shadow_bg_icons_label,
            R.string.auto_adaptive_icons_label,
            R.string.reshape_unthemed_icons_title,
            R.string.background_lightness_label,
            destination = GeneralAdvancedIcons,
        )
        addSection(
            HomeScreen,
            R.string.home_screen_label,
            R.string.home_screen_grid,
            R.string.when_folded_label,
            R.string.columns,
            R.string.rows,
            R.string.dock_icons,
            R.string.when_unfolded_label,
            destination = HomeScreenGrid,
        )
        addSection(
            HomeScreen,
            R.string.home_screen_label,
            R.string.popup_menu,
            R.string.edit_menu_items,
            R.string.popup_menu_items,
            destination = HomeScreenPopupEditor,
        )
        if (showDrawer) addSection(
            AppDrawer,
            R.string.app_drawer_label,
            R.string.hidden_apps_label,
            destination = AppDrawerHiddenApps,
        )
        if (showDrawer) addSection(
            AppDrawer,
            R.string.app_drawer_label,
            R.string.suggestion_pref_screen_title,
            R.string.global_predictions_label,
            R.string.app_predictions_label,
            R.string.prediction_mode_label,
            R.string.prediction_weighted_usage_stats_label,
            R.string.dismissed_prediction_apps_label,
            destination = Predictions,
        )
        addSection(
            Search(), R.string.search_bar_label,
            R.string.search_bar_label,
            R.string.search_provider,
            R.string.search_bar_settings,
            R.string.apply_accent_color_label,
            R.string.corner_radius_label,
            R.string.qsb_hotseat_background_transparency,
            R.string.qsb_hotseat_stroke_width,
            R.string.hotseat_mode_label,
        )
        if (showDrawer) addSection(
            Search(SearchRoute.DRAWER_SEARCH), R.string.app_drawer_label,
            R.string.search_bar_settings,
            R.string.show_app_search_bar,
            R.string.pref_search_auto_show_keyboard,
            R.string.allapps_match_qsb_style_label,
            R.string.show_search_result_types,
            R.string.search_pref_result_apps_and_shortcuts_title,
            R.string.search_pref_result_shortcuts_title,
            R.string.search_pref_result_people_title,
            R.string.search_pref_result_tips_title,
            R.string.search_pref_result_settings_title,
            R.string.app_search_algorithm,
            R.string.search_pref_result_web_title,
            R.string.privacy_web_suggestions,
            R.string.search_pref_result_files_title,
            R.string.search_pref_result_history_title,
            R.string.all_apps_search_result_calculator,
        )
        addSection(About, R.string.about_label, R.string.about_label)
    }.distinct()
}
