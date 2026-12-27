package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.data.model.TranscriptSegment
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transcripts")
data class TranscriptEntity(
    @PrimaryKey val id: String,
    val feedId: String,
    val feedName: String,
    val timestampMs: Long,
    val provider: String,
    val model: String,
    val text: String,
    val detectedCodesCsv: String,
    val matchedTriggersCsv: String = "",
    val confidence: Float?,
    val durationMs: Long,
    val incidentCategory: String = "Routine",
    val urgencyLevel: String = "Routine",
    val plainEnglishSummary: String = "",
    val decodedTermsSummary: String = "",
    val resolvedLocationLabel: String = "",
    val osmDisplayName: String = "",
    val linkedMarkerId: String? = null,
) {
    fun toDomain(): TranscriptSegment = TranscriptSegment(
        id = id,
        feedId = feedId,
        feedName = feedName,
        timestampMs = timestampMs,
        provider = provider,
        model = model,
        text = text,
        detectedCodes = detectedCodesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        matchedTriggers = matchedTriggersCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        confidence = confidence,
        durationMs = durationMs,
        incidentCategory = incidentCategory,
        urgencyLevel = urgencyLevel,
        plainEnglishSummary = plainEnglishSummary,
        decodedTermsSummary = decodedTermsSummary,
        resolvedLocationLabel = resolvedLocationLabel,
        osmDisplayName = osmDisplayName,
        linkedMarkerId = linkedMarkerId,
    )

    companion object {
        fun fromDomain(segment: TranscriptSegment): TranscriptEntity = TranscriptEntity(
            id = segment.id,
            feedId = segment.feedId,
            feedName = segment.feedName,
            timestampMs = segment.timestampMs,
            provider = segment.provider,
            model = segment.model,
            text = segment.text,
            detectedCodesCsv = segment.detectedCodes.joinToString(","),
            matchedTriggersCsv = segment.matchedTriggers.joinToString(","),
            confidence = segment.confidence,
            durationMs = segment.durationMs,
            incidentCategory = segment.incidentCategory,
            urgencyLevel = segment.urgencyLevel,
            plainEnglishSummary = segment.plainEnglishSummary,
            decodedTermsSummary = segment.decodedTermsSummary,
            resolvedLocationLabel = segment.resolvedLocationLabel,
            osmDisplayName = segment.osmDisplayName,
            linkedMarkerId = segment.linkedMarkerId,
        )
    }
}

@Dao
interface TranscriptDao {
    @Query("SELECT * FROM transcripts ORDER BY timestampMs DESC LIMIT 200")
    fun observeAll(): Flow<List<TranscriptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TranscriptEntity)

    @Query("DELETE FROM transcripts")
    suspend fun clearAll()
}
