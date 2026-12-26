package dev.shrekbytes.waqfah.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.shrekbytes.waqfah.data.monitoredapp.MonitoredAppState
import dev.shrekbytes.waqfah.data.repository.PermissionsRepository
import dev.shrekbytes.waqfah.data.repository.QuranRepository
import dev.shrekbytes.waqfah.data.repository.ReadingProgressRepository
import dev.shrekbytes.waqfah.data.repository.SettingsRepository
import dev.shrekbytes.waqfah.data.model.AppLanguage
import dev.shrekbytes.waqfah.detection.MonitorSupervisor
import dev.shrekbytes.waqfah.ui.theme.AccentColor
import dev.shrekbytes.waqfah.ui.theme.AppTheme
import dev.shrekbytes.waqfah.ui.theme.hasAccentPicker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isActive: Boolean = true,
    // Toggled on, but a required permission is missing: nothing is watching.
    val isBlocked: Boolean = false,
    val theme: AppTheme = AppTheme.SYSTEM,
    val accentColor: AccentColor = AccentColor.SAGE,
    val showAccentPicker: Boolean = true,
    val readCount: Int = 0,
    val totalCount: Int = 0,
    val progressPercent: Int = 0,
    val monitoredAppCount: Int = 0,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val readingProgressRepository: ReadingProgressRepository,
    private val monitoredAppState: MonitoredAppState,
    private val supervisor: MonitorSupervisor,
    private val permissionsRepository: PermissionsRepository,
    quranRepository: QuranRepository,
) : ViewModel() {

    private val totalCount = MutableStateFlow(0)
    private val permissionsMissing = MutableStateFlow(!permissionsRepository.hasRequiredPermissions())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.loadedPreferences.filterNotNull(),
        readingProgressRepository.readCount,
        monitoredAppState.monitoredPackages,
        totalCount,
        permissionsMissing,
    ) { prefs, readCount, monitored, total, missing ->
        SettingsUiState(
            isActive = prefs.appActive,
            isBlocked = prefs.appActive && missing,
            theme = prefs.theme,
            accentColor = prefs.accentColor,
            showAccentPicker = prefs.theme.hasAccentPicker,
            readCount = readCount,
            totalCount = total,
            progressPercent = if (total > 0) (readCount * 100 / total) else 0,
            monitoredAppCount = monitored.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    init {
        viewModelScope.launch { totalCount.value = quranRepository.totalVerseCount() }
    }

    // Permissions change only in system settings, so every return re-reads them.
    fun refreshPermissions() {
        permissionsMissing.value = !permissionsRepository.hasRequiredPermissions()
    }

    // Reads the persisted value rather than uiState, whose seed renders the
    // defaults until DataStore's first emission (wrong for a user who toggled
    // off — a knowingly accepted frame, not an actionable lie: this flip
    // always awaits persisted truth). Whether the flip starts or stops the
    // monitor — permissions gate and all — is the MonitorSupervisor's rule;
    // this toggle persists the intent and hands the event over. The service
    // lifetime mirrors the toggle exactly: turning Waqfah off tears the
    // monitor down (notification included), turning it back on restarts it
    // immediately — the user is looking at the switch, so waiting for a
    // MainActivity resume would feel broken.
    fun toggleActive() = viewModelScope.launch {
        val activate = !settingsRepository.preferences.first().appActive
        settingsRepository.setAppActive(activate)
        supervisor.sync(MonitorSupervisor.Reason.TOGGLE)
    }

    fun setTheme(theme: AppTheme) = viewModelScope.launch { settingsRepository.setTheme(theme) }
    fun setAccentColor(color: AccentColor) = viewModelScope.launch { settingsRepository.setAccentColor(color) }

    // AppCompatDelegate's per-app locale is the only record of the app
    // language — read it back rather than keeping a copy that can drift.
    fun currentAppLanguage(): AppLanguage =
        AppLanguage.fromLanguage(AppCompatDelegate.getApplicationLocales()[0]?.language)

    // Applied immediately, nothing awaited first. AppCompatDelegate persists
    // the choice itself (the system on Android 13+, autoStoreLocales below)
    // and applies it to every activity; MainActivity takes the change in
    // place (configChanges in the manifest) instead of being recreated.
    fun setAppLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(
            language.languageTag?.let(LocaleListCompat::forLanguageTags) ?: LocaleListCompat.getEmptyLocaleList(),
        )
    }

    fun resetProgress() = viewModelScope.launch {
        readingProgressRepository.resetAll()
    }
}
