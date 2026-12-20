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
        self.assertIn("defaultValue = QsbSearchProvider.resolveDefault(context)", prefs)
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
        for name in ("privacy_network_title", "privacy_web_suggestions", "privacy_crash_upload"):
            self.assertIn("R.string." + name, index)

if __name__ == "__main__":
    unittest.main(verbosity=2)
