package com.example.data.repository

import com.example.alerts.TriggerAlertEngine
import com.example.data.local.CustomMapMarkerEntity
import com.example.data.local.CustomMarkerDao
import com.example.data.local.FeedDao
import com.example.data.local.FeedEntity
import com.example.data.local.RadioRecordingEntity
import com.example.data.local.RecordingDao
import com.example.data.local.TranscriptDao
import com.example.data.local.TranscriptEntity
import com.example.data.local.TriggerAlertEntity
import com.example.data.local.TriggerDao
import com.example.data.local.TriggerRuleEntity
import com.example.data.model.CustomMapMarker
import com.example.data.model.FeedCategory
import com.example.data.model.FeedSourceType
import com.example.data.model.RadioBrowserStationDto
import com.example.data.model.RadioRecording
import com.example.data.model.ScannerFeed
import com.example.data.model.TranscriptSegment
import com.example.data.model.TriggerAlertEvent
import com.example.data.model.TriggerRule
import com.example.data.model.looksLikeHlsUrl
import com.example.data.network.HlsManifestResult
import com.example.data.network.HybridLocationGeocoder
import com.example.data.network.IncidentFeedClient
import com.example.data.network.IncidentSyncResult
import com.example.data.network.RadarTimelineResult
import com.example.data.network.RadioBrowserApi
import com.example.data.network.RainViewerClient
import com.example.data.network.ResolvedLocation
import com.example.data.network.SelfHostedHlsClient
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

