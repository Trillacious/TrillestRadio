package com.trillai.trillestradio.data.repository

import com.trillai.trillestradio.alerts.TriggerAlertEngine
import com.trillai.trillestradio.data.local.CustomMapMarkerEntity
import com.trillai.trillestradio.data.local.CustomMarkerDao
import com.trillai.trillestradio.data.local.FeedDao
import com.trillai.trillestradio.data.local.FeedEntity
import com.trillai.trillestradio.data.local.RadioRecordingEntity
import com.trillai.trillestradio.data.local.RecordingDao
import com.trillai.trillestradio.data.local.TranscriptDao
import com.trillai.trillestradio.data.local.TranscriptEntity
import com.trillai.trillestradio.data.local.TriggerAlertEntity
import com.trillai.trillestradio.data.local.TriggerDao
import com.trillai.trillestradio.data.local.TriggerRuleEntity
import com.trillai.trillestradio.data.model.CustomMapMarker
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.data.model.FeedSourceType
import com.trillai.trillestradio.data.model.JailReportResult
import com.trillai.trillestradio.data.model.MatterAnalyzer
import com.trillai.trillestradio.data.model.RadioRecording
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.data.model.TranscriptSegment
import com.trillai.trillestradio.data.model.TriggerAlertEvent
import com.trillai.trillestradio.data.model.TriggerRule
import com.trillai.trillestradio.data.model.isValidHttpUrl
import com.trillai.trillestradio.data.model.looksLikeHlsUrl
import com.trillai.trillestradio.data.network.HybridLocationGeocoder
import com.trillai.trillestradio.data.network.JailReportClient
import com.trillai.trillestradio.data.network.IncidentFeedClient
import com.trillai.trillestradio.data.network.IncidentSyncResult
import com.trillai.trillestradio.data.network.RadarTimelineResult
import com.trillai.trillestradio.data.network.RainViewerClient
import com.trillai.trillestradio.data.network.ResolvedLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

sealed class DirectorySyncResult {
    data class Success(val fetchedCount: Int, val sourceLabel: String) : DirectorySyncResult()
    data class Error(val message: String) : DirectorySyncResult()
}

/**
 * Local feed and transcript storage. There is deliberately no radio-directory or self-hosted
 * directory synchronization: the built-in Cleveland feed and explicit HLS integrations are the
 * only feeds that can be selected.
 */
