package dev.shrekbytes.waqfah

import dev.shrekbytes.waqfah.data.installedapp.InstalledAppCatalog
import dev.shrekbytes.waqfah.data.model.InstalledApp
import dev.shrekbytes.waqfah.data.monitoredapp.MonitoredAppMembership
import dev.shrekbytes.waqfah.data.monitoredapp.MonitoredAppState
import dev.shrekbytes.waqfah.ui.settings.apps.AppListSession
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Pins when the monitored-apps list is rescanned and when its pins move: every
// resume rescans, and only a new opening re-pins.
@OptIn(ExperimentalCoroutinesApi::class)
class AppListSessionTest {

    private val installed = mutableListOf("a", "b")
    private var scanGate: CompletableDeferred<Unit>? = null

    private val catalog = object : InstalledAppCatalog {
        override suspend fun load(): List<InstalledApp> {
            scanGate?.await()
            return installed.map { InstalledApp(it, it) }
        }
        override fun labelFor(packageName: String): String? = null
    }

    private val monitored = object : MonitoredAppState {
        override val monitoredPackages = MutableStateFlow<Set<String>>(emptySet())
        override suspend fun add(packageName: String) { monitoredPackages.value += packageName }
        override suspend fun remove(packageName: String) { monitoredPackages.value -= packageName }
        override suspend fun toggle(packageName: String) = error("unused")
        override suspend fun monitoredMembership(packageName: String): MonitoredAppMembership? = error("unused")
        override suspend fun claimTrigger(membership: MonitoredAppMembership, triggeredAt: Long) = error("unused")
    }

    private val session = AppListSession(catalog, monitored)

    private fun packages() = session.apps.value?.map { it.app.packageName }
    private fun pinned() = session.apps.value?.filter { it.pinnedTop }?.map { it.app.packageName }

    @Test
    fun anAppInstalledLater_appearsOnTheNextResume() = runTest {
        session.refresh(opening = 1)
        assertEquals(listOf("a", "b"), packages())

        installed += "c"
        session.refresh(opening = 1)
        assertEquals(listOf("a", "b", "c"), packages())
    }

    @Test
    fun resumingTheSameOpening_keepsThePins_andANewOpeningMovesThem() = runTest {
        session.refresh(opening = 1)
        monitored.add("b")

        session.refresh(opening = 1)
        assertEquals(emptyList<String>(), pinned())

        session.refresh(opening = 2)
        assertEquals(listOf("b"), pinned())
    }

    @Test
    fun aNewOpening_rePinsThePreviousList_whileTheScanRuns() = runTest {
        session.refresh(opening = 1)
        monitored.add("b")

        val gate = CompletableDeferred<Unit>().also { scanGate = it }
        backgroundScope.launch { session.refresh(opening = 2) }
        runCurrent()
        assertEquals(listOf("a", "b"), packages()) // never blanks to a skeleton
        assertEquals(listOf("b"), pinned())
        gate.complete(Unit)
    }

    @Test
    fun beforeTheFirstScan_theListIsUnknownRatherThanEmpty() = runTest {
        assertNull(session.apps.value)
    }
}
