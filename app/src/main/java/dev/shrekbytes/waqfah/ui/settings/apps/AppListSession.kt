package dev.shrekbytes.waqfah.ui.settings.apps

import dev.shrekbytes.waqfah.data.installedapp.InstalledAppCatalog
import dev.shrekbytes.waqfah.data.monitoredapp.MonitoredAppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

// The installed apps behind the monitored-apps list, and who is pinned to the
// top of it. The ViewModel is scoped to the activity and outlives the screen,
// so "the list was opened" has to be said rather than inferred: the screen
// passes a token that stays the same across a rotation or a trip to another app
// and differs the next time the list is opened.
//
// Every resume rescans, so an app installed while the list was in the
// background is there on return. Only a new opening moves the pins, so live
// toggles never reshuffle rows under the user's finger.
internal class AppListSession(
    private val catalog: InstalledAppCatalog,
    private val monitoredAppState: MonitoredAppState,
) {
    // Null until the first scan completes; a rescan keeps the previous list up.
    private val _apps = MutableStateFlow<List<LoadedApp>?>(null)
    val apps: StateFlow<List<LoadedApp>?> = _apps.asStateFlow()

    private var pinned: Set<String> = emptySet()
    private var pinnedFor: Long? = null

    suspend fun refresh(opening: Long) {
        if (opening != pinnedFor) {
            pinned = monitoredAppState.monitoredPackages.first()
            pinnedFor = opening
            // Ahead of the scan, so the rows settle as the screen opens rather
            // than when the scan lands.
            _apps.value = _apps.value?.map { it.copy(pinnedTop = it.app.packageName in pinned) }
        }
        _apps.value = catalog.load().map { LoadedApp(it, it.packageName in pinned) }
    }
}
