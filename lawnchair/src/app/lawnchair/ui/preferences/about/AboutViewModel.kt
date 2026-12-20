package app.lawnchair.ui.preferences.about

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.lawnchair.preferences.PreferenceManager
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.preferences2.firstCached
import com.android.launcher3.BuildConfig
import com.android.launcher3.R
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.create

class AboutViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val prefs: PreferenceManager = PreferenceManager.getInstance(application)
    private val prefs2: PreferenceManager2 = PreferenceManager2.getInstance(application)

    private val nightlyBuildsRepository = if (BuildConfig.APPLICATION_ID.contains("nightly") &&
        prefs2.autoUpdaterNightly.firstCached()
    ) {
        NightlyBuildsRepository(
            applicationContext = application,
            api = gitHubApiRetrofit.create(),
        )
    } else {
        null
    }

    val uiState: StateFlow<AboutUiState>
        field = MutableStateFlow(AboutUiState())

    val updateState: StateFlow<UpdateState> = nightlyBuildsRepository?.updateState
        ?: MutableStateFlow(UpdateState.Hidden)

    init {
        uiState.update {
            it.copy(
                versionName = if (prefs.hideVersionInfo.get()) {
                    prefs.pseudonymVersion.get() + " (pseudonym)"
                } else {
                    BuildConfig.VERSION_NAME
                },
                commitHash = BuildConfig.COMMIT_HASH,
                coreTeam = team,
                supportAndPr = supportAndPr,
                topLinks = topLinks,
                bottomLinks = bottomLinks,
            )
        }

        nightlyBuildsRepository?.let { repository ->
            repository.checkForUpdate()
            viewModelScope.launch {
                repository.updateState.collect { state ->
                    uiState.update { it.copy(updateState = state) }
                }
            }
        }
    }

    fun downloadUpdate() {
        nightlyBuildsRepository?.downloadUpdate()
    }

    fun installUpdate(file: File, forceInstall: Boolean = false) {
        nightlyBuildsRepository?.installUpdate(file, forceInstall)
    }

    fun resetToDownloaded(file: File) {
        nightlyBuildsRepository?.resetToDownloaded(file)
    }

    companion object {
        private val team = listOf(
            TeamMember(
                name = "Amogh Lele",
                role = Role.Development,
                socialUrl = "https://github.com/sphericalkat",
            ),
            TeamMember(
                name = "Antonio J. Roa Valverde",
                role = Role.Development,
                socialUrl = "https://x.com/6020peaks",
            ),
            TeamMember(
                name = "David Sn",
                role = Role.DevOps,
                socialUrl = "https://codebucket.de",
            ),
            TeamMember(
                name = "Zongle Wang",
                role = Role.Development,
                socialUrl = "https://github.com/Goooler",
            ),
            TeamMember(
                name = "Harsh Shandilya",
                role = Role.Development,
                socialUrl = "https://github.com/msfjarvis",
            ),
            TeamMember(
                name = "John Andrew Camu (MrSluffy)",
                role = Role.Development,
                socialUrl = "https://github.com/MrSluffy",
            ),
            TeamMember(
                name = "Kshitij Gupta",
                role = Role.Development,
                socialUrl = "https://x.com/Agent_Fabulous",
            ),
            TeamMember(
                name = "Manuel Lorenzo",
                role = Role.Development,
                socialUrl = "https://x.com/noloman",
            ),
            TeamMember(
                name = "paphonb",
                role = Role.Development,
                socialUrl = "https://x.com/paphonb",
            ),
            TeamMember(
                name = "raphtlw",
                role = Role.Development,
                socialUrl = "https://x.com/raphtlw",
            ),
            TeamMember(
                name = "Rhyse Simpson",
                role = Role.QuickSwitchMaintenance,
                socialUrl = "https://x.com/skittles9823",
            ),
            TeamMember(
                name = "Pun Butrach",
                role = Role.Development,
                socialUrl = "https://github.com/validcube",
            ),
            TeamMember(
                name = "SuperDragonXD",
                role = Role.Development,
                socialUrl = "https://github.com/SuperDragonXD",
            ),
            TeamMember(
                name = "Yasan Glass",
                role = Role.Development,
                socialUrl = "https://yasan.glass",
            ),
        )

        private val topLinks = listOf(
            Link(
                iconResId = R.drawable.ic_new_releases,
                labelResId = R.string.news,
                url = "https://t.me/lawnchairci",
            ),
            Link(
                iconResId = R.drawable.ic_help,
                labelResId = R.string.support,
                url = "https://lawnchair.app/support",
            ),
            Link(
                iconResId = R.drawable.ic_github,
                labelResId = R.string.github,
                url = "https://github.com/LawnchairLauncher/lawnchair",
            ),
            Link(
                iconResId = R.drawable.ic_translate,
                labelResId = R.string.translate,
                url = "https://lawnchair.crowdin.com/lawnchair",
            ),
            Link(
                iconResId = R.drawable.ic_open_collective,
                labelResId = R.string.donate,
                url = "https://opencollective.com/lawnchair",
            ),
        )

        private val bottomLinks = listOf(
            Link(
                iconResId = R.drawable.ic_telegram,
                labelResId = R.string.telegram,
                url = "https://t.me/lccommunity",
            ),
            Link(
                iconResId = R.drawable.ic_discord,
                labelResId = R.string.discord,
                url = "https://discord.com/invite/3x8qNWxgGZ",
            ),
            Link(
                iconResId = R.drawable.ic_x_twitter,
                labelResId = R.string.x_twitter,
                url = "https://x.com/lawnchairapp",
            ),
        )

        private val supportAndPr = listOf(
            TeamMember(
                name = "Daniel Souza",
                role = Role.Support,
                socialUrl = "https://github.com/DanGLVK",
            ),
            TeamMember(
                name = "Giuseppe Longobardo",
                role = Role.Support,
                socialUrl = "https://github.com/joseph-20",
            ),
            TeamMember(
                name = "Rik Koedoot",
                role = Role.SupportAndPr,
                socialUrl = "https://github.com/RikKoedoot",
            ),
        )
    }
}
