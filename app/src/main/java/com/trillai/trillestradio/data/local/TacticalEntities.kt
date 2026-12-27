package com.trillai.trillestradio.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.CustomMapMarker
import com.trillai.trillestradio.data.model.MarkerIconType
import com.trillai.trillestradio.data.model.RadioRecording
import com.trillai.trillestradio.data.model.TriggerAlertEvent
import com.trillai.trillestradio.data.model.TriggerRule
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_map_markers")
data class CustomMapMarkerEntity(
    @PrimaryKey val id: String,
    val label: String,
    val iconType: String,
    val colorHex: String,
    val notes: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long,
    val isAutoPinned: Boolean = false,
    val sourceTranscriptId: String? = null,
    val osmDisplayName: String = "",
) {
    fun toDomain() = CustomMapMarker(
        id = id,
        label = label,
        iconType = MarkerIconType.fromKey(iconType),
        colorHex = colorHex,
        notes = notes,
        latitude = latitude,
        longitude = longitude,
        createdAtMs = createdAtMs,
        isAutoPinned = isAutoPinned,
        sourceTranscriptId = sourceTranscriptId,
        osmDisplayName = osmDisplayName,
    )

    companion object {
        fun fromDomain(m: CustomMapMarker) = CustomMapMarkerEntity(
            id = m.id,
            label = m.label,
            iconType = m.iconType.name,
            colorHex = m.colorHex,
            notes = m.notes,
            latitude = m.latitude,
            longitude = m.longitude,
            createdAtMs = m.createdAtMs,
            isAutoPinned = m.isAutoPinned,
            sourceTranscriptId = m.sourceTranscriptId,
            osmDisplayName = m.osmDisplayName,
        )
    }
}

@Entity(tableName = "geocode_cache")
data class GeocodeCacheEntity(
    @PrimaryKey val normalizedQuery: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val osmDisplayName: String,
    val cachedAtMs: Long,
)

@Entity(tableName = "trigger_rules")
data class TriggerRuleEntity(
    @PrimaryKey val id: String,
    val phrase: String,
    val isEnabled: Boolean,
    val hitCount: Int,
    val lastHitAtMs: Long,
) {
    fun toDomain() = TriggerRule(id, phrase, isEnabled, hitCount, lastHitAtMs)

    companion object {
        fun fromDomain(r: TriggerRule) = TriggerRuleEntity(r.id, r.phrase, r.isEnabled, r.hitCount, r.lastHitAtMs)
    }
}

@Entity(tableName = "trigger_alerts")
data class TriggerAlertEntity(
    @PrimaryKey val id: String,
    val ruleId: String,
    val phrase: String,
    val intensity: String,
    val feedId: String,
    val feedName: String,
    val transcriptExcerpt: String,
    val recordingId: String?,
    val timestampMs: Long,
) {
    fun toDomain() = TriggerAlertEvent(
        id = id,
        ruleId = ruleId,
        phrase = phrase,
        intensity = AlertIntensity.fromKey(intensity),
        feedId = feedId,
        feedName = feedName,
        transcriptExcerpt = transcriptExcerpt,
        recordingId = recordingId,
        timestampMs = timestampMs,
    )

    companion object {
        fun fromDomain(e: TriggerAlertEvent) = TriggerAlertEntity(
            id = e.id,
            ruleId = e.ruleId,
            phrase = e.phrase,
            intensity = e.intensity.name,
            feedId = e.feedId,
            feedName = e.feedName,
            transcriptExcerpt = e.transcriptExcerpt,
            recordingId = e.recordingId,
            timestampMs = e.timestampMs,
        )
    }
}

@Entity(tableName = "radio_recordings")
data class RadioRecordingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val feedId: String,
    val feedName: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val triggerPhrase: String?,
    val transcriptText: String,
    val createdAtMs: Long,
    val preRollSeconds: Int = 0,
    val breakdownSummary: String = "",
) {
    fun toDomain() = RadioRecording(
        id = id,
        title = title,
        filePath = filePath,
        feedId = feedId,
        feedName = feedName,
        durationMs = durationMs,
        fileSizeBytes = fileSizeBytes,
        triggerPhrase = triggerPhrase,
        transcriptText = transcriptText,
        createdAtMs = createdAtMs,
        preRollSeconds = preRollSeconds,
        breakdownSummary = breakdownSummary,
    )

    companion object {
        fun fromDomain(r: RadioRecording) = RadioRecordingEntity(
            id = r.id,
            title = r.title,
            filePath = r.filePath,
            feedId = r.feedId,
            feedName = r.feedName,
            durationMs = r.durationMs,
            fileSizeBytes = r.fileSizeBytes,
            triggerPhrase = r.triggerPhrase,
            transcriptText = r.transcriptText,
            createdAtMs = r.createdAtMs,
            preRollSeconds = r.preRollSeconds,
            breakdownSummary = r.breakdownSummary,
        )
    }
}

@Dao
interface CustomMarkerDao {
    @Query("SELECT * FROM custom_map_markers ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<CustomMapMarkerEntity>>

    @Query("SELECT * FROM custom_map_markers ORDER BY createdAtMs DESC LIMIT 50")
    suspend fun getRecentMarkers(): List<CustomMapMarkerEntity>

    @Query("SELECT * FROM custom_map_markers WHERE isAutoPinned = 1 ORDER BY createdAtMs DESC")
    suspend fun getAutoPinnedMarkers(): List<CustomMapMarkerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(marker: CustomMapMarkerEntity)

    @Query("DELETE FROM custom_map_markers WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM custom_map_markers WHERE isAutoPinned = 1")
    suspend fun clearAutoPinned()
}

@Dao
interface GeocodeCacheDao {
    @Query("SELECT * FROM geocode_cache WHERE normalizedQuery = :query LIMIT 1")
    suspend fun get(query: String): GeocodeCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: GeocodeCacheEntity)
}

@Dao
interface TriggerDao {
    @Query("SELECT * FROM trigger_rules ORDER BY hitCount DESC, phrase ASC")
    fun observeRules(): Flow<List<TriggerRuleEntity>>

    @Query("SELECT COUNT(*) FROM trigger_rules")
    suspend fun countRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: TriggerRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<TriggerRuleEntity>)

    @Query("UPDATE trigger_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: String, enabled: Boolean)

    @Query("UPDATE trigger_rules SET hitCount = hitCount + 1, lastHitAtMs = :ts WHERE id = :id")
    suspend fun recordHit(id: String, ts: Long)

    @Query("DELETE FROM trigger_rules WHERE id = :id")
    suspend fun deleteRule(id: String)

    @Query("SELECT * FROM trigger_alerts ORDER BY timestampMs DESC LIMIT 150")
    fun observeAlerts(): Flow<List<TriggerAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: TriggerAlertEntity)

    @Query("DELETE FROM trigger_alerts")
    suspend fun clearAlerts()
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM radio_recordings ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<RadioRecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: RadioRecordingEntity)

    @Query("UPDATE radio_recordings SET title = :title WHERE id = :id")
    suspend fun rename(id: String, title: String)

    @Query("DELETE FROM radio_recordings WHERE id = :id")
    suspend fun delete(id: String)
}