class ScannerRepository(
    private val apis: List<Pair<String, RadioBrowserApi>>,
    private val selfHostedHlsClient: SelfHostedHlsClient,
    private val incidentFeedClient: IncidentFeedClient,
    private val rainViewerClient: RainViewerClient,
    private val locationGeocoder: HybridLocationGeocoder,
    private val feedDao: FeedDao,
    private val transcriptDao: TranscriptDao,
    private val customMarkerDao: CustomMarkerDao,
    private val triggerDao: TriggerDao,
    private val recordingDao: RecordingDao,
) {
    val allFeeds: Flow<List<ScannerFeed>> =
        feedDao.observeAllFeeds().map { list -> list.map { it.toDomain() } }

    val favorites: Flow<List<ScannerFeed>> =
        feedDao.observeFavorites().map { list -> list.map { it.toDomain() } }

    val customFeeds: Flow<List<ScannerFeed>> =
        feedDao.observeCustomFeeds().map { list -> list.map { it.toDomain() } }

    val recentFeeds: Flow<List<ScannerFeed>> =
        feedDao.observeRecentFeeds().map { list -> list.map { it.toDomain() } }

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

    suspend fun syncPrimaryHlsServer(serverUrl: String): DirectorySyncResult =
        withContext(Dispatchers.IO) {
            if (serverUrl.isBlank()) {
                return@withContext DirectorySyncResult.Success(0, "No primary HLS server set")
            }
            when (val res = selfHostedHlsClient.fetchFeeds(serverUrl)) {
                is HlsManifestResult.Success -> {
                    feedDao.clearSelfHostedFeeds()
                    savePreservingLocalState(res.feeds)
                    DirectorySyncResult.Success(res.feeds.size, res.mode)
                }
                is HlsManifestResult.Error -> DirectorySyncResult.Error(res.message)
            }
        }

    suspend fun refreshDirectory(
        category: FeedCategory = FeedCategory.ALL,
        primaryHlsServerUrl: String = "",
    ): DirectorySyncResult = withContext(Dispatchers.IO) {
        var selfHostedCount = 0
        var primaryLabel: String? = null

        if (primaryHlsServerUrl.isNotBlank()) {
            when (val primary = selfHostedHlsClient.fetchFeeds(primaryHlsServerUrl)) {
                is HlsManifestResult.Success -> {
                    feedDao.clearSelfHostedFeeds()
                    savePreservingLocalState(primary.feeds)
                    selfHostedCount = primary.feeds.size
                    primaryLabel = primary.mode
                }
                is HlsManifestResult.Error -> {
                    // Fall through to Radio Browser backup cleanly
                }
            }
        }

        val tagsToFetch = category.searchTags.take(if (category == FeedCategory.ALL || category == FeedCategory.HLS) 5 else 3)
        var lastError: Throwable? = null

        for ((mirrorUrl, api) in apis) {
            try {
                val collected = LinkedHashMap<String, RadioBrowserStationDto>()
                for (tag in tagsToFetch) {
                    val stations = runCatching {
                        api.searchByTag(
                            tag = tag,
                            limit = if (category == FeedCategory.ALL || category == FeedCategory.HLS) 30 else 35,
                        )
                    }.getOrNull().orEmpty()
                    stations.forEach { dto ->
                        val key = dto.stationUuid?.trim().orEmpty()
                        if (key.isNotEmpty()) collected.putIfAbsent(key, dto)
                    }
                }

                val seenUrls = HashSet<String>()
                val domainFeeds = collected.values
                    .mapNotNull {
                        it.toDomain(
                            categoryHint = if (category == FeedCategory.ALL || category == FeedCategory.HLS) null else category,
                        )
                    }
                    .filter { seenUrls.add(it.streamUrl.lowercase()) }

                if (domainFeeds.isNotEmpty()) {
                    savePreservingLocalState(domainFeeds)
                    val host = mirrorUrl.removePrefix("https://").removeSuffix("/")
                    val sourceDesc = if (primaryLabel != null) {
                        "$primaryLabel + $host backup"
                    } else {
                        "Radio Browser ($host)"
                    }
                    return@withContext DirectorySyncResult.Success(
                        fetchedCount = selfHostedCount + domainFeeds.size,
                        sourceLabel = sourceDesc,
                    )
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }

        if (selfHostedCount > 0 && primaryLabel != null) {
            return@withContext DirectorySyncResult.Success(selfHostedCount, primaryLabel)
        }

        DirectorySyncResult.Error(
            lastError?.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Could not reach HLS server or Radio Browser backup mirrors.",
        )
    }

    suspend fun searchRemote(query: String): DirectorySyncResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext DirectorySyncResult.Success(0, "")

        var lastError: Throwable? = null
        for ((mirrorUrl, api) in apis) {
            try {
                val byName = runCatching { api.searchByName(name = trimmed, limit = 30) }
                    .getOrDefault(emptyList())
                val byTag = runCatching { api.searchByTag(tag = trimmed.lowercase(), limit = 25) }
                    .getOrDefault(emptyList())

                val seenUrls = HashSet<String>()
                val merged = (byName + byTag)
                    .mapNotNull { it.toDomain() }
                    .filter { seenUrls.add(it.streamUrl.lowercase()) }

                if (merged.isNotEmpty()) savePreservingLocalState(merged)
                val host = mirrorUrl.removePrefix("https://").removeSuffix("/")
                return@withContext DirectorySyncResult.Success(merged.size, host)
            } catch (t: Throwable) {
                lastError = t
            }
        }

        DirectorySyncResult.Error(
            lastError?.localizedMessage?.takeIf { it.isNotBlank() } ?: "Search failed across directory mirrors.",
        )
    }

    suspend fun fetchNwsAlerts(): IncidentSyncResult = incidentFeedClient.fetchNwsAlerts()

    suspend fun fetchCustomGeoJson(url: String): IncidentSyncResult =
        incidentFeedClient.fetchCustomGeoJson(url)

    private suspend fun savePreservingLocalState(incoming: List<ScannerFeed>) {
        val now = System.currentTimeMillis()
        val entities = incoming.map { feed ->
            val existing = feedDao.getById(feed.id)
            FeedEntity.fromDomain(
                feed = feed.copy(
                    isFavorite = existing?.isFavorite ?: feed.isFavorite,
                    isCustom = existing?.isCustom ?: feed.isCustom,
                    lastPlayedAt = existing?.lastPlayedAt ?: feed.lastPlayedAt,
                ),
                cachedAt = now,
            )
        }
        feedDao.upsertAll(entities)
    }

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
        val cleanLoc = location.trim()
        val isHls = looksLikeHlsUrl(cleanUrl)
        val codec = when {
            isHls -> "HLS"
            cleanUrl.contains(".aac", ignoreCase = true) -> "AAC"
            cleanUrl.contains(".ogg", ignoreCase = true) -> "OGG"
            else -> "MP3"
        }
        val feed = ScannerFeed(
            id = "custom-${UUID.randomUUID()}",
            name = cleanName,
            streamUrl = cleanUrl,
            category = if (category == FeedCategory.ALL || category == FeedCategory.HLS) FeedCategory.POLICE else category,
            isHls = isHls,
            sourceType = FeedSourceType.CUSTOM,
            state = cleanLoc,
            tags = "custom,${if (isHls) "hls," else ""}${category.shortCode.lowercase()}",
            codec = codec,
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
        if (feed.sourceType == FeedSourceType.RADIO_BROWSER) {
            runCatching { apis.firstOrNull()?.second?.registerClick(feed.id) }
        }
    }

    suspend fun saveTranscript(segment: TranscriptSegment) = withContext(Dispatchers.IO) {
        transcriptDao.insert(TranscriptEntity.fromDomain(segment))
    }

    suspend fun clearTranscripts() = withContext(Dispatchers.IO) {
        transcriptDao.clearAll()
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        feedDao.clearNonSavedCache()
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
        LocalAgenciesData.seededAgencies().forEach { agency ->
            if (feedDao.getById(agency.id) == null) {
                feedDao.upsert(FeedEntity.fromDomain(agency))
            }
        }
    }

    suspend fun updateFeedStreamUrl(feedId: String, streamUrl: String) = withContext(Dispatchers.IO) {
        val clean = streamUrl.trim()
        val isHls = looksLikeHlsUrl(clean)
        val codec = when {
            clean.isBlank() -> "SET URL"
            isHls -> "HLS"
            clean.contains(".aac", ignoreCase = true) -> "AAC"
            clean.contains(".ogg", ignoreCase = true) -> "OGG"
            else -> "MP3"
        }
        feedDao.updateStreamUrl(
            id = feedId,
            streamUrl = clean,
            isHls = isHls,
            codec = codec,
            isOnline = true,
        )
    }

    suspend fun resolveLocationFromTranscript(text: String): ResolvedLocation? =
        locationGeocoder.resolveFromTranscript(text)

    suspend fun fetchRadarTimeline(): RadarTimelineResult =
        rainViewerClient.fetchRadarTimeline()

    /**
     * Inserts an auto-pinned marker unless an equivalent auto-pin already exists within ~120m
     * in the last 10 minutes. Returns the resulting marker ID (new or existing).
     */
    suspend fun upsertAutoMarkerWithDedup(marker: CustomMapMarker): Pair<String, Boolean> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val recent = customMarkerDao.getRecentMarkers()
            val duplicate = recent.firstOrNull { existing ->
                existing.isAutoPinned &&
                    (now - existing.createdAtMs) < 10 * 60_000L &&
                    abs(existing.latitude - marker.latitude) < 0.0012 &&
                    abs(existing.longitude - marker.longitude) < 0.0012
            }
            if (duplicate != null) {
                return@withContext duplicate.id to false
            }
            customMarkerDao.upsert(CustomMapMarkerEntity.fromDomain(marker))
            marker.id to true
        }

    suspend fun clearAutoPinnedMarkers() = withContext(Dispatchers.IO) {
        customMarkerDao.clearAutoPinned()
    }
}