class ScannerRepository(
    private val incidentFeedClient: IncidentFeedClient,
    private val rainViewerClient: RainViewerClient,
    private val jailReportClient: JailReportClient,
    private val locationGeocoder: HybridLocationGeocoder,
    private val feedDao: FeedDao,
    private val transcriptDao: TranscriptDao,
    private val customMarkerDao: CustomMarkerDao,
    private val triggerDao: TriggerDao,
    private val recordingDao: RecordingDao,
) {
    val allFeeds: Flow<List<ScannerFeed>> =
        feedDao.observeAllFeeds().map { list -> list.mapNotNull { it.toSupportedDomain() } }

    val favorites: Flow<List<ScannerFeed>> =
        feedDao.observeFavorites().map { list -> list.mapNotNull { it.toSupportedDomain() } }

    val customFeeds: Flow<List<ScannerFeed>> =
        feedDao.observeCustomFeeds().map { list -> list.mapNotNull { it.toSupportedDomain() } }

    val recentFeeds: Flow<List<ScannerFeed>> =
        feedDao.observeRecentFeeds().map { list -> list.mapNotNull { it.toSupportedDomain() } }

    val transcripts: Flow<List<TranscriptSegment>> =
        transcriptDao.observeAll().map { list -> list.map { it.toDomain() } }

    val customMarkers: Flow<List<CustomMapMarker>> =
        customMarkerDao.observeAll().map { list -> list.map { it.toDomain() } }

    val triggerRules: Flow<List<TriggerRule>> =
        triggerDao.observeRules().map { list -> list.map { it.toDomain() } }

    val triggerAlerts: Flow<List<TriggerAlertEvent>> =
        triggerDao.observeAlerts().map { list -> list.map { it.toDomain() } }

    val recordings: Flow<List<RadioRecording>> =
        recordingDao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Reconciles an existing install without contacting any external feed directory. */
    suspend fun refreshDirectory(
        category: FeedCategory = FeedCategory.ALL,
    ): DirectorySyncResult = withContext(Dispatchers.IO) {
        seedLocalAgenciesIfMissing()
        DirectorySyncResult.Success(
            feedDao.count(),
            "Cleveland default + manual HLS integrations",
        )
    }

    /** Search is performed by the ViewModel over the already-loaded local feed list. */
    suspend fun searchRemote(query: String): DirectorySyncResult = withContext(Dispatchers.IO) {
        seedLocalAgenciesIfMissing()
        DirectorySyncResult.Success(feedDao.count(), "Local feeds only")
    }

    suspend fun fetchNwsAlerts(): IncidentSyncResult = incidentFeedClient.fetchNwsAlerts()

    suspend fun loadJailReport(): JailReportResult = jailReportClient.loadLatest()

    suspend fun fetchCustomGeoJson(url: String): IncidentSyncResult =
        incidentFeedClient.fetchCustomGeoJson(url)

    suspend fun toggleFavorite(feed: ScannerFeed) = withContext(Dispatchers.IO) {
        val existing = feedDao.getById(feed.id)
        if (existing != null) {
            feedDao.setFavorite(feed.id, !existing.isFavorite)
        } else {
            feedDao.upsert(FeedEntity.fromDomain(feed.copy(isFavorite = true)))
        }
    }

    suspend fun addCustomFeed(
        name: String,
        streamUrl: String,
        category: FeedCategory,
        location: String,
    ): ScannerFeed = withContext(Dispatchers.IO) {
        val cleanUrl = streamUrl.trim()
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Enter a label for this HLS integration." }
        require(isValidHttpUrl(cleanUrl) && looksLikeHlsUrl(cleanUrl)) {
            "Enter a valid HTTP(S) HLS playlist URL ending in .m3u8."
        }
        val cleanLoc = location.trim()
        val feed = ScannerFeed(
            id = "custom-${UUID.randomUUID()}",
            name = cleanName,
            streamUrl = cleanUrl,
            category = if (category == FeedCategory.ALL || category == FeedCategory.HLS) {
                FeedCategory.POLICE
            } else {
                category
            },
            isHls = true,
            sourceType = FeedSourceType.MANUAL_HLS,
            state = cleanLoc,
            tags = "custom,hls,${category.shortCode.lowercase()}",
            codec = "HLS",
            bitrateKbps = 0,
            isOnline = true,
            isFavorite = true,
            isCustom = true,
        )
        feedDao.upsert(FeedEntity.fromDomain(feed))
        feed
    }

    suspend fun deleteCustomFeed(id: String) = withContext(Dispatchers.IO) {
        feedDao.deleteCustom(id)
    }

    suspend fun markPlayed(feed: ScannerFeed) = withContext(Dispatchers.IO) {
        val existing = feedDao.getById(feed.id)
        val now = System.currentTimeMillis()
        if (existing != null) {
            feedDao.markPlayed(feed.id, now)
        } else {
            feedDao.upsert(FeedEntity.fromDomain(feed.copy(lastPlayedAt = now)))
        }
    }

    suspend fun saveTranscript(segment: TranscriptSegment) = withContext(Dispatchers.IO) {
        transcriptDao.insert(TranscriptEntity.fromDomain(segment))
    }

    suspend fun updateTranscript(segment: TranscriptSegment) = withContext(Dispatchers.IO) {
        transcriptDao.insert(TranscriptEntity.fromDomain(segment))
    }

    suspend fun reanalyzeMatters(): List<TranscriptSegment> = withContext(Dispatchers.IO) {
        val current = transcriptDao.getAll().map { it.toDomain() }
        val analyzed = MatterAnalyzer.analyze(current)
        val before = current.associateBy { it.id }
        analyzed.filter { segment ->
            val old = before[segment.id]
            old == null || old.matterId != segment.matterId ||
                old.matterStartMs != segment.matterStartMs ||
                old.matterEndMs != segment.matterEndMs ||
                old.matterTitle != segment.matterTitle ||
                old.matterNotes != segment.matterNotes ||
                old.matterTranscriptCount != segment.matterTranscriptCount
        }.forEach { transcriptDao.insert(TranscriptEntity.fromDomain(it)) }
        analyzed
    }

    suspend fun updateMatterNotes(matterId: String, notes: String) = withContext(Dispatchers.IO) {
        transcriptDao.getAll()
            .filter { it.matterId == matterId }
            .map { it.copy(matterNotes = notes.trim()) }
            .forEach { transcriptDao.insert(it) }
    }

    suspend fun clearTranscripts() = withContext(Dispatchers.IO) {
        transcriptDao.clearAll()
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        // Never remove the built-in feed or explicitly added HLS integrations.
        feedDao.deleteOtherDirectoryFeeds(LocalAgenciesData.CLEVELAND_PD_ID)
        feedDao.deleteNonHlsCustomFeeds()
        feedDao.purgeUnsupportedFeeds(LocalAgenciesData.CLEVELAND_PD_ID)
    }

    suspend fun upsertCustomMarker(marker: CustomMapMarker) = withContext(Dispatchers.IO) {
        customMarkerDao.upsert(CustomMapMarkerEntity.fromDomain(marker))
    }

    suspend fun deleteCustomMarker(id: String) = withContext(Dispatchers.IO) {
        customMarkerDao.delete(id)
    }

    suspend fun seedDefaultTriggerRulesIfEmpty() = withContext(Dispatchers.IO) {
        if (triggerDao.countRules() == 0) {
            triggerDao.upsertRules(
                TriggerAlertEngine.defaultStarterRules().map { TriggerRuleEntity.fromDomain(it) },
            )
        }
    }

    suspend fun upsertTriggerRule(rule: TriggerRule) = withContext(Dispatchers.IO) {
        triggerDao.upsertRule(TriggerRuleEntity.fromDomain(rule))
    }

    suspend fun setTriggerRuleEnabled(id: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        triggerDao.setRuleEnabled(id, enabled)
    }

    suspend fun recordTriggerHit(id: String, timestampMs: Long) = withContext(Dispatchers.IO) {
        triggerDao.recordHit(id, timestampMs)
    }

    suspend fun deleteTriggerRule(id: String) = withContext(Dispatchers.IO) {
        triggerDao.deleteRule(id)
    }

    suspend fun insertTriggerAlert(event: TriggerAlertEvent) = withContext(Dispatchers.IO) {
        triggerDao.insertAlert(TriggerAlertEntity.fromDomain(event))
    }

    suspend fun clearTriggerAlerts() = withContext(Dispatchers.IO) {
        triggerDao.clearAlerts()
    }

    suspend fun saveRecording(recording: RadioRecording) = withContext(Dispatchers.IO) {
        recordingDao.insert(RadioRecordingEntity.fromDomain(recording))
    }

    suspend fun renameRecording(id: String, title: String) = withContext(Dispatchers.IO) {
        recordingDao.rename(id, title.trim())
    }

    suspend fun deleteRecording(id: String) = withContext(Dispatchers.IO) {
        recordingDao.delete(id)
    }

    suspend fun seedLocalAgenciesIfMissing() = withContext(Dispatchers.IO) {
        // Remove directory, Radio Browser, and old self-hosted rows. Explicit custom HLS rows
        // are integrations entered by the user and remain selectable.
        feedDao.deleteOtherDirectoryFeeds(LocalAgenciesData.CLEVELAND_PD_ID)
        feedDao.deleteNonHlsCustomFeeds()
        feedDao.purgeUnsupportedFeeds(LocalAgenciesData.CLEVELAND_PD_ID)
        LocalAgenciesData.seededAgencies().forEach { agency ->
            val existing = feedDao.getById(agency.id)
            if (existing == null) {
                feedDao.upsert(FeedEntity.fromDomain(agency))
            } else {
                // The built-in integration always uses the supplied Broadcastify HLS feed.
                // Only favorite/play state is user-specific metadata.
                feedDao.upsert(
                    FeedEntity.fromDomain(
                        agency.copy(
                            isFavorite = existing.isFavorite,
                            lastPlayedAt = existing.lastPlayedAt,
                        ),
                    ),
                )
            }
        }
    }

    suspend fun updateFeedDetails(feedId: String, name: String, streamUrl: String) =
        withContext(Dispatchers.IO) {
            val cleanName = name.trim()
            val cleanUrl = streamUrl.trim()
            require(cleanName.isNotBlank()) { "Enter a label for this feed." }
            require(isValidHttpUrl(cleanUrl) && looksLikeHlsUrl(cleanUrl)) {
                "Enter a valid HTTP(S) HLS playlist URL ending in .m3u8."
            }
            feedDao.updateName(feedId, cleanName)
            feedDao.updateStreamUrl(
                id = feedId,
                streamUrl = cleanUrl,
                isHls = true,
                codec = "HLS",
                isOnline = true,
            )
        }

    suspend fun updateFeedStreamUrl(feedId: String, streamUrl: String) = withContext(Dispatchers.IO) {
        val clean = streamUrl.trim()
        require(isValidHttpUrl(clean) && looksLikeHlsUrl(clean)) {
            "Enter a valid HTTP(S) HLS playlist URL ending in .m3u8."
        }
        feedDao.updateStreamUrl(
            id = feedId,
            streamUrl = clean,
            isHls = true,
            codec = "HLS",
            isOnline = true,
        )
    }

    suspend fun resolveLocationFromTranscript(text: String): ResolvedLocation? =
        locationGeocoder.resolveFromTranscript(text)

    suspend fun fetchRadarTimeline(): RadarTimelineResult = rainViewerClient.fetchRadarTimeline()

    /** Deduplicates nearby auto-pins for the same short time window. */
    suspend fun upsertAutoMarkerWithDedup(marker: CustomMapMarker): Pair<String, Boolean> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val autoPins = customMarkerDao.getAutoPinnedMarkers()
            val duplicate = autoPins.firstOrNull { existing ->
                val sameLocation = normalizeMarkerLabel(existing.label) == normalizeMarkerLabel(marker.label)
                val nearbyRecentReport = now - existing.createdAtMs < 10 * 60_000L &&
                    abs(existing.latitude - marker.latitude) < 0.0012 &&
                    abs(existing.longitude - marker.longitude) < 0.0012
                sameLocation || nearbyRecentReport
            }
            if (duplicate != null) {
                val updated = duplicate.toDomain().copy(
                    notes = marker.notes.ifBlank { duplicate.notes },
                    sourceTranscriptId = marker.sourceTranscriptId ?: duplicate.sourceTranscriptId,
                    osmDisplayName = marker.osmDisplayName.ifBlank { duplicate.osmDisplayName },
                )
                customMarkerDao.upsert(CustomMapMarkerEntity.fromDomain(updated))
                duplicate.id to false
            } else {
                customMarkerDao.upsert(CustomMapMarkerEntity.fromDomain(marker))
                marker.id to true
            }
        }

    suspend fun clearAutoPinnedMarkers() = withContext(Dispatchers.IO) {
        customMarkerDao.clearAutoPinned()
    }

    private fun FeedEntity.toSupportedDomain(): ScannerFeed? {
        val isBuiltIn = id == LocalAgenciesData.CLEVELAND_PD_ID
        val isLegacyUnsupported = sourceType in setOf("SELF_HOSTED", "RADIO_BROWSER")
        if ((!isBuiltIn && (!isCustom || isLegacyUnsupported)) ||
            !isHls || !isValidHttpUrl(streamUrl) || !looksLikeHlsUrl(streamUrl)
        ) {
            return null
        }
        return toDomain()
    }

    private fun normalizeMarkerLabel(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")
}
