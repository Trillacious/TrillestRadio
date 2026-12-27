package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 4,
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
        fun build(context: Context): ScannerDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ScannerDatabase::class.java,
                "police_scanner.db",
            ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }
}
