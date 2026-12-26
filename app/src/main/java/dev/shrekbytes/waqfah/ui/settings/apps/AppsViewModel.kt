package dev.shrekbytes.waqfah.ui.settings.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.shrekbytes.waqfah.data.model.InstalledApp
import dev.shrekbytes.waqfah.data.model.PreferenceLimits
import dev.shrekbytes.waqfah.data.model.UserPreferences
import dev.shrekbytes.waqfah.data.installedapp.InstalledAppCatalog
import dev.shrekbytes.waqfah.data.monitoredapp.MonitoredAppState
import dev.shrekbytes.waqfah.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppRowState(val app: InstalledApp, val isMonitored: Boolean, val pinnedTop: Boolean)

// An installed app plus whether it was monitored when the list was opened (see
// AppListSession).
internal data class LoadedApp(val app: InstalledApp, val pinnedTop: Boolean)

// Search semantics for the monitored-apps list: labels match as
// case-insensitive substrings of the TRIMMED query, so stray keyboard
// whitespace can't blank the list (same rule as the go-to list's
// filterSurahRows). Pure so AppsFilterTest can pin it on the JVM.
internal fun filterLoadedApps(apps: List<LoadedApp>, query: String): List<LoadedApp> {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return apps
    return apps.filter { it.app.label.contains(trimmed, ignoreCase = true) }
}

data class AppsUiState(
    // Seed and cooldownMinutes below both render UserPreferences()'s own
    // default for "not yet loaded" — a decision made at the null mapping, not
    // a coincidence of equal literals.
    val cooldownMinutes: Int = UserPreferences().cooldownMinutes,
    val searchQuery: String = "",
    val apps: List<AppRowState> = emptyList(),
    // True until the first InstalledAppCatalog.load() completes — apps.isEmpty() alone
    // can't tell "still loading" from "no search hits".
    val isLoading: Boolean = true,
)

@HiltViewModel
class AppsViewModel @Inject constructor(
    private val monitoredAppState: MonitoredAppState,
    installedAppCatalog: InstalledAppCatalog,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val appList = AppListSession(installedAppCatalog, monitoredAppState)
    private var scan: Job? = null
    private var lastOpening: Long? = null

    // Narrowed to cooldownMinutes only so unrelated preference changes don't
    // rebuild the whole filtered list. Null (not yet loaded) maps to the
    // same default the uiState seed renders.
    private val cooldownMinutes = settingsRepository.loadedPreferences
        .map { it?.cooldownMinutes ?: UserPreferences().cooldownMinutes }
        .distinctUntilChanged()

    val uiState: StateFlow<AppsUiState> = combine(
        cooldownMinutes,
        monitoredAppState.monitoredPackages,
        searchQuery,
        appList.apps,
    ) { cooldown, monitored, query, allApps ->
        val monitoredIds = monitored
        AppsUiState(
            cooldownMinutes = cooldown,
            searchQuery = query,
            apps = filterLoadedApps(allApps.orEmpty(), query)
                .map { AppRowState(it.app, it.app.packageName in monitoredIds, it.pinnedTop) }
                // Monitored-at-open apps float to the top; sortByDescending is
                // stable, so each group stays alphabetized. Toggling only flips
                // the checkbox — the reorder lands on the next list open.
                .sortedByDescending { it.pinnedTop },
            isLoading = allApps == null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppsUiState())

    // The list screen came to the foreground; see AppListSession for [opening].
    // A search belongs to the opening it was typed in.
    fun onListResumed(opening: Long) {
        if (opening != lastOpening) {
            lastOpening = opening
            searchQuery.value = ""
        }
        scan?.cancel()
        scan = viewModelScope.launch { appList.refresh(opening) }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggle(app: InstalledApp) = viewModelScope.launch {
        monitoredAppState.toggle(app.packageName)
    }

    fun setCooldown(minutes: Int) = viewModelScope.launch {
        settingsRepository.setCooldownMinutes(
            minutes.coerceIn(PreferenceLimits.COOLDOWN_MIN_MINUTES, PreferenceLimits.COOLDOWN_MAX_MINUTES),
        )
    }
}
