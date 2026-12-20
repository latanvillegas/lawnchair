"""Source-level contract checks (not a substitute for device traffic tests)."""
from pathlib import Path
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
            "config_default_enable_smartspace",
            "config_default_show_suggested_apps_at_drawer_top",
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
        for key in ("work_profile_tab_container_background", "enable_global_prediction",
                    "enable_wallpaper_depth_effect", "show_deck_layout"):
            self.assertIn(f'key = booleanPreferencesKey(name = "{key}"),\n        defaultValue = false,', prefs2)

    def test_smartspace_providers_pause_when_screen_is_off(self):
        flow = read("util/FlowUtils.kt")
        self.assertIn("fun interactiveScreenFlow(context: Context): Flow<Boolean>", flow)
        self.assertIn("powerManager?.isInteractive == true", flow)
        self.assertIn("addAction(Intent.ACTION_SCREEN_OFF)", flow)
        self.assertIn("addAction(Intent.ACTION_SCREEN_ON)", flow)
        self.assertIn("awaitClose { appContext.unregisterReceiver(receiver) }", flow)
        provider = read("smartspace/provider/SmartspaceProvider.kt")
        self.assertIn("interactiveScreenFlow(context)", provider)
        self.assertIn(".flatMapLatest { interactive ->", provider)
        self.assertIn("emptyFlow()", provider)
        self.assertIn("SharingStarted.WhileSubscribed()", provider)
        self.assertIn("scope.cancel()", provider)
        self.assertIn("val dataSources by lazy", provider)
        host = read("HeadlessWidgetsManager.kt")
        self.assertIn("interactiveScreenFlow(context)", host)
        self.assertIn(".onEach(::updateListening)", host)
        self.assertIn("host.stopListening()", host)
        self.assertIn("updateListening(false)", host)

    def test_smartspace_clock_pauses_and_ticks_by_minute(self):
        clock = read("smartspace/IcuDateTextView.kt")
        self.assertIn("powerManager?.isInteractive == true", clock)
        self.assertIn("if (!canUpdateTime()) return", clock)
        self.assertIn("60_000L - System.currentTimeMillis() % 60_000L", clock)
        self.assertIn("Intent.ACTION_SCREEN_OFF", clock)
        self.assertIn("Intent.ACTION_SCREEN_ON", clock)
        self.assertIn("handler?.removeCallbacks(ticker)", clock)
        self.assertIn("override fun onDetachedFromWindow()", clock)
        self.assertNotIn("uptimeMillis + (1000", clock)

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
            "pref_show_hotseat": "false", "enable_smartspace": "false",
            "hide_app_drawer_search_bar": "true", "enable_global_prediction": "false",
            "show_suggested_apps_at_drawer_top": "false", "auto_show_keyboard_in_drawer": "false",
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

    def test_widget_hosts_and_entry_points_disabled(self):
        self.assertIn("WIDGETS_ENABLED = false", read("PrunedFeatures.java"))
        for path in (
            "src/com/android/launcher3/widget/LauncherWidgetHolder.java",
            "src/com/android/launcher3/model/WidgetsModel.java",
            "quickstep/src/com/android/launcher3/uioverrides/QuickstepWidgetHolder.java",
            "quickstep/src/com/android/launcher3/uioverrides/QuickstepAppWidgetHostProvider.kt",
        ):
            self.assertIn("PrunedFeatures", (ROOT / path).read_text())
        manifest = (ROOT / "AndroidManifest-common.xml").read_text()
        self.assertNotIn("CONFIRM_PIN_APPWIDGET", manifest)
        self.assertIn("CONFIRM_PIN_SHORTCUT", manifest)
        self.assertNotIn("APPWIDGET_HOST_RESTORED", manifest)
        manifest = (ROOT / "lawnchair/AndroidManifest.xml").read_text()
        self.assertNotIn("SmartspaceAppWidgetProvider", manifest)
        loader = (ROOT / "src/com/android/launcher3/model/WorkspaceItemProcessor.kt").read_text()
        self.assertIn("Favorites.ITEM_TYPE_CUSTOM_APPWIDGET -> Unit", loader)
        self.assertIn('filterNot { it.identifier == "widgets" }', read("ui/popup/LauncherOptionsPopup.kt"))
        self.assertIn("if (!PrunedFeatures.WIDGETS_ENABLED) return emptyFlow()", read("HeadlessWidgetsManager.kt"))

    def test_predictions_are_empty_and_not_registered(self):
        delegate = read("predictions/LawnchairModelDelegate.kt")
        self.assertIn("PredictedContainerInfo(state.containerId, emptyList())", delegate)
        self.assertIn("override fun recreatePredictors() = Unit", delegate)
        self.assertNotIn("LawnchairAppPredictor(context)", delegate)
        parent = (ROOT / "quickstep/src/com/android/launcher3/model/QuickstepModelDelegate.java").read_text()
        self.assertNotIn("LOGS_CONSUMER.add(mAppEventProducer)", parent)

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
        self.assertIn("allAppsState && color == 0xff000000", policy)
        # Both animated and direct/gesture-completion paths must use the same policy.
        self.assertIn("root.getWorkspaceBackgroundProgressForState(state)", animation)
        self.assertIn("root.getWorkspaceBackgroundProgressForState(state)", launcher)
        self.assertNotIn("LauncherRootView.workspaceBackgroundProgressForState(state)", animation)
        self.assertNotIn("LauncherRootView.workspaceBackgroundProgressForState(state)", launcher)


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
        self.assertIn("PREDICTIONS_ENABLED = false", read("PrunedFeatures.java"))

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


