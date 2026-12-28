package dev.shrekbytes.waqfah

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import dev.shrekbytes.waqfah.data.local.prefs.SettingsKeys
import dev.shrekbytes.waqfah.data.model.UserPreferences
import dev.shrekbytes.waqfah.data.repository.settingsCorruptionHandler
import dev.shrekbytes.waqfah.data.repository.toUserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// A real DataStore over a real damaged file: without the handler the first read
// throws CorruptionException, on every launch.
class SettingsCorruptionTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun corruptSettingsFile_readsAsDefaults_andAcceptsWritesAgain() = runTest {
        val file = folder.newFile("settings.preferences_pb").apply { writeBytes(ByteArray(64) { -1 }) }
        val store = PreferenceDataStoreFactory.create(settingsCorruptionHandler, scope = backgroundScope) { file }

        assertEquals(UserPreferences(), store.data.first().toUserPreferences())

        store.edit { it[SettingsKeys.COOLDOWN_MINUTES] = 5 }
        assertEquals(5, store.data.first().toUserPreferences().cooldownMinutes)
    }
}
