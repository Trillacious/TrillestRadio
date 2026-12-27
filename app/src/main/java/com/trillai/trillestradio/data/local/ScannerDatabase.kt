package com.trillai.trillestradio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        FeedEntity::class,
        TranscriptEntity::class,
        CustomMapMarkerEntity::class,
        GeocodeCacheEntity::class,
        TriggerRuleEntity::class,
        TriggerAlertEntity::class,
        RadioRecordingEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class ScannerDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun markerDao(): CustomMarkerDao
    abstract fun geocodeCacheDao(): GeocodeCacheDao
    abstract fun triggerDao(): TriggerDao
    abstract fun recordingDao(): RecordingDao

    companion object {
        private const val DATABASE_NAME = "trillest_radio.db"
        private const val LEGACY_DATABASE_NAME = "police_scanner.db"

        private val migration4To5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE transcripts ADD COLUMN originalText TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioRecordingId TEXT")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioFilePath TEXT")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioStartMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN audioEndMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterId TEXT")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterTitle TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterStartMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterEndMs INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterNotes TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN matterTranscriptCount INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val migration5To6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE transcripts ADD COLUMN locationMatchQuality TEXT NOT NULL DEFAULT 'NONE'")
                database.execSQL("ALTER TABLE transcripts ADD COLUMN possibleMatchedAddress TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): ScannerDatabase {
            val appContext = context.applicationContext
            // Carry forward the previous app's database once, then use the Trill Neighborhood Informer name.
            val legacy = File(appContext.getDatabasePath(LEGACY_DATABASE_NAME).absolutePath)
            val current = File(appContext.getDatabasePath(DATABASE_NAME).absolutePath)
            if (!current.exists() && legacy.exists()) {
                runCatching { legacy.copyTo(current, overwrite = true) }
            }
            return Room.databaseBuilder(appContext, ScannerDatabase::class.java, DATABASE_NAME)
                .addMigrations(migration4To5, migration5To6)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