class StableReleaseContractTest(unittest.TestCase):
    def test_release_registers_the_same_focused_jvm_suite(self):
        gradle = (ROOT / "build.gradle").read_text(encoding="utf-8")
        self.assertIn('if (lawnchairPreview || requireReleaseSigning) {\n    def compiler', gradle)
        self.assertEqual(1, gradle.count('tasks.register("previewIconAppearanceTest", JavaExec)'))
        workflow = (ROOT / ".github/workflows/mainlatan-release.yml").read_text(encoding="utf-8")
        self.assertIn("-PlawnchairRelease=true :previewIconAppearanceTest :assembleLawnWithQuickstepGithubRelease", workflow)
        self.assertIn("grep -Fx 'OK (11 tests)'", workflow)

    def test_preview_and_release_are_mutually_exclusive(self):
        gradle = (ROOT / "build.gradle").read_text(encoding="utf-8")
        self.assertIn('lawnchairRelease || (ciBuild && ciRef == "refs/heads/mainlatan")', gradle)
        guard = gradle.index("if (lawnchairPreview && requireReleaseSigning)")
        self.assertLess(guard, gradle.index("android {", guard))
        self.assertIn("throw new GradleException", gradle[guard:gradle.index("final def isReleaseBuild")])
        self.assertIn("else if (requireReleaseSigning)", gradle)
        self.assertIn("storeType 'PKCS12'", gradle)

    def test_production_signing_requires_both_apk_signature_schemes(self):
        gradle = (ROOT / "build.gradle").read_text(encoding="utf-8")
        production = gradle.split("} else if (requireReleaseSigning) {", 1)[1].split("    } else {", 1)[0]
        self.assertIn("enableV2Signing = true", production)
        self.assertIn("enableV3Signing = true", production)
        workflow = (ROOT / ".github/workflows/mainlatan-release.yml").read_text(encoding="utf-8")
        for scheme in ("v2", "v3"):
            self.assertIn(f"grep -Fx 'Verified using {scheme} scheme (APK Signature Scheme {scheme}): true'", workflow)

    def test_stable_metadata_and_certificate_are_pinned(self):
        gradle = (ROOT / "build.gradle").read_text(encoding="utf-8")
        self.assertIn('final def isReleaseBuild = requireReleaseSigning ||', gradle)
        self.assertIn('final def releaseName = requireReleaseSigning ? "Stable" : "Beta 1"', gradle)
        self.assertIn("versionCode 16_00_02_01_00", gradle)
        self.assertIn("applicationId(lawnchairPreview ? 'app.lawnchair.preview' : 'app.lawnchair')", gradle)
        workflow = (ROOT / ".github/workflows/mainlatan-release.yml").read_text(encoding="utf-8")
        self.assertIn(r"^package: name='app\.lawnchair' versionCode='1600020100' versionName='16\.Stable'([[:space:]]|$)", workflow)
        self.assertIn("988e8b1b5f32ad882df99c11a8ee43ac0763e807ce6e3602bcd2d5377299186d", workflow)
        self.assertIn('test "$expected" = "$actual"', workflow)
        self.assertIn("assert count > 0", workflow)


if __name__ == "__main__":
    unittest.main(verbosity=2)
