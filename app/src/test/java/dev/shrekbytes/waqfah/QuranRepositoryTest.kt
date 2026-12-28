package dev.shrekbytes.waqfah

import androidx.room.InvalidationTracker
import dev.shrekbytes.waqfah.data.local.core.QuranDatabase
import dev.shrekbytes.waqfah.data.local.core.SurahDao
import dev.shrekbytes.waqfah.data.local.core.VerseDao
import dev.shrekbytes.waqfah.data.local.core.VerseEntity
import dev.shrekbytes.waqfah.data.repository.QuranRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// SQLite before Android 12 rejects a statement with more than 999 bound
// values, and Room binds one per id. The fake records each query's size, so the
// limit is pinned without needing an old device.
class QuranRepositoryTest {

    private val querySizes = mutableListOf<Int>()

    private val unusedDao = Proxy.newProxyInstance(
        VerseDao::class.java.classLoader,
        arrayOf(VerseDao::class.java),
    ) { _, method, _ -> error("unexpected call: ${method.name}") } as VerseDao

    private val dao = object : VerseDao by unusedDao {
        override suspend fun getVersesByIds(ids: List<Int>): List<VerseEntity> {
            querySizes += ids.size
            return ids.map { VerseEntity(it, 1, it, "", "", "", "") }
        }
    }

    private val repository = QuranRepository(
        object : QuranDatabase() {
            override fun surahDao(): SurahDao = error("unused")
            override fun verseDao(): VerseDao = dao
            override fun createInvalidationTracker(): InvalidationTracker = error("unused")
            override fun clearAllTables() = error("unused")
        },
    )

    @Test
    fun wholeQuranOfIds_staysUnderTheSqliteLimit_andLosesNone() = runTest {
        val ids = (1..6236).toList()

        assertEquals(ids, repository.getVersesByIds(ids).map { it.id })
        assertTrue("query sizes: $querySizes", querySizes.all { it <= 999 })
    }

    @Test
    fun noIds_runsNoQuery() = runTest {
        assertEquals(emptyList<VerseEntity>(), repository.getVersesByIds(emptyList()))
        assertEquals(emptyList<Int>(), querySizes)
    }
}
