"""Source-level contract checks (not a substitute for device traffic tests)."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "lawnchair/src/app/lawnchair"

def read(path):
    return (SRC / path).read_text(encoding="utf-8")

class PrivacyContractTest(unittest.TestCase):
    def test_remote_information_opt_in_and_no_remote_defaults(self):
        config = ET.parse(ROOT / "lawnchair/res/values/config.xml")
        self.assertEqual("false", config.find(".//bool[@name='config_default_live_information_enabled']").text)
        prefs = read("preferences2/PreferenceManager2.kt")
        self.assertNotIn("getRemoteDefault", prefs)
        self.assertIn("defaultValue = AppSearch as QsbSearchProvider", prefs)
        self.assertNotIn("QsbSearchProvider.resolveDefault(context)", prefs)
        self.assertIn("config_default_web_suggestion_provider", prefs)
        request = read("ui/preferences/data/liveinfo/LiveInformationRequest.kt")
        self.assertIn('parsedEndpoint.scheme != "https"', request)

    def test_web_suggestions_opt_in_before_provider_configuration(self):
        prefs = read("preferences/PreferenceManager.kt")
        self.assertIn('BoolPref("pref_searchResultWebSuggestions", false, recreate)', prefs)
        source = read("search/algorithms/engine/provider/web/WebSuggestionProvider.kt")
        self.assertLess(source.index("!prefs.searchResultWebSuggestions.get()"), source.index(".configure(context)"))
        self.assertLess(source.index("return flow { emit(emptyList()) }"), source.index("getSuggestions(query)"))
        self.assertIn('BoolPref("pref_searchResultStartPageSuggestion", true, recreate)', prefs)
        self.assertIn("prefs.searchResultWebSuggestions.getAdapter()", read("ui/preferences/components/search/DrawerSearchPreferences.kt"))
        algorithm = read("search/algorithms/LawnchairLocalSearchAlgorithm.kt")
        self.assertIn("currentJob?.cancel()", algorithm)
        self.assertIn("if (prefs.searchResultStartPageSuggestion.get())", algorithm)
        self.assertIn("SearchResult.Action.WebSearch(", algorithm)
        self.assertLess(source.index("delay(250)"), source.index("webProvider.getSuggestions(query)"))

    def test_network_requests_cancel_when_search_is_replaced(self):
        builtins = read("search/algorithms/engine/provider/web/BuiltInWebSearchProviders.kt")
        self.assertEqual(5, builtins.count("catch (e: CancellationException)"))
        custom = read("search/algorithms/engine/provider/web/CustomWebSearchProvider.kt")
        self.assertIn("continuation.invokeOnCancellation { call.cancel() }", custom)
        self.assertIn("call.enqueue(", custom)
        self.assertNotIn(".execute()", custom)
        self.assertIn("catch (e: CancellationException)", custom)

    def test_about_no_automatic_github_activity_or_remote_avatars(self):
        viewmodel = read("ui/preferences/about/AboutViewModel.kt")
        self.assertNotIn("getRepositoryEvents(", viewmodel)
        self.assertIn('BuildConfig.APPLICATION_ID.contains("nightly")', viewmodel)
        row = read("ui/preferences/about/ContributorRow.kt")
        self.assertNotIn("SubcomposeAsyncImage", row)
        self.assertIn("Intent.ACTION_VIEW", row)
        self.assertIn("name.trim().split", row)

    def test_crash_report_local_by_default_and_stale_action_rechecked(self):
        prefs = read("preferences/PreferenceManager.kt")
        self.assertIn('BoolPref("pref_allowExternalCrashReportUpload", false)', prefs)
        receiver = read("bugreport/BugReportReceiver.kt")
        self.assertIn("UPLOAD_ACTION -> if (externalUploadAllowed(context))", receiver)
        self.assertIn("report.createShareIntent(context)", receiver)
        self.assertIn("&& externalUploadAllowed(context)", receiver)
        self.assertIn(".getOrDefault(false)", receiver)
        uploader = read("bugreport/UploaderService.kt")
        self.assertNotIn("START_STICKY", uploader)
        self.assertNotIn("START_REDELIVER_INTENT", uploader)
        self.assertIn("if (job == null) stopSelf(startId)", uploader)
        self.assertIn("return START_NOT_STICKY", uploader)

    def test_obsolete_contributor_metadata_is_removed(self):
        models = read("ui/preferences/about/AboutModels.kt")
        viewmodel = read("ui/preferences/about/AboutViewModel.kt")
        row = read("ui/preferences/about/ContributorRow.kt")
        service = read("ui/preferences/about/GithubService.kt")
        for source in (models, viewmodel, row):
            self.assertNotIn("photoUrl", source)
            self.assertNotIn("githubUsername", source)
        self.assertNotIn("avatars.githubusercontent.com", viewmodel)
        self.assertNotIn("i.imgur.com", viewmodel)
        self.assertNotIn("getRepositoryEvents", service)
        self.assertNotIn("GitHubEvent", service)
        self.assertIn("member.socialUrl.toUri()", row)
        self.assertIn("getRepositoryCommits", service)
        self.assertIn("downloadFile", service)

    def test_preview_does_not_construct_nightly_updater(self):
        viewmodel = read("ui/preferences/about/AboutViewModel.kt")
        self.assertLess(viewmodel.index('BuildConfig.APPLICATION_ID.contains("nightly")'),
                        viewmodel.index("NightlyBuildsRepository("))
        self.assertIn("} else {\n        null\n    }", viewmodel)
        self.assertIn("nightlyBuildsRepository?.let", viewmodel)
        for action in ("downloadUpdate", "installUpdate", "resetToDownloaded"):
            self.assertIn("nightlyBuildsRepository?." + action + "(", viewmodel)

    def test_legacy_remote_features_are_ignored(self):
        model = read("ui/preferences/data/liveinfo/model/LiveInformation.kt")
        manager = read("ui/preferences/data/liveinfo/LiveInformationManager.kt")
        request = read("ui/preferences/data/liveinfo/LiveInformationRequest.kt")
        self.assertNotIn("val features:", model)
        self.assertIn("val announcements:", model)
        self.assertIn("kotlinxJson.decodeFromString<LiveInformation>", manager)
        self.assertIn("kotlinxJson.asConverterFactory", request)
        self.assertIn("ignoreUnknownKeys = true", read("util/LawnchairUtils.kt"))

    def test_owned_upload_resources_are_released(self):
        repository = read("ui/preferences/about/NightlyBuildsRepository.kt")
        self.assertIn("api.downloadFile(url).use { responseBody ->", repository)
        self.assertIn("responseBody.byteStream().use", repository)
        uploader = read("bugreport/UploaderService.kt")
        self.assertIn("scope.cancel()", uploader)
        self.assertIn("uploadQueue.clear()", uploader)

    def test_no_duplicate_gradle_declarations(self):
        gradle = (ROOT / "build.gradle").read_text(encoding="utf-8")
        for declaration in (
            "baselineProfile projects.baselineProfile",
            "implementation libs.androidx.activity.compose",
            "implementation libs.androidx.constraintlayout",
            "implementation libs.androidx.datastore.preferences",
        ):
            self.assertEqual(1, gradle.splitlines().count("    " + declaration))
        self.assertIn("implementation libs.compose.ui.google.fonts", gradle)
        self.assertIn("implementation libs.coil.compose", gradle)

    def test_low_activity_defaults_are_opt_in(self):
        config = ET.parse(ROOT / "lawnchair/res/values/config.xml")
        for name in (
            "config_default_rounded_widgets",
            "config_default_search_bar_background",
            "config_default_show_scrollbar",
            "config_default_show_top_shadow",
            "config_default_enable_font_selection",
            "config_default_always_use_default_home_page",
        ):
            self.assertEqual("false", config.find(f".//bool[@name='{name}']").text, name)
        self.assertEqual("true", config.find(".//bool[@name='config_default_hide_app_drawer_search_bar']").text)
        self.assertEqual("disabled", config.find(".//string[@name='config_default_hotseat_mode']").text)
        prefs = read("preferences/PreferenceManager.kt")
        self.assertIn('BoolPref("pref_wallpaperScrolling", false)', prefs)
        self.assertIn('BoolPref("pref_enableWallpaperBlur", false, recreate)', prefs)
        self.assertIn("FeedbackLevel.NO_FEEDBACK.ordinal,", prefs)
        self.assertIn('BoolPref("pref_enableGnc", isGestureNavContractCompatible, recreate)', prefs)
        prefs2 = read("preferences2/PreferenceManager2.kt")
        for key in ("work_profile_tab_container_background",
                    "enable_wallpaper_depth_effect", "show_deck_layout"):
            self.assertIn(f'key = booleanPreferencesKey(name = "{key}"),\n        defaultValue = false,', prefs2)

    def test_interactive_screen_flow_releases_receiver(self):
        flow = read("util/FlowUtils.kt")
        self.assertIn("fun interactiveScreenFlow(context: Context): Flow<Boolean>", flow)
        self.assertIn("powerManager?.isInteractive == true", flow)
        self.assertIn("addAction(Intent.ACTION_SCREEN_OFF)", flow)
        self.assertIn("addAction(Intent.ACTION_SCREEN_ON)", flow)
        self.assertIn("awaitClose { appContext.unregisterReceiver(receiver) }", flow)

    def test_smartspace_removed(self):
        for path in ("smartspace/provider/SmartspaceProvider.kt", "HeadlessWidgetsManager.kt", "nexuslauncher/SmartspaceQsb.kt"):
            self.assertFalse((SRC / path).exists(), path)
        self.assertNotIn("smartspacer", (ROOT / "build.gradle").read_text().lower())
        self.assertNotIn("smartspace", read("preferences2/PreferenceManager2.kt").lower())

    def test_first_row_not_reserved(self):
        model = ROOT / "src/com/android/launcher3/model"
        for path in ("LoaderCursor.java", "DatabaseHelper.java", "data/WorkspaceData.kt",
                     "GridSizeMigrationLogic.kt", "GridSizeMigrationDBController.java"):
            self.assertNotIn("enablesmartspace", (model / path).read_text().lower())
        self.assertNotIn("Cleaning up first row", (model / "DatabaseHelper.java").read_text())

    def test_localized_settings_and_index(self):
        names = {"privacy_network_title", "privacy_web_suggestions", "privacy_crash_upload",
                 "privacy_live_information_description", "privacy_web_suggestions_description",
                 "privacy_crash_upload_description"}
        for directory in ("values", "values-es"):
            root = ET.parse(ROOT / "lawnchair/res" / directory / "strings.xml")
            actual = [s.attrib.get("name") for s in root.iter("string")]
            for name in names:
                self.assertEqual(1, actual.count(name), (directory, name))
        index = read("ui/preferences/destinations/SettingsSearchIndex.kt")
        for name in ("privacy_network_title", "privacy_crash_upload"):
            self.assertNotIn("R.string." + name, index)
        self.assertNotIn("R.string.privacy_web_suggestions", index)

class FeaturePruningContract(unittest.TestCase):
    def test_preferences_cannot_be_restored_as_enabled(self):
        prefs = read("preferences2/PreferenceManager2.kt")
        for key, expected in {
            "pref_show_hotseat": "false",
            "hide_app_drawer_search_bar": "true",
            "auto_show_keyboard_in_drawer": "false",
            "enable_wallpaper_depth_effect": "false",
        }.items():
            block = prefs.split(f'name = "{key}"', 1)[1].split("\n    )", 1)[0]
            self.assertIn(f"parse = {{ _: Boolean -> {expected} }}", block)
            self.assertIn(f"save = {{ _: Boolean -> {expected} }}", block)
        self.assertIn('BoolPref("pref_wallpaperScrolling", false).fixedValue()', read("preferences/PreferenceManager.kt"))

    def test_search_no_engine_or_keyboard(self):
        delegate = read("search/LawnchairSearchUiDelegate.kt")
        self.assertIn("DisabledSearchView(appsView.context)", delegate)
        self.assertNotIn("LawnchairSearchAdapterProvider", delegate)
        view = read("search/DisabledSearchView.kt")
        self.assertIn("visibility = GONE", view)
        self.assertIn("getEditText(): ExtendedEditText? = null", view)
        self.assertNotIn("SearchBarStateHandler(this)", read("LawnchairLauncher.kt"))
        for handler in ("OpenSearchGestureHandler.kt", "OpenAppSearchGestureHandler.kt"):
            self.assertIn("launcher.animateToAllApps()", read("gestures/handlers/" + handler))
            self.assertNotIn("showKeyboard()", read("gestures/handlers/" + handler))

    def test_widget_hosts_and_entry_points_removed(self):
        for path in (
            "src/com/android/launcher3/widget/LauncherWidgetHolder.java",
            "src/com/android/launcher3/model/WidgetsModel.java",
            "quickstep/src/com/android/launcher3/uioverrides/QuickstepWidgetHolder.java",
            "quickstep/src/com/android/launcher3/uioverrides/QuickstepAppWidgetHostProvider.kt",
            "src/com/android/launcher3/widget/picker/WidgetsFullSheet.java",
            "modules/widgetpicker/build.gradle.kts",
        ):
            self.assertFalse((ROOT / path).exists(), path)
        manifest = (ROOT / "AndroidManifest-common.xml").read_text()
        self.assertNotIn("CONFIRM_PIN_APPWIDGET", manifest)
        self.assertIn("CONFIRM_PIN_SHORTCUT", manifest)
        self.assertNotIn("APPWIDGET_HOST_RESTORED", manifest)
        manifest = (ROOT / "lawnchair/AndroidManifest.xml").read_text()
        self.assertNotIn("SmartspaceAppWidgetProvider", manifest)
        loader = (ROOT / "src/com/android/launcher3/model/WorkspaceItemProcessor.kt").read_text()
        self.assertIn("Favorites.ITEM_TYPE_CUSTOM_APPWIDGET -> Unit", loader)
        self.assertIn('filterNot { it.identifier == "widgets" }', read("ui/popup/LauncherOptionsPopup.kt"))
        self.assertNotIn("openWidgetPicker", (ROOT / "src/com/android/launcher3/Launcher.java").read_text())
        self.assertNotIn("widgetpicker", (ROOT / "settings.gradle").read_text())
        shortcut = (ROOT / "src/com/android/launcher3/shortcuts/ShortcutRequest.java").read_text()
        self.assertIn("new ShortcutQuery()", shortcut)
        self.assertNotIn("WIDGETS_ENABLED", shortcut)

    def test_pinned_shortcuts_preserve_shared_preview_and_drag(self):
        source = ROOT / "src/com/android/launcher3"
        confirm = (source / "dragndrop/AddItemActivity.java").read_text()
        drag = (source / "dragndrop/PinItemDragListener.java").read_text()
        cell = (source / "widget/WidgetCell.java").read_text()
        preview = (source / "widget/DatabaseWidgetPreviewLoader.java").read_text()
        self.assertIn("new WidgetItem(shortcutInfo,", confirm)
        self.assertIn("REQUEST_TYPE_SHORTCUT", drag)
        self.assertIn("getWidgetSizePx(mActivity.getDeviceProfile(), 1, 1)", cell)
        self.assertNotIn("WidgetPreviewContainerSize", cell)
        self.assertIn("generateShortcutPreview(item.activityInfo", preview)

    def test_removed_widget_paths_do_not_restart_on_launch_or_restore(self):
        source = ROOT / "src/com/android/launcher3"
        for path in ("Launcher.java", "model/ItemInstallQueue.java", "provider/RestoreDbTask.java"):
            content = (source / path).read_text()
            for symbol in ("allocateAppWidgetId(", "bindAppWidgetIdIfAllowed(", "new AppWidgetHost("):
                self.assertNotIn(symbol, content, path)
        quickstep = (ROOT / "quickstep/src/com/android/launcher3/uioverrides/QuickstepLauncher.java").read_text()
        self.assertNotIn("ro.launcher.depth.widget", quickstep)
        self.assertNotIn("onWidgetsTransition(", quickstep)

    def test_structural_removal_keeps_hotseat_layout_and_desktop_contracts(self):
        self.assertIn("import androidx.annotation.StringRes", read("hotseat/HotseatMode.kt"))
        builder = (ROOT / "src/com/android/launcher3/util/LauncherLayoutBuilder.kt").read_text()
        self.assertNotIn("TAG_APPWIDGET", builder)
        self.assertNotIn("fun putWidget(", builder)
        for method in ("fun putApp(", "fun putShortcut(", "fun putFolder("):
            self.assertIn(method, builder)
        quickstep = ROOT / "quickstep/res"
        ns = "{http://schemas.android.com/apk/res/android}"
        ids = ET.parse(quickstep / "values/ids.xml")
        self.assertIsNotNone(ids.find(".//item[@type='id'][@name='desktop_content']"))
        layout = ET.parse(quickstep / "layout/task_desktop.xml")
        content = layout.find(".//com.android.quickstep.views.DesktopTaskContentView")
        self.assertIsNotNone(content)
        self.assertEqual("@id/desktop_content", content.get(ns + "id"))
        self.assertIsNotNone(content.find(f"View[@{ns}id='@+id/background']"))
        for override in (ROOT / "lawnchair/res").glob("layout*/task_desktop.xml"):
            self.fail(f"Obsolete desktop layout overrides canonical Quickstep layout: {override}")

    def test_removed_widget_builder_has_no_production_callers(self):
        # Cover all application Java/Kotlin source roots, not just the builder itself.
        source_roots = (
            "src", "src_plugins", "src_flags", "src_shortcuts_overrides",
            "compose/facade/core", "compose/facade/enabled", "compose/features",
            "lawnchair/src", "tests/shared",
            "quickstep/src", "quickstep/dagger", "quickstep/recents_ui_overrides/src",
            "quickstep/src_protolog",
        )
        obsolete = re.compile(r"\bputWidget\s*\(|\bTAG_APPWIDGET\b")
        violations = []
        for directory in source_roots:
            for path in (ROOT / directory).rglob("*"):
                if path.suffix not in (".kt", ".java") or not path.is_file():
                    continue
                if obsolete.search(path.read_text(encoding="utf-8")):
                    violations.append(str(path.relative_to(ROOT)))
        self.assertEqual([], violations)

        exporter = (ROOT / "src/com/android/launcher3/util/LayoutImportExportHelper.kt").read_text()
        for method in ("putApp(", "putShortcut(", "putFolder("):
            self.assertIn(method, exporter)
        self.assertNotIn("LauncherAppWidgetInfo", exporter)

    def test_prediction_engines_removed(self):
        self.assertFalse((SRC / "predictions").is_dir() and any((SRC / "predictions").iterdir()))
        base = ROOT / "quickstep/src/com/android/launcher3"
        for path in ("model/QuickstepModelDelegate.java", "model/WidgetPredictionsRequester.java",
                     "hybridhotseat/HotseatPredictionController.java", "appprediction/PredictionRowView.java"):
            self.assertFalse((base / path).exists(), path)
        self.assertNotIn("PACKAGE_USAGE_STATS", (ROOT / "lawnchair/AndroidManifest.xml").read_text())

    def test_removed_features_not_in_settings(self):
        dashboard = read("ui/preferences/destinations/PreferencesDashboard.kt")
        for route in ("onNavigate(Dock)", "onNavigate(Smartspace)", "onNavigate(Search())"):
            self.assertNotIn(route, dashboard)
        index = read("ui/preferences/destinations/SettingsSearchIndex.kt")
        for label in ("R.string.dock_label", "R.string.dock_icons", "R.string.smartspace_widget",
                      "R.string.global_predictions_label", "R.string.search_bar_settings",
                      "R.string.force_rounded_widgets", "R.string.wallpaper_depth_effect_label"):
            self.assertNotIn(label, index)
        self.assertIn("onNavigate(HomeScreen)", dashboard)
        self.assertIn("onNavigate(AppDrawer)", dashboard)


class AmoledDrawerTransitionContract(unittest.TestCase):
    def test_opaque_amoled_root_survives_all_apps_transition_and_settle(self):
        root = (ROOT / "src/com/android/launcher3/LauncherRootView.java").read_text()
        animation = (ROOT / "src/com/android/launcher3/WorkspaceStateTransitionAnimation.java").read_text()
        policy = read("theme/color/WorkspaceBackgroundMath.java")
        launcher = read("LawnchairLauncher.kt")
        self.assertIn("WorkspaceBackgroundMath.transitionProgressForState(mWorkspaceBackgroundColor,", root)
        self.assertIn("state == LauncherState.ALL_APPS", root)
        self.assertIn("allAppsState && isPureThemeColor(color)", policy)
        self.assertIn("return color == 0xff000000 || color == 0xffffffff", policy)
        # Both animated and direct/gesture-completion paths must use the same policy.
        self.assertIn("root.getWorkspaceBackgroundProgressForState(state)", animation)
        self.assertIn("root.getWorkspaceBackgroundProgressForState(state)", launcher)
        self.assertNotIn("LauncherRootView.workspaceBackgroundProgressForState(state)", animation)
        self.assertNotIn("LauncherRootView.workspaceBackgroundProgressForState(state)", launcher)

    def test_pure_drawer_transition_keeps_canvas_and_scrim_color(self):
        animation = (ROOT / "src/com/android/launcher3/WorkspaceStateTransitionAnimation.java").read_text()
        self.assertIn("root.hasPureWorkspaceBackground() && target == 1f", animation)
        self.assertIn("root.getWorkspaceBackgroundProgress().updateValue(1f)", animation)
        state = (ROOT / "quickstep/src/com/android/launcher3/uioverrides/states/AllAppsState.java").read_text()
        self.assertIn("LawnchairUtilsKt.isThemeManagedDrawer(launcher)", state)
        self.assertIn("WorkspaceBackground.resolveColor(launcher) == drawerColor", state)
        self.assertIn("drawerColor, Color.alpha(defaultScrim) / 255f", state)
        evaluator = (ROOT / "src/com/android/launcher3/views/ScrimColorsEvaluator.kt").read_text()
        self.assertIn("WorkspaceBackgroundMath.isPureScrimFade(start, end)", evaluator)
        self.assertIn("WorkspaceBackgroundMath.interpolatePureScrimFade(start, end, fraction)", evaluator)
        self.assertIn("argbEvaluator.evaluate(fraction, start, end)", evaluator)


class IndependentAmoledSettingsContract(unittest.TestCase):
    def test_standard_theme_keys_and_pure_surfaces_in_both_modes(self):
        theme = read("ui/preferences/components/ThemePreference.kt")
        for choice, key in (("LIGHT", "light"), ("DARK", "dark"), ("SYSTEM", "system")):
            self.assertIn(f'const val {choice} = "{key}"', theme)
            self.assertIn(f"ListPreferenceEntry(ThemeChoice.{choice})", theme)
        self.assertIn("R.string.theme_dark", theme)
        self.assertIn("R.string.theme_system_default", theme)
        self.assertNotIn("R.string.workspace_background_amoled", theme)
        self.assertEqual(3, theme.count("ListPreferenceEntry(ThemeChoice."))
        compose = read("theme/ComposeColorScheme.kt")
        self.assertIn("if (isDark) Color.Black else Color.White", compose)
        self.assertEqual(2, compose.count(").withAmoledSurfaces(isDark)"))
        self.assertIn("surfaceTint = Color.Transparent", compose)
        tokens = read("theme/color/tokens/ColorTokens.kt")
        self.assertIn("private val PureWhite = StaticColorToken(0xffffffff)", tokens)
        self.assertIn("private val AmoledBlack = StaticColorToken(0xff000000)", tokens)
        self.assertIn("val SurfaceLight = PureWhite", tokens)
        styles = ET.parse(ROOT / "lawnchair/res/values/styles.xml")
        for name, color in (("AppTheme", "white"), ("AppTheme.Dark", "black")):
            style = styles.find(f".//style[@name='{name}']")
            for attr in ("android:colorBackground", "android:colorBackgroundFloating"):
                self.assertEqual(f"@android:color/{color}", style.find(f"item[@name='{attr}']").text)

    def test_workspace_default_follows_theme_and_original_wallpaper_remains(self):
        prefs = read("preferences2/PreferenceManager2.kt")
        workspace = prefs.split("val workspaceBackgroundColor = preference(", 1)[1].split("val workspaceTextColor", 1)[0]
        self.assertIn("defaultValue = ColorOption.SystemAccent as ColorOption", workspace)
        self.assertIn("if (it.isPureThemeEndpoint) ColorOption.SystemAccent else it", workspace)
        self.assertIn("else -> ColorOption.Default", workspace)
        self.assertIn("values.remove(workspaceBackgroundColor.key)", workspace)
        model = read("ui/preferences/components/colorpreference/ColorPreferenceModelList.kt")
        self.assertIn("ColorOption.Default,\n                        { stringResource(R.string.workspace_background_original) }", model)
        self.assertIn("ColorOption.SystemAccent,\n                        { stringResource(R.string.workspace_background_amoled) }", model)
        source = read("theme/color/WorkspaceBackground.kt")
        self.assertIn("WorkspaceBackgroundMath.pureThemeColor(Utilities.isDarkTheme(context))", source)
        self.assertIn("if (option !is ColorOption.CustomColor) return 0", source)
        self.assertIn("WorkspaceBackgroundMath.withOpacity", source)

    def test_drawer_managed_colors_follow_theme_without_an_extra_preset(self):
        prefs = read("preferences2/PreferenceManager2.kt")
        drawer = prefs.split("val appDrawerBackgroundColor = preference(", 1)[1].split("val appDrawerSearchBarBackground", 1)[0]
        self.assertIn("if (it.isPureThemeEndpoint) ColorOption.Default else it", drawer)
        utils = read("util/LawnchairUtils.kt")
        self.assertIn("option == ColorOption.SystemAccent || option == ColorOption.Default", utils)
        self.assertIn("return WorkspaceBackgroundMath.pureThemeColor(isDark)", utils)
        self.assertIn("if (isThemeManagedDrawer(context)) 1f else PreferenceManager.getInstance(context).drawerOpacity.get()", utils)
        self.assertIn("if (Utilities.isDarkTheme(context)) Color.WHITE else Color.BLACK", utils)
        for screen in ("HomeScreenPreferences", "AppDrawerPreferences"):
            source = read(f"ui/preferences/destinations/{screen}.kt")
            self.assertNotIn("onChange(ColorOption.CustomColor(Color.BLACK))", source)
        scrim = read("views/LawnchairScrimView.kt")
        self.assertIn("drawerOpacity = getAllAppsEffectiveOpacity(context)", scrim)
        self.assertIn("drawerOpacity > 0f", scrim)
        container = (ROOT / "src/com/android/launcher3/allapps/ActivityAllAppsContainerView.java").read_text()
        self.assertIn("LawnchairUtilsKt.getAllAppsEffectiveOpacity(mActivityContext)", container)
        self.assertIn("mHeaderProtectionColor = managedTheme ? pureThemeColor", container)


class FirstLaunchStabilityContract(unittest.TestCase):
    def test_legacy_popup_migration_does_not_reload_unchanged_grid(self):
        popup = read("ui/popup/LauncherOptionsPopup.kt")
        migration = popup.split("suspend fun migrateLegacyPreferences(", 1)[1]
        self.assertIn("val currentOrder = optionOrder.get().first()", migration)
        self.assertIn("val migratedOrder = options.toOptionOrderString()", migration)
        self.assertIn("if (migratedOrder != currentOrder)", migration)
        self.assertLess(migration.index("if (migratedOrder != currentOrder)"),
                        migration.index("optionOrder.set(migratedOrder)"))
        self.assertLess(migration.index("optionOrder.set(migratedOrder)"),
                        migration.index("legacyPopupOptionsMigrated.set(true)"))

    def test_opaque_managed_surfaces_do_not_recreate_for_wallpaper_hints(self):
        themes = (ROOT / "src/com/android/launcher3/util/Themes.java").read_text()
        manager = (ROOT / "src/com/android/launcher3/util/WallpaperThemeManager.kt").read_text()
        self.assertIn("boolean hasWallpaperIndependentSurfaces(", themes)
        independent = themes.split("boolean hasWallpaperIndependentSurfaces(", 1)[1].split("}", 1)[0]
        self.assertIn("context instanceof Launcher", independent)
        self.assertIn("isPureThemeColor(WorkspaceBackground.resolveColor(context))", independent)
        self.assertIn("isThemeManagedDrawer(context)", independent)
        self.assertIn("if (WorkspaceBackgroundMath.isPureThemeColor(overlay)", themes)
        self.assertIn("supportsDarkText = overlay == Color.WHITE;", themes)
        self.assertIn("isMainColorDark = overlay == Color.BLACK;", themes)
        self.assertIn("else if (Color.alpha(overlay) != 0)", themes)
        self.assertIn("!Themes.hasWallpaperIndependentSurfaces(activity)", manager)
        self.assertIn("wallpaperThemeRes != Themes.getWallpaperThemeRes(activity)", manager)

    def test_theme_recreation_is_coalesced_and_callbacks_are_removed(self):
        manager = (ROOT / "src/com/android/launcher3/util/WallpaperThemeManager.kt").read_text()
        recreate = manager.split("fun recreateToUpdateTheme()", 1)[1].split("override fun onColorsChanged", 1)[0]
        self.assertIn("if (recreateToUpdateTheme || activity.isFinishing || activity.isDestroyed) return", recreate)
        self.assertLess(recreate.index("recreateToUpdateTheme = true"), recreate.index("activity.recreate()"))
        self.assertIn("if (destroyedActivity !== activity) return", manager)
        self.assertIn("activity.unregisterComponentCallbacks(this)", manager)
        self.assertIn("activity.unregisterActivityLifecycleCallbacks(this)", manager)
        self.assertIn("activity.application.unregisterActivityLifecycleCallbacks(this)", manager)


class WallpaperLifecycleContract(unittest.TestCase):
    def test_wallpaper_io_is_suspendable_and_has_one_serialized_owner(self):
        service = read("data/wallpaper/service/WallpaperService.kt")
        manager = read("wallpaper/WallpaperManagerCompat.kt")
        self.assertNotIn("runBlocking", service)
        self.assertIn("private val wallpaperMutex = Mutex()", service)
        self.assertIn("withContext(Dispatchers.IO)", service)
        self.assertGreaterEqual(service.count("wallpaperMutex.withLock"), 3)
        self.assertIn("if (onlyIfEmpty && existingWallpapers.isNotEmpty())", service)
        self.assertIn("catch (e: CancellationException)", service)
        self.assertIn("WallpaperService.INSTANCE.get(context)", manager)
        self.assertIn("onlyIfEmpty = true", manager)
        self.assertIn("seedWallpaperJob?.isActive != true", manager)
        self.assertNotIn("WallpaperService(context)", manager)

    def test_popup_does_not_block_or_open_after_leaving_home(self):
        launcher = read("LawnchairLauncher.kt")
        self.assertNotIn(".getTopWallpapers()", launcher)
        self.assertIn("wallpaperPopupJob = lifecycleScope.launch", launcher)
        self.assertIn("WallpaperService.INSTANCE.get(this@LawnchairLauncher).loadTopWallpapers()", launcher)
        self.assertIn("!hasBeenResumed() || !isInState(LauncherState.NORMAL)", launcher)
        self.assertIn("override fun onPause() {\n        wallpaperPopupJob?.cancel()", launcher)

    def test_carousel_cancels_view_work_without_aborting_user_wallpaper_action(self):
        view = read("ui/popup/WallpaperCarouselView.kt")
        model = read("data/wallpaper/model/WallpaperViewModel.kt")
        self.assertIn("override fun onAttachedToWindow()", view)
        self.assertIn("viewScope.cancel()", view)
        self.assertIn("if (cardView.parent !== this@WallpaperCarouselView)", view)
        self.assertIn("viewModel.applyWallpaper(wallpaper).join()", view)
        self.assertNotIn("CoroutineScope(Dispatchers.IO).launch", view)
        self.assertIn("fun applyWallpaper(wallpaper: Wallpaper) = viewModelScope.launch", model)
        self.assertIn("withContext(Dispatchers.IO)", model)
        self.assertIn("bitmap.recycle()", model)

    def test_close_contracts_release_owned_resources_without_throwing(self):
        paths = ("LawnchairLayoutFactory.kt", "LawnchairActivityCachingLogic.kt",
                 "NotificationManager.kt", "DeviceProfileOverrides.kt",
                 "icons/iconpack/IconPackProvider.kt", "icons/shape/IconShapeManager.kt",
                 "data/iconoverride/IconOverrideRepository.kt",
                 "data/wallpaper/service/WallpaperService.kt")
        for path in paths:
            self.assertNotIn('TODO("Not yet implemented")', read(path), path)
        notifications = read("NotificationManager.kt")
        icons = read("data/iconoverride/IconOverrideRepository.kt")
        self.assertIn("scope.cancel()", notifications)
        self.assertIn("notificationsMap.clear()", notifications)
        self.assertIn("scope.cancel()", icons)
        self.assertIn("updatePackageQueue.clear()", icons)
        self.assertIn("iconPacks.clear()", read("icons/iconpack/IconPackProvider.kt"))


class LauncherPerformanceContract(unittest.TestCase):
    def test_startup_does_not_block_on_manual_database_checkpoint(self):
        launcher = read("LawnchairLauncher.kt")
        startup = launcher.split("override fun onCreate(", 1)[1].split("override fun onNewIntent(", 1)[0]
        self.assertNotIn("checkpointSync()", startup)
        self.assertNotIn("wal_checkpoint", startup)

    def test_icon_reload_requires_opt_in_and_configured_pack(self):
        config = ET.parse(ROOT / "lawnchair/res/values/config.xml")
        self.assertEqual("false", config.find(".//bool[@name='config_default_always_reload_icons']").text)
        launcher = read("LawnchairLauncher.kt")
        method = launcher.split("private fun reloadIconsIfNeeded()", 1)[1].split("companion object", 1)[0]
        self.assertIn("prefs.iconPackPackage.get().isNotBlank() &&", method)
        self.assertIn("preferenceManager2.alwaysReloadIcons.firstCached()", method)
        self.assertLess(method.index("iconPackPackage"), method.index("model.reloadIfActive()"))

    def test_no_rebinding_of_disabled_predictions_on_state_or_resume(self):
        launcher = read("LawnchairLauncher.kt")
        self.assertNotIn("refreshPredictionContainersFromModel", launcher)
        self.assertNotIn("bindPredictedContainerInfo", launcher)
        quickstep = (ROOT / "quickstep/src/com/android/launcher3/uioverrides/QuickstepLauncher.java").read_text()
        self.assertNotIn("reapplyPredictionUi", quickstep)
        self.assertNotIn("HotseatPredictionController", quickstep)

    def test_wallpaper_blur_uses_one_source_bitmap(self):
        root = (ROOT / "src/com/android/launcher3/LauncherRootView.java").read_text()
        blur = root.split("private void setUpBlur(", 1)[1].split("private void handleSystemWindowInsets", 1)[0]
        self.assertEqual(1, blur.count("Bitmap.createBitmap("))
        self.assertEqual(1, blur.count("wallpaper.draw(canvas)"))
        self.assertIn("WallpaperManager.getInstance(context).getDrawable()", blur)
        self.assertIn("if (wallpaper == null)", blur)
        self.assertNotIn("getScaledWallpaperDrawable", root)
        self.assertIn("pref.getEnableWallpaperBlur().get()", root)
        self.assertIn(".blur(originalBitmap)", blur)


class StabilityAuditContract(unittest.TestCase):
    def test_missing_custom_font_has_default_and_stable_name(self):
        source = read("font/FontCache.kt")
        ttf = source.split("class TTFFont(", 1)[1].split("class SystemFont(", 1)[0]
        self.assertIn("FontFamily(typeface ?: Typeface.DEFAULT)", ttf)
        self.assertNotIn("typeface!!", ttf)
        self.assertIn("obj.put(KEY_FONT_NAME, actualName)", ttf)
        self.assertIn("takeIf { it.isAvailable } ?: defaultValue", read("preferences/BasePreferenceManager.kt"))

    def test_font_import_validates_and_cleans_up_off_main(self):
        source = read("font/FontCache.kt")
        method = source.split("fun addCustomFont(", 1)[1].split("override fun close()", 1)[0]
        self.assertIn('File.createTempFile("font-", ".tmp", cacheDir)', method)
        self.assertIn("TTFFont.createTypeface(temp)", method)
        self.assertIn("if (!temp.renameTo(file))", method)
        self.assertIn("finally {", method)
        self.assertIn("tmpFile?.delete()", method)
        self.assertIn("catch (e: Exception)", method)
        screen = read("ui/preferences/destinations/FontSelectionPreference.kt")
        self.assertIn("withContext(Dispatchers.IO) { fontCache.addCustomFont(uri) }", screen)

    def test_font_cache_bounded_without_cancelling_inflight_requests(self):
        cache = read("font/FontCache.kt")
        self.assertIn("MAX_CACHED_FONTS = 128", cache)
        self.assertIn("LinkedHashMap<Font, Deferred<LoadedFont?>>(16, 0.75f, true)", cache)
        self.assertIn("while (deferredFonts.size > MAX_CACHED_FONTS", cache)
        self.assertIn("if (iterator.next().value.isCompleted) iterator.remove()", cache)
        self.assertIn("deferred.invokeOnCompletion", cache)
        self.assertIn(".flowOn(Dispatchers.IO)", cache)
        self.assertIn("suspendCancellableCoroutine", cache)
        self.assertNotIn("family.variants.forEach { fontCache.preloadFont", read("ui/preferences/destinations/FontSelectionPreference.kt"))

    def test_singletons_close_safely(self):
        for path, cleanup in (
            ("font/FontCache.kt", "scope.cancel()"),
            ("font/FontManager.kt", "variableFonts.clear()"),
            ("font/googlefonts/GoogleFontsListing.kt", "scope.cancel()"),
            ("preferences/PreferenceManager.kt", "sp.unregisterOnSharedPreferenceChangeListener(this)"),
        ):
            method = read(path).split("override fun close()", 1)[1].split("\n    }", 1)[0]
            self.assertNotIn("TODO(", method, path)
            self.assertIn(cleanup, method, path)
        self.assertIn("deferredFonts.clear()", read("font/FontCache.kt"))

    def test_icon_count_is_collected_without_blocking_composition(self):
        settings = read("ui/preferences/destinations/HomeScreenPreferences.kt")
        self.assertIn("overrideRepo.observeCount() }.collectAsStateWithLifecycle(initialValue = 0)", settings)
        self.assertNotIn("collectAsStateBlocking()", settings)

    def test_launch_animation_has_safe_fallback(self):
        launcher = read("LawnchairLauncher.kt")
        method = launcher.split("private fun getActivityLaunchOptionsDefault(", 1)[1].split("override fun onResume()", 1)[0]
        self.assertIn("v == null || !v.isAttachedToWindow", method)
        self.assertIn("return makeDefaultActivityOptions(", method)
        self.assertNotIn("v!!", method)
        self.assertIn("makeClipRevealAnimation(", method)

    def test_wallpaper_permission_and_revocation_fallback(self):
        access = read("util/FileAccessManager.kt").split("private fun getCurrentWallpaperAccessState()", 1)[1].split("private fun getCurrentVisualMediaState()", 1)[0]
        self.assertIn("Environment.isExternalStorageManager()", access)
        self.assertIn("Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU", access)
        self.assertNotIn("READ_MEDIA_IMAGES", access)
        root = (ROOT / "src/com/android/launcher3/LauncherRootView.java").read_text()
        blur = root.split("private void setUpBlur(", 1)[1].split("private void handleSystemWindowInsets", 1)[0]
        self.assertIn("catch (SecurityException e)", blur)
        self.assertIn("if (wallpaper == null)", blur)

    def test_shortcut_icon_resolution_is_suspendable(self):
        config = read("gestures/config/GestureHandlerConfig.kt")
        self.assertIn("override suspend fun getShortcutIcon", config)
        self.assertIn("withContext(MODEL_EXECUTOR.asCoroutineDispatcher())", config)
        ui = read("gestures/ui/LawnchairShortcutActivity.kt")
        self.assertIn("lifecycleScope.launch", ui)
        self.assertIn("private suspend fun saveChanges", ui)
        self.assertIn("selectedHandler.getShortcutIcon(context)", ui)
        self.assertNotIn("selectedHandler.getIcon(context)", ui)
        self.assertIn("catch (e: CancellationException)", ui)

    def test_okhttp_initializes_without_reenabling_startup(self):
        source = read("LawnchairApp.kt")
        self.assertIn("OkHttp.initialize(applicationContext)", source)
        manifest = (ROOT / "AndroidManifest-common.xml").read_text()
        self.assertIn('android:name="androidx.startup.InitializationProvider"', manifest)
        self.assertIn('tools:node="remove"', manifest)

    def test_flow_skips_duplicate_initial_and_preserves_new_values(self):
        flow = read("util/FlowUtils.kt").split("fun <T> Flow<T>.subscribeBlocking(", 1)[1].split("fun <T> Flow<T>.observeOnce(", 1)[0]
        self.assertIn("var previous = firstBlocking()", flow)
        self.assertIn("if (it != previous)", flow)
        self.assertLess(flow.index(".distinctUntilChanged()"), flow.index(".onEach"))
        self.assertNotIn(".drop(1)", flow)


class SettingsRemovalContract(unittest.TestCase):
    def test_requested_settings_removed_from_ui_and_search(self):
        general = read("ui/preferences/destinations/GeneralPreferences.kt")
        drawer = read("ui/preferences/destinations/AppDrawerPreferences.kt")
        dashboard = read("ui/preferences/destinations/PreferencesDashboard.kt")
        index = read("ui/preferences/destinations/SettingsSearchIndex.kt")
        for label in ("themed_icon_title", "live_information_label",
                      "privacy_crash_upload", "privacy_network_title"):
            for source in (general, index):
                self.assertNotIn("R.string." + label, source)
        for label in ("pref_all_apps_remember_position_title", "pref_all_apps_show_scrollbar_title"):
            for source in (drawer, index):
                self.assertNotIn("R.string." + label, source)
        self.assertNotIn("onNavigate(About)", dashboard)
        self.assertNotIn("R.string.about_label", index)
        self.assertIn("destination = GeneralIconPack", general)
        self.assertIn("destination = GeneralIconShape", general)
        self.assertIn("destination = AboutLicenses", general)
        self.assertIn("IconAppearancePreferences", drawer)

    def test_old_links_cannot_reopen_removed_screens(self):
        nav = read("ui/preferences/navigation/PreferenceNavigation.kt")
        for function in ("ThemedIconsPreferences", "About"):
            self.assertNotIn("{ " + function + "() }", nav)
        self.assertIn("{ Acknowledgements() }", nav)

    def test_restored_settings_cannot_reactivate_removed_functions(self):
        checks = (
            ("preferences2/PreferenceManager2.kt", ("all_apps_remember_position", "all_apps_show_scrollbar")),
            ("ui/preferences/data/liveinfo/LiveInformationManager.kt", ("enabled",)),
        )
        for path, keys in checks:
            source = read(path)
            for key in keys:
                block = source.split(f'name = "{key}"', 1)[1].split("\n    )", 1)[0]
                for expression in ("defaultValue = false", "parse = { _: Boolean -> false }", "save = { _: Boolean -> false }"):
                    self.assertIn(expression, block)
        prefs = read("preferences/PreferenceManager.kt")
        for key in ("pref_allowExternalCrashReportUpload", "themed_icons", "drawer_themed_icons",
                    "pref_forceIconMonochrome", "pref_prioritizeThemedIconSource"):
            line = next(line for line in prefs.splitlines() if f'BoolPref("{key}",' in line)
            self.assertIn("false", line)
            self.assertTrue(line.endswith(".fixedValue()"))

    def test_advanced_icons_restored_and_fully_localized(self):
        general = read("ui/preferences/destinations/GeneralPreferences.kt")
        index = read("ui/preferences/destinations/SettingsSearchIndex.kt")
        nav = read("ui/preferences/navigation/PreferenceNavigation.kt")
        self.assertIn("destination = GeneralAdvancedIcons", general)
        self.assertIn("destination = GeneralAdvancedIcons", index)
        self.assertIn("{ AdvancedIconPreferences() }", nav)
        screen = read("ui/preferences/destinations/icons/AdvancedIconPreferences.kt")
        import re
        keys = set(re.findall(r"R\.string\.([a-z_]+)", screen))
        self.assertEqual(10, len(keys))
        resources = ET.parse(ROOT / "lawnchair/res/values-es/strings.xml")
        for key in keys:
            matches = resources.findall(f".//string[@name='{key}']")
            self.assertEqual(1, len(matches), key)
            self.assertTrue(matches[0].text.strip(), key)
        prefs = read("preferences2/PreferenceManager2.kt")
        block = prefs.split("val alwaysReloadIcons = preference(", 1)[1].split("\n    )", 1)[0]
        self.assertIn("R.bool.config_default_always_reload_icons", block)
        self.assertNotIn("parse = { _: Boolean -> false }", block)
        self.assertNotIn("save = { _: Boolean -> false }", block)

    def test_no_live_info_and_scroll_restore_work_in_active_screens(self):
        dashboard = read("ui/preferences/destinations/PreferencesDashboard.kt")
        self.assertNotIn("SyncLiveInformation()", dashboard)
        self.assertNotIn("AnnouncementPreference()", dashboard)
        launcher = read("LawnchairLauncher.kt")
        self.assertNotIn("rememberPositionStateListener", launcher)
        self.assertNotIn("preferenceManager2.rememberPosition.get()", launcher)
        self.assertNotIn("getThemedIconPacksInstalled", launcher)


class SelectiveUpstreamContract(unittest.TestCase):
    def test_restore_precedes_application_initialization(self):
        app = read("LawnchairApp.kt")
        self.assertIn("if (isMainProcess) LawnchairBackup.applyPendingRestore(this)", app)
        self.assertIn("if (isMainProcess) LawnchairBackup.finishPendingRestore(this)", app)
        self.assertLess(app.index("LawnchairBackup.applyPendingRestore(this)"), app.index("super.onCreate()"))
        self.assertLess(app.index("super.onCreate()"), app.index("LawnchairBackup.finishPendingRestore(this)"))

    def test_db_cleanup_uses_open_database(self):
        app = read("LawnchairApp.kt")
        controller = (ROOT / "src/com/android/launcher3/model/ModelDbController.java").read_text()
        self.assertIn("openDbName != InvariantDeviceProfile.INSTANCE.get(this).dbFile", app)
        self.assertIn("app.cleanUpDatabases(mOpenHelper.getDatabaseName())", controller)
        self.assertIn("LauncherDbMigration.prepareDatabase", controller)

    def test_folder_cover_preserves_icon_appearance(self):
        icon = (ROOT / "src/com/android/launcher3/folder/FolderIcon.java").read_text()
        draw = icon.split("public void drawCoverIcon(Canvas canvas)", 1)[1].split("public void", 1)[0]
        self.assertIn("if (mCoverDrawable == null) return;", draw)
        self.assertIn("getPreviewAppearance().drawIcon(canvas, mCoverDrawable)", draw)
        adaptive = (ROOT / "src/com/android/launcher3/dragndrop/FolderAdaptiveIcon.java").read_text()
        self.assertIn("icon.drawCoverIcon(foregroundCanvas)", adaptive)

    def test_gesture_exclusion_respects_mandatory_inset(self):
        root = (ROOT / "src/com/android/launcher3/LauncherRootView.java").read_text()
        self.assertIn("getHeight() - getBottomSystemGestureInset()", root)
        self.assertIn("WindowInsets.Type.mandatorySystemGestures()", root)

    def test_preview_build_keeps_existing_blur_and_identity(self):
        build = (ROOT / "build.gradle").read_text()
        self.assertIn("implementation libs.hoko.blur", build)
        self.assertNotIn("libs.shizuku", build)
        self.assertNotIn("libs.blur.engine", build)
        self.assertIn("automaticGenerationDuringBuild = false", build)
        self.assertIn("app.lawnchair.preview", build)

    def test_new_accessibility_and_cover_strings_are_localized(self):
        for locale in ("values", "values-es"):
            resources = ET.parse(ROOT / "lawnchair/res" / locale / "strings.xml")
            for key in ("more_options", "back", "enable_cover_mode_description", "launch_cover_app"):
                matches = resources.findall(f".//string[@name='{key}']")
                self.assertEqual(1, len(matches), key)
                self.assertTrue(matches[0].text.strip(), key)



class DrawerSystemInsetsContract(unittest.TestCase):
    def test_phone_background_uses_actual_window_status_bar_visibility(self):
        drawer = read("allapps/views/SearchContainerView.kt")
        self.assertIn("rootWindowInsets ?: insets", drawer)
        self.assertIn("actualInsets.isVisible(WindowInsets.Type.statusBars())", drawer)
        self.assertIn("windowStatusBarVisible = visible", drawer)
        self.assertIn("windowStatusBarVisible ?: requestedStatusBarVisible", drawer)
        self.assertIn("shouldExtendDrawerBackgroundToTop() = !isDrawerStatusBarVisible()", drawer)

    def test_phone_cutout_is_not_capped_by_normalized_insets(self):
        drawer = read("allapps/views/SearchContainerView.kt")
        self.assertIn("getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout())", drawer)
        self.assertIn("insets.displayCutout?.safeInsetTop", drawer)
        phone_policy = drawer.split("// The normalized device-profile inset", 1)[1].split("fun updateStatusBarVisibility", 1)[0]
        self.assertIn("maxOf(insets.top, windowStatusBarTop, safeTop)", phone_policy)
        self.assertRegex(phone_policy, r"else \{\s+safeTop\s+\}")
        self.assertNotIn("coerceIn", phone_policy)

    def test_tablet_layout_and_visibility_updates_are_preserved(self):
        drawer = read("allapps/views/SearchContainerView.kt")
        self.assertIn("if (isTablet) requestedStatusBarVisible", drawer)
        self.assertIn("if (requestedStatusBarVisible) insets.top else safeTop.coerceIn(0, insets.top)", drawer)
        renderer = (ROOT / "src/com/android/launcher3/allapps/ActivityAllAppsContainerView.java").read_text()
        self.assertIn("!mActivityContext.getDeviceProfile().getDeviceProperties().isTablet()", renderer)
        dispatch = drawer.split("override fun dispatchApplyWindowInsets", 1)[1]
        self.assertIn("cutoutChanged && !requestedStatusBarVisible", dispatch)
        self.assertIn("cutoutChanged || visibilityChanged || (visible && statusTopChanged)", dispatch)
        self.assertLess(dispatch.index("windowStatusBarVisible = visible"), dispatch.index("setInsets("))
        self.assertIn("invalidateHeader()", dispatch)
        self.assertIn("return super.dispatchApplyWindowInsets(insets)", dispatch)
        detach = drawer.split("override fun onDetachedFromWindow", 1)[1].split("override fun dispatchApplyWindowInsets", 1)[0]
        self.assertIn("windowStatusBarVisible = null", detach)
        self.assertIn("displayCutoutTop = null", detach)


class ManualHotseatContract(unittest.TestCase):
    def test_only_manual_hotseat_placement_remains(self):
        self.assertFalse((ROOT / "quickstep/src/com/android/launcher3/hybridhotseat/HotseatEduController.java").exists())
        self.assertNotIn("makeSpaceForHotseatMigration", (ROOT / "src/com/android/launcher3/CellLayout.java").read_text())
        callbacks = (ROOT / "quickstep/src/com/android/launcher3/taskbar/TaskbarModelCallbacks.java").read_text()
        self.assertIn("mHotseatItems.get(i)", callbacks)
        self.assertNotIn("mPredictedItems", callbacks)

if __name__ == "__main__":
    unittest.main(verbosity=2)
