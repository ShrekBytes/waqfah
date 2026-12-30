package dev.shrekbytes.waqfah.data.local.core

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Schema export is off on purpose: this DB is rebuilt from the bundled asset
// on every version bump (destructive migration), so there are no migrations to
// generate tests for.
@Database(entities = [SurahEntity::class, VerseEntity::class], version = 3, exportSchema = false)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun surahDao(): SurahDao
    abstract fun verseDao(): VerseDao

    companion object {
        private const val DB_NAME = "quran_core.db"

        fun build(context: Context): QuranDatabase =
            Room.databaseBuilder(context, QuranDatabase::class.java, DB_NAME)
                .createFromAsset("databases/$DB_NAME")
                // Bundled + reshipped whole with every app update, so a schema
                // or text change just bumps the version (installed copies are only
                // replaced on a bump); no Migration objects needed.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
