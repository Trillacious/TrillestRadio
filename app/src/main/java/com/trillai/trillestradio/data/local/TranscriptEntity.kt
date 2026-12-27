package com.trillai.trillestradio.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.trillai.trillestradio.data.model.TranscriptSegment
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
    val locationMatchQuality: String = "NONE",
    val possibleMatchedAddress: String = "",
    val linkedMarkerId: String? = null,
    val originalText: String = "",
    val audioRecordingId: String? = null,
    val audioFilePath: String? = null,
    val audioStartMs: Long = 0L,
    val audioEndMs: Long = 0L,
    val matterId: String? = null,
    val matterTitle: String = "",
    val matterStartMs: Long = 0L,
    val matterEndMs: Long = 0L,
    val matterNotes: String = "",
    val matterTranscriptCount: Int = 1,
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
        locationMatchQuality = locationMatchQuality,
        possibleMatchedAddress = possibleMatchedAddress,
        linkedMarkerId = linkedMarkerId,
        originalText = originalText.ifEmpty { text },
        audioRecordingId = audioRecordingId,
        audioFilePath = audioFilePath,
        audioStartMs = audioStartMs,
        audioEndMs = audioEndMs,
        matterId = matterId,
        matterTitle = matterTitle,
        matterStartMs = matterStartMs,
        matterEndMs = matterEndMs,
        matterNotes = matterNotes,
        matterTranscriptCount = matterTranscriptCount,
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
            locationMatchQuality = segment.locationMatchQuality,
            possibleMatchedAddress = segment.possibleMatchedAddress,
            linkedMarkerId = segment.linkedMarkerId,
            originalText = segment.originalText.ifEmpty { segment.text },
            audioRecordingId = segment.audioRecordingId,
            audioFilePath = segment.audioFilePath,
            audioStartMs = segment.audioStartMs,
            audioEndMs = segment.audioEndMs,
            matterId = segment.matterId,
            matterTitle = segment.matterTitle,
            matterStartMs = segment.matterStartMs,
            matterEndMs = segment.matterEndMs,
            matterNotes = segment.matterNotes,
            matterTranscriptCount = segment.matterTranscriptCount,
        )
    }
}

@Dao
interface TranscriptDao {
    @Query("SELECT * FROM transcripts ORDER BY timestampMs DESC LIMIT 200")
    fun observeAll(): Flow<List<TranscriptEntity>>

    @Query("SELECT * FROM transcripts ORDER BY timestampMs ASC")
    suspend fun getAll(): List<TranscriptEntity>

    @Query("SELECT * FROM transcripts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TranscriptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TranscriptEntity)

    @Query("DELETE FROM transcripts")
    suspend fun clearAll()
}
