package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alerts.TriggerAlertEngine
import com.example.audio.AudioRingBufferAndRecorder
import com.example.audio.PlaybackStatus
import com.example.audio.RecordingPlaybackState
import com.example.audio.RecordingPlayer
import com.example.audio.ScannerPlayerState
import com.example.audio.WebAudioHlsController
import com.example.data.local.ScannerPreferences
import com.example.data.local.ScannerSettings
import com.example.data.model.AlertIntensity
import com.example.data.model.CodeGroup
import com.example.data.model.CustomMapMarker
import com.example.data.model.FeedCategory
import com.example.data.model.MapIncident
import com.example.data.model.MarkerIconType
import com.example.data.model.RadioCode
import com.example.data.model.RadioRecording
import com.example.data.model.ScannerFeed
import com.example.data.model.SttProvider
import com.example.data.model.TranscriptSegment
import com.example.data.model.TriggerAlertEvent
import com.example.data.model.TriggerRule
import com.example.data.network.IncidentSyncResult
import com.example.data.network.RadarFrame
import com.example.data.network.RadioSttClient
import com.example.data.network.SttResult
import com.example.data.repository.DirectorySyncResult
import com.example.data.repository.LocalAgenciesData
import com.example.data.repository.RadioCodesData
import com.example.data.repository.ScannerRepository
import com.example.stt.LocalWhisperEngine
import com.example.stt.OnnxModelManager
import com.example.stt.OnnxModelState
import com.example.stt.OnnxModelStatus
import com.example.stt.PlainEnglishBreakdownEngine
import com.example.stt.PoliceRadioLexicon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.sqrt

enum class ScannerTab {
    CONSOLE,
    CHANNELS,
    MAP,
    CLIPS,
    MORE,
}

data class ActiveAlertBanner(
    val id: String,
    val phrases: List<String>,
    val intensity: AlertIntensity,
    val feedName: String,
    val excerpt: String,
    val timestampMs: Long,
)

data class CameraFocusTarget(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
)

data class WeatherRadarState(
    val showRadarLayer: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val host: String = "",
    val frames: List<RadarFrame> = emptyList(),
    val currentFrameIndex: Int = 0,
    val isPlaying: Boolean = true,
    val opacity: Float = 0.65f,
) {
    val activeFrame: RadarFrame?
        get() = frames.getOrNull(currentFrameIndex)
    val activeTileUrl: String?
        get() = if (host.isNotBlank()) activeFrame?.buildTileUrl(host) else null
}

data class MapOverlayState(
    val incidents: List<MapIncident> = emptyList(),
    val nwsPolygonsJson: String = EMPTY_FC,
    val nwsPointsJson: String = EMPTY_FC,
    val customPointsJson: String = EMPTY_FC,
    val customPolygonsJson: String = EMPTY_FC,
    val isLoadingIncidents: Boolean = false,
    val incidentError: String? = null,
    val showFeedsLayer: Boolean = true,
    val showNwsLayer: Boolean = true,
    val showCustomLayer: Boolean = true,
    val showUserMarkersLayer: Boolean = true,
    val isDropMarkerMode: Boolean = false,
    val selectedIncident: MapIncident? = null,
    val selectedMapFeed: ScannerFeed? = null,
    val selectedMarker: CustomMapMarker? = null,
    val pendingMarkerCoord: Pair<Double, Double>? = null,
    val editingMarker: CustomMapMarker? = null,
    val radar: WeatherRadarState = WeatherRadarState(),
    val cameraFocusTarget: CameraFocusTarget? = null,
) {
    companion object {
        const val EMPTY_FC = """{"type":"FeatureCollection","features":[]}"""
    }
}

data class ScannerUiState(
    val currentTab: ScannerTab = ScannerTab.CONSOLE,
    val selectedCategory: FeedCategory = FeedCategory.ALL,
    val searchQuery: String = "",
    val codeSearchQuery: String = "",
    val selectedCodeGroup: CodeGroup = CodeGroup.ALL,
    val isRefreshing: Boolean = false,
    val syncError: String? = null,
    val lastSyncSource: String? = null,
    val statusBanner: String? = null,
    val isPlayerExpanded: Boolean = false,
    val showAddCustomDialog: Boolean = false,
    val editingAgencyFeed: ScannerFeed? = null,
    val isTranscribing: Boolean = false,
    val sttNotice: String? = null,
    val activeAlertBanner: ActiveAlertBanner? = null,
    val isRecording: Boolean = false,
    val isTriggerPreRollActive: Boolean = false,
    val recordingDurationMs: Long = 0L,
    val onnxModelState: OnnxModelState = OnnxModelState(),
    val recordingPlayback: RecordingPlaybackState = RecordingPlaybackState(),
    val feeds: List<ScannerFeed> = emptyList(),
    val filteredFeeds: List<ScannerFeed> = emptyList(),
    val geoFeeds: List<ScannerFeed> = emptyList(),
    val favorites: List<ScannerFeed> = emptyList(),
    val customFeeds: List<ScannerFeed> = emptyList(),
    val recentFeeds: List<ScannerFeed> = emptyList(),
    val transcripts: List<TranscriptSegment> = emptyList(),
    val customMarkers: List<CustomMapMarker> = emptyList(),
    val triggerRules: List<TriggerRule> = emptyList(),
    val triggerAlerts: List<TriggerAlertEvent> = emptyList(),
    val recordings: List<RadioRecording> = emptyList(),
    val filteredCodes: List<RadioCode> = RadioCodesData.allCodes,
    val settings: ScannerSettings = ScannerSettings(),
    val playerState: ScannerPlayerState = ScannerPlayerState(),
    val mapState: MapOverlayState = MapOverlayState(),
)

private data class LocalControls(
    val currentTab: ScannerTab = ScannerTab.CONSOLE,
    val selectedCategory: FeedCategory = FeedCategory.ALL,
    val searchQuery: String = "",
    val codeSearchQuery: String = "",
    val selectedCodeGroup: CodeGroup = CodeGroup.ALL,
    val isRefreshing: Boolean = false,
    val syncError: String? = null,
    val lastSyncSource: String? = null,
    val statusBanner: String? = null,
    val isPlayerExpanded: Boolean = false,
    val showAddCustomDialog: Boolean = false,
    val editingAgencyFeed: ScannerFeed? = null,
    val isTranscribing: Boolean = false,
    val sttNotice: String? = null,
    val activeAlertBanner: ActiveAlertBanner? = null,
)

private data class TacticalLists(
    val customMarkers: List<CustomMapMarker>,
    val triggerRules: List<TriggerRule>,
    val triggerAlerts: List<TriggerAlertEvent>,
    val recordings: List<RadioRecording>,
)

private data class EngineBundle(
    val onnx: OnnxModelState,
    val isRecording: Boolean,
    val isTriggerPreRollActive: Boolean,
    val recDurationMs: Long,
    val playback: RecordingPlaybackState,
)

class ScannerViewModel(
    private val repository: ScannerRepository,
    private val preferences: ScannerPreferences,
    private val audioController: WebAudioHlsController,
    private val sttClient: RadioSttClient,
    private val onnxModelManager: OnnxModelManager,
    private val localWhisperEngine: LocalWhisperEngine,
    private val audioRecorder: AudioRingBufferAndRecorder,
    private val recordingPlayer: RecordingPlayer,
    private val triggerAlertEngine: TriggerAlertEngine,
) : ViewModel() {

    private val controls = MutableStateFlow(LocalControls())
    private val mapState = MutableStateFlow(MapOverlayState())
    private var searchJob: Job? = null
    private var bannerJob: Job? = null
    private var alertBannerJob: Job? = null
    private var modelDownloadJob: Job? = null
    private var triggerTailJob: Job? = null
    private var radarLoopJob: Job? = null

    // On-device squelch buffer for local Whisper Base.en ONNX (16 kHz mono FloatArray bursts)
    private val pcmBurstLock = Any()
    private val pcmBurstBuffer = ArrayList<Float>(16_000 * 10)
    private var pcmSpeaking = false
    private var pcmSilenceChunks = 0
    private var pcmActiveFeedId = ""
    private var pcmActiveFeedName = ""

    private val tacticalFlow = combine(
        repository.customMarkers,
        repository.triggerRules,
        repository.triggerAlerts,
        repository.recordings,
    ) { markers, rules, alerts, recs ->
        TacticalLists(markers, rules, alerts, recs)
    }

    private val engineFlow = combine(
        onnxModelManager.state,
        audioRecorder.isRecording,
        audioRecorder.isTriggerPreRollActive,
        audioRecorder.recordingDurationMs,
        recordingPlayer.state,
    ) { onnx, isRec, isPreRoll, recDur, playback ->
        EngineBundle(onnx, isRec, isPreRoll, recDur, playback)
    }

    val uiState: StateFlow<ScannerUiState> = combine(
        combine(controls, mapState, repository.transcripts) { ctrl, map, transcripts ->
            Triple(ctrl, map, transcripts)
        },
        combine(repository.allFeeds, repository.favorites, repository.customFeeds) { all, favs, custom ->
            Triple(all, favs, custom)
        },
        combine(repository.recentFeeds, preferences.settings, audioController.state) { recents, settings, player ->
            Triple(recents, settings, player)
        },
        tacticalFlow,
        engineFlow,
    ) { (ctrl, map, transcripts), (allFeeds, favs, custom), (recents, settings, player), tactical, engine ->
        val query = ctrl.searchQuery.trim().lowercase()

        val filtered = allFeeds.filter { feed ->
            val matchesOnline = !settings.showOnlineOnly || feed.isOnline || feed.isCustom || feed.isFavorite
            val matchesCategory = when (ctrl.selectedCategory) {
                FeedCategory.ALL -> true
                FeedCategory.HLS -> feed.isHls
                else -> feed.category == ctrl.selectedCategory
            }
            val matchesQuery = query.isEmpty() ||
                feed.name.lowercase().contains(query) ||
                feed.locationLine.lowercase().contains(query) ||
                feed.tags.lowercase().contains(query) ||
                feed.category.label.lowercase().contains(query)
            matchesOnline && matchesCategory && matchesQuery
        }

        val codeQuery = ctrl.codeSearchQuery.trim().lowercase()
        val codes = RadioCodesData.allCodes.filter { item ->
            val matchesGroup = ctrl.selectedCodeGroup == CodeGroup.ALL || item.group == ctrl.selectedCodeGroup
            val matchesCode = codeQuery.isEmpty() ||
                item.code.lowercase().contains(codeQuery) ||
                item.meaning.lowercase().contains(codeQuery) ||
                item.detail.lowercase().contains(codeQuery)
            matchesGroup && matchesCode
        }

        ScannerUiState(
            currentTab = ctrl.currentTab,
            selectedCategory = ctrl.selectedCategory,
            searchQuery = ctrl.searchQuery,
            codeSearchQuery = ctrl.codeSearchQuery,
            selectedCodeGroup = ctrl.selectedCodeGroup,
            isRefreshing = ctrl.isRefreshing,
            syncError = ctrl.syncError,
            lastSyncSource = ctrl.lastSyncSource,
            statusBanner = ctrl.statusBanner,
            isPlayerExpanded = ctrl.isPlayerExpanded,
            showAddCustomDialog = ctrl.showAddCustomDialog,
            editingAgencyFeed = ctrl.editingAgencyFeed,
            isTranscribing = ctrl.isTranscribing,
            sttNotice = ctrl.sttNotice,
            activeAlertBanner = ctrl.activeAlertBanner,
            isRecording = engine.isRecording,
            isTriggerPreRollActive = engine.isTriggerPreRollActive,
            recordingDurationMs = engine.recDurationMs,
            onnxModelState = engine.onnx,
            recordingPlayback = engine.playback,
            feeds = allFeeds,
            filteredFeeds = filtered,
            geoFeeds = allFeeds.filter { it.hasCoordinates },
            favorites = favs,
            customFeeds = custom,
            recentFeeds = recents,
            transcripts = transcripts,
            customMarkers = tactical.customMarkers,
            triggerRules = tactical.triggerRules,
            triggerAlerts = tactical.triggerAlerts,
            recordings = tactical.recordings,
            filteredCodes = codes,
            settings = settings,
            playerState = player,
            mapState = map,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScannerUiState(isRefreshing = true),
    )

    init {
        audioController.setScanNextCallback { tuneNext() }

        viewModelScope.launch {
            repository.seedDefaultTriggerRulesIfEmpty()
            repository.seedLocalAgenciesIfMissing()
        }

        // Automatically download & initialize Whisper Base.en INT8 ONNX on first launch
        ensureLocalOnnxModel(forceRedownload = false)
        refreshRadar()

        viewModelScope.launch {
            preferences.settings.collect { settings ->
                // When local ONNX is active, PCM squelch runs natively in Kotlin so we avoid duplicate WebView MediaRecorder bursts
                val useWebSquelch = !settings.sttProvider.isLocalOnnx && settings.autoSquelchTranscribe
                audioController.updatePreferences(
                    autoReconnect = settings.autoReconnect,
                    scanSeconds = settings.scanIntervalSeconds,
                    bandpassEnabled = settings.bandpassEnabled,
                    compressorEnabled = settings.compressorEnabled,
                    autoSquelchEnabled = useWebSquelch,
                )
            }
        }

        // Live 16 kHz mono PCM stream -> rolling ring buffer + manual WAV recorder + local Whisper squelch
        viewModelScope.launch(Dispatchers.Default) {
            audioController.pcmChunks.collect { chunk ->
                audioRecorder.appendPcm(chunk.samples)

                val currentState = uiState.value
                val shouldLocalTranscribe =
                    currentState.settings.sttProvider.isLocalOnnx &&
                        currentState.settings.autoSquelchTranscribe &&
                        localWhisperEngine.isLoaded

                if (shouldLocalTranscribe) {
                    processPcmForLocalWhisper(
                        samples = chunk.samples,
                        feedId = chunk.feedId,
                        feedName = chunk.feedName,
                        threshold = currentState.playerState.squelchThreshold,
                    )
                }
            }
        }

        // Cloud STT burst callback (optional override)
        viewModelScope.launch {
            audioController.burstEvents.collect { burst ->
                val settings = uiState.value.settings
                if (settings.sttProvider.isLocalOnnx) {
                    // For local ONNX manual burst fallback, capture from rolling ring buffer instead
                    triggerManualLocalTranscribe()
                    return@collect
                }
                controls.update { it.copy(isTranscribing = true, sttNotice = null) }
                when (
                    val res = sttClient.transcribeBurst(
                        base64Audio = burst.base64,
                        mimeType = burst.mimeType,
                        durationMs = burst.durationMs,
                        feedId = burst.feedId,
                        feedName = burst.feedName,
                        provider = settings.sttProvider,
                        customWhisperUrl = settings.customWhisperUrl,
                    )
                ) {
                    is SttResult.Success -> {
                        handleNewTranscriptText(
                            text = res.segment.text,
                            feedId = res.segment.feedId,
                            feedName = res.segment.feedName,
                            providerLabel = res.segment.provider,
                            modelId = res.segment.model,
                            durationMs = res.segment.durationMs,
                            confidence = res.segment.confidence,
                        )
                        controls.update { it.copy(isTranscribing = false, sttNotice = null) }
                    }

                    is SttResult.MissingConfig -> {
                        controls.update { it.copy(isTranscribing = false, sttNotice = res.message) }
                    }

                    is SttResult.Error -> {
                        controls.update { it.copy(isTranscribing = false, sttNotice = res.message) }
                    }
                }
            }
        }

        viewModelScope.launch {
            audioController.burstErrors.collect { err ->
                controls.update { it.copy(sttNotice = err) }
            }
        }

        refreshFeeds(FeedCategory.ALL)
        refreshMapIncidents()
    }

    private fun processPcmForLocalWhisper(
        samples: ShortArray,
        feedId: String,
        feedName: String,
        threshold: Float,
    ) {
        if (samples.isEmpty()) return
        var sumSq = 0.0
        for (s in samples) {
            val f = s / 32768f
            sumSq += (f * f).toDouble()
        }
        val rms = sqrt(sumSq / samples.size).toFloat()
        val voiceThreshold = threshold.coerceIn(0.015f, 0.25f)

        var readyBurst: FloatArray? = null
        var burstFeedId = ""
        var burstFeedName = ""

        synchronized(pcmBurstLock) {
            if (pcmActiveFeedId != feedId) {
                pcmBurstBuffer.clear()
                pcmSpeaking = false
                pcmSilenceChunks = 0
                pcmActiveFeedId = feedId
                pcmActiveFeedName = feedName
            }

            if (rms >= voiceThreshold) {
                pcmSpeaking = true
                pcmSilenceChunks = 0
                for (s in samples) pcmBurstBuffer.add(s / 32768f)
            } else if (pcmSpeaking) {
                pcmSilenceChunks++
                for (s in samples) pcmBurstBuffer.add(s / 32768f)
            }

            val hitMaxLength = pcmBurstBuffer.size >= 16_000 * 9
            val hitEndOfTransmission = pcmSpeaking && pcmSilenceChunks >= 3 && pcmBurstBuffer.size >= 16_000 * 1
            if (hitMaxLength || hitEndOfTransmission) {
                readyBurst = pcmBurstBuffer.toFloatArray()
                burstFeedId = pcmActiveFeedId
                burstFeedName = pcmActiveFeedName
                pcmBurstBuffer.clear()
                pcmSpeaking = false
                pcmSilenceChunks = 0
            }
        }

        val audio = readyBurst ?: return
        runLocalWhisperOnAudio(audio, burstFeedId, burstFeedName)
    }

    fun triggerManualLocalTranscribe() {
        val state = uiState.value
        val activeFeed = state.playerState.activeFeed
        if (activeFeed == null || state.playerState.status != PlaybackStatus.LIVE) {
            controls.update { it.copy(sttNotice = "Tune a live stream first to transcribe audio.") }
            return
        }
        if (!state.settings.sttProvider.isLocalOnnx) {
            controls.update { it.copy(sttNotice = null) }
            audioController.triggerManualBurstCapture(9_000L)
            return
        }
        if (!localWhisperEngine.isLoaded) {
            controls.update {
                it.copy(
                    sttNotice = "Whisper Base.en ONNX is ${state.onnxModelState.status.name.lowercase()}. Wait for download to finish.",
                )
            }
            if (state.onnxModelState.status == OnnxModelStatus.NOT_DOWNLOADED ||
                state.onnxModelState.status == OnnxModelStatus.ERROR
            ) {
                ensureLocalOnnxModel(forceRedownload = false)
            }
            return
        }

        val snapshot: FloatArray = synchronized(pcmBurstLock) {
            val fromPending = if (pcmBurstBuffer.size >= 8_000) pcmBurstBuffer.toFloatArray() else null
            pcmBurstBuffer.clear()
            pcmSpeaking = false
            pcmSilenceChunks = 0
            fromPending ?: FloatArray(0)
        }

        if (snapshot.size >= 8_000) {
            runLocalWhisperOnAudio(snapshot, activeFeed.id, activeFeed.name)
            return
        }

        // Fall back to grabbing the last 8 seconds from the rolling WAV ring buffer
        viewModelScope.launch {
            val clip = audioRecorder.captureRollingClip(
                secondsBack = 8,
                feedId = activeFeed.id,
                feedName = activeFeed.name,
                triggerPhrase = null,
                transcriptText = "",
            )
            if (clip == null) {
                controls.update {
                    it.copy(
                        sttNotice = if (!state.playerState.corsAudioAvailable) {
                            "This stream blocks CORS audio capture. Try a CORS-enabled HLS channel for live Whisper STT."
                        } else {
                            "Buffering audio — wait a moment for live speech traffic."
                        },
                    )
                }
                return@launch
            }
            // Read back PCM bytes after 44-byte WAV header and delete temp clip
            val rawSamples = readWavFloatSamples(clip.filePath)
            audioRecorder.deleteFileSafely(clip.filePath)
            if (rawSamples.size >= 8_000) {
                runLocalWhisperOnAudio(rawSamples, activeFeed.id, activeFeed.name)
            } else {
                controls.update { it.copy(sttNotice = "Audio buffer too short — wait a few seconds and retry.") }
            }
        }
    }

    private fun readWavFloatSamples(path: String): FloatArray = runCatching {
        val bytes = java.io.File(path).readBytes()
        if (bytes.size <= 44) return FloatArray(0)
        val count = (bytes.size - 44) / 2
        val out = FloatArray(count)
        val bb = java.nio.ByteBuffer.wrap(bytes, 44, count * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            out[i] = bb.short / 32768f
        }
        out
    }.getOrDefault(FloatArray(0))

    private fun runLocalWhisperOnAudio(audio: FloatArray, feedId: String, feedName: String) {
        if (controls.value.isTranscribing) return
        viewModelScope.launch {
            controls.update { it.copy(isTranscribing = true, sttNotice = null) }
            val result = localWhisperEngine.transcribe(audio, 16_000)
            result.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    handleNewTranscriptText(
                        text = text,
                        feedId = feedId,
                        feedName = feedName,
                        providerLabel = SttProvider.LOCAL_ONNX_WHISPER_BASE.label,
                        modelId = SttProvider.LOCAL_ONNX_WHISPER_BASE.modelId,
                        durationMs = (audio.size * 1000L) / 16_000L,
                        confidence = null,
                    )
                }
                controls.update { it.copy(isTranscribing = false) }
            }.onFailure { err ->
                controls.update {
                    it.copy(
                        isTranscribing = false,
                        sttNotice = err.localizedMessage ?: "Whisper ONNX inference error",
                    )
                }
            }
        }
    }

    private suspend fun handleNewTranscriptText(
        text: String,
        feedId: String,
        feedName: String,
        providerLabel: String,
        modelId: String,
        durationMs: Long,
        confidence: Float?,
    ) {
        val normalized = PoliceRadioLexicon.normalize(text) ?: return
        val codes = PoliceRadioLexicon.extractCodes(normalized)
        val currentState = uiState.value
        val matchedRules = PoliceRadioLexicon.matchTriggers(normalized, currentState.triggerRules)
        val matchedPhrases = matchedRules.map { it.phrase }
        val now = System.currentTimeMillis()
        val segmentId = UUID.randomUUID().toString()

        // Hybrid geocoding (local Bradley County/Cleveland landmark index + bounded OSM Nominatim fallback)
        val resolved = runCatching { repository.resolveLocationFromTranscript(normalized) }.getOrNull()

        // Free offline plain-English breakdown enriched with resolved OSM context
        val breakdown = PlainEnglishBreakdownEngine.analyze(
            normalizedText = normalized,
            detectedCodes = codes,
            matchedTriggers = matchedPhrases,
            locationLabel = resolved?.queryLabel.orEmpty(),
            osmContext = resolved?.osmDisplayName.orEmpty(),
        )

        var linkedMarkerId: String? = null
        if (resolved != null && currentState.settings.autoPinLocations) {
            val candidateMarker = CustomMapMarker(
                id = UUID.randomUUID().toString(),
                label = resolved.queryLabel,
                iconType = breakdown.suggestedIcon,
                colorHex = breakdown.suggestedIcon.defaultColorHex,
                notes = breakdown.plainEnglishSummary,
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                createdAtMs = now,
                isAutoPinned = true,
                sourceTranscriptId = segmentId,
                osmDisplayName = resolved.osmDisplayName,
            )
            val (markerId, created) = repository.upsertAutoMarkerWithDedup(candidateMarker)
            linkedMarkerId = markerId
            if (created) {
                showBanner("Auto-pinned: ${resolved.queryLabel}")
            }
        }

        val segment = TranscriptSegment(
            id = segmentId,
            feedId = feedId,
            feedName = feedName,
            timestampMs = now,
            provider = providerLabel,
            model = modelId,
            text = normalized,
            detectedCodes = codes,
            matchedTriggers = matchedPhrases,
            confidence = confidence,
            durationMs = durationMs,
            incidentCategory = breakdown.incidentCategory,
            urgencyLevel = breakdown.urgencyLevel,
            plainEnglishSummary = breakdown.plainEnglishSummary,
            decodedTermsSummary = breakdown.decodedTermsSummary,
            resolvedLocationLabel = resolved?.queryLabel.orEmpty(),
            osmDisplayName = resolved?.osmDisplayName.orEmpty(),
            linkedMarkerId = linkedMarkerId,
        )
        repository.saveTranscript(segment)

        if (matchedRules.isNotEmpty()) {
            val intensity = currentState.settings.alertIntensity

            // Start continuous trigger recording prepended with the exact previous 9 seconds of PCM audio
            if (currentState.settings.autoClipOnTrigger &&
                (intensity == AlertIntensity.HIGH || intensity == AlertIntensity.MEDIUM)
            ) {
                val started = audioRecorder.startTriggerRecordingWithPreRoll(
                    feedId = feedId,
                    feedName = feedName,
                    triggerPhrase = matchedPhrases.first(),
                    transcriptText = normalized,
                    breakdownSummary = breakdown.plainEnglishSummary,
                    preRollSeconds = AudioRingBufferAndRecorder.TRIGGER_PRE_ROLL_SECONDS,
                )
                if (started) {
                    showBanner("Trigger REC active (9s pre-roll + live)")
                }
                triggerTailJob?.cancel()
                triggerTailJob = viewModelScope.launch {
                    delay(20_000L)
                    val saved = audioRecorder.stopActiveRecording(
                        extraTranscriptNote = normalized,
                        extraBreakdownSummary = breakdown.plainEnglishSummary,
                    )
                    if (saved != null) {
                        repository.saveRecording(saved)
                        showBanner("Saved alert clip (${saved.preRollSeconds}s pre-roll + live)")
                    }
                }
            }

            matchedRules.forEach { rule ->
                repository.recordTriggerHit(rule.id, now)
                repository.insertTriggerAlert(
                    TriggerAlertEvent(
                        id = UUID.randomUUID().toString(),
                        ruleId = rule.id,
                        phrase = rule.phrase,
                        intensity = intensity,
                        feedId = feedId,
                        feedName = feedName,
                        transcriptExcerpt = normalized.take(140),
                        recordingId = null,
                        timestampMs = now,
                    ),
                )
            }

            triggerAlertEngine.fire(
                intensity = intensity,
                phrases = matchedPhrases,
                feedName = feedName,
                transcriptExcerpt = normalized.take(120),
            )

            if (intensity != AlertIntensity.LOW) {
                showAlertBanner(
                    ActiveAlertBanner(
                        id = UUID.randomUUID().toString(),
                        phrases = matchedPhrases,
                        intensity = intensity,
                        feedName = feedName,
                        excerpt = breakdown.plainEnglishSummary.ifBlank { normalized.take(110) },
                        timestampMs = now,
                    ),
                )
            }
        }
    }

    private fun showAlertBanner(banner: ActiveAlertBanner) {
        controls.update { it.copy(activeAlertBanner = banner) }
        alertBannerJob?.cancel()
        alertBannerJob = viewModelScope.launch {
            delay(if (banner.intensity == AlertIntensity.HIGH) 9_000L else 5_500L)
            controls.update { current ->
                if (current.activeAlertBanner?.id == banner.id) current.copy(activeAlertBanner = null)
                else current
            }
        }
    }

    fun dismissAlertBanner() {
        alertBannerJob?.cancel()
        controls.update { it.copy(activeAlertBanner = null) }
    }

    // ---- ONNX Model Management ----

    fun ensureLocalOnnxModel(forceRedownload: Boolean = false) {
        if (modelDownloadJob?.isActive == true) return
        modelDownloadJob = viewModelScope.launch {
            val result = onnxModelManager.downloadModelIfNeeded(
                forceRedownload = forceRedownload,
                onReadyToInit = { files -> localWhisperEngine.load(files) },
            )
            if (result.isSuccess) {
                showBanner("Whisper Base.en ONNX ready on-device")
            }
        }
    }

    fun cancelModelDownload() {
        modelDownloadJob?.cancel()
        modelDownloadJob = null
    }

    fun deleteLocalModel() {
        modelDownloadJob?.cancel()
        viewModelScope.launch {
            localWhisperEngine.release()
            onnxModelManager.deleteModel()
            showBanner("Deleted local Whisper ONNX weights")
        }
    }

    // ---- Manual Radio Recording ----

    fun toggleRecording() {
        if (audioRecorder.isRecording.value) {
            triggerTailJob?.cancel()
            triggerTailJob = null
            viewModelScope.launch {
                val latest = uiState.value.transcripts.firstOrNull()
                val saved = audioRecorder.stopActiveRecording(
                    extraTranscriptNote = latest?.text.orEmpty(),
                    extraBreakdownSummary = latest?.plainEnglishSummary.orEmpty(),
                )
                if (saved != null) {
                    repository.saveRecording(saved)
                    val preLabel = if (saved.preRollSeconds > 0) " (${saved.preRollSeconds}s pre-roll + live)" else " (${saved.durationMs / 1000}s)"
                    showBanner("Saved WAV recording$preLabel")
                } else {
                    showBanner("Recording discarded (too short or no CORS PCM audio)")
                }
            }
        } else {
            val active = uiState.value.playerState.activeFeed
            if (active == null || uiState.value.playerState.status != PlaybackStatus.LIVE) {
                showBanner("Tune a live stream before recording.")
                return
            }
            if (!uiState.value.playerState.corsAudioAvailable) {
                showBanner("Recording requires a CORS-enabled HLS stream.")
                return
            }
            audioRecorder.startManualRecording(active.id, active.name)
            showBanner("Recording started · WAV 16 kHz mono")
        }
    }

    fun saveLastClip() {
        val active = uiState.value.playerState.activeFeed ?: run {
            showBanner("Tune a live stream first.")
            return
        }
        viewModelScope.launch {
            val lastText = uiState.value.transcripts.firstOrNull { it.feedId == active.id }?.text.orEmpty()
            val clip = audioRecorder.captureRollingClip(
                secondsBack = 14,
                feedId = active.id,
                feedName = active.name,
                triggerPhrase = null,
                transcriptText = lastText,
            )
            if (clip != null) {
                repository.saveRecording(clip)
                showBanner("Clipped last ${clip.durationMs / 1000}s to Clips")
            } else {
                showBanner("Buffer empty — play a CORS-enabled stream for a few seconds.")
            }
        }
    }

    fun togglePlayRecording(recording: RadioRecording) {
        recordingPlayer.togglePlay(recording.id, recording.filePath)
    }

    fun seekRecording(positionMs: Int) {
        recordingPlayer.seekTo(positionMs)
    }

    fun shareRecording(recording: RadioRecording) {
        recordingPlayer.shareRecording(recording.filePath, recording.title)
    }

    fun renameRecording(id: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameRecording(id, newTitle)
            showBanner("Recording renamed")
        }
    }

    fun deleteRecording(recording: RadioRecording) {
        if (recordingPlayer.state.value.activeRecordingId == recording.id) {
            recordingPlayer.stop()
        }
        viewModelScope.launch {
            audioRecorder.deleteFileSafely(recording.filePath)
            repository.deleteRecording(recording.id)
            showBanner("Recording deleted")
        }
    }

    // ---- Trigger Words & Alert Intensity ----

    fun addTriggerRule(phrase: String) {
        val clean = phrase.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            repository.upsertTriggerRule(
                TriggerRule(
                    id = UUID.randomUUID().toString(),
                    phrase = clean,
                    isEnabled = true,
                ),
            )
            showBanner("Added trigger: \"$clean\"")
        }
    }

    fun toggleTriggerRule(rule: TriggerRule) {
        viewModelScope.launch {
            repository.setTriggerRuleEnabled(rule.id, !rule.isEnabled)
        }
    }

    fun deleteTriggerRule(id: String) {
        viewModelScope.launch {
            repository.deleteTriggerRule(id)
        }
    }

    fun setAlertIntensity(intensity: AlertIntensity) {
        viewModelScope.launch {
            preferences.setAlertIntensity(intensity)
            showBanner("Alert intensity: ${intensity.label}")
        }
    }

    fun setAutoClipOnTrigger(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoClipOnTrigger(enabled)
        }
    }

    fun testTriggerAlert() {
        val intensity = uiState.value.settings.alertIntensity
        triggerAlertEngine.fire(
            intensity = intensity,
            phrases = listOf("TEST 10-33"),
            feedName = uiState.value.playerState.activeFeed?.name ?: "Test Channel",
            transcriptExcerpt = "Intensity verification alert (${intensity.label}).",
        )
        showAlertBanner(
            ActiveAlertBanner(
                id = UUID.randomUUID().toString(),
                phrases = listOf("TEST 10-33"),
                intensity = intensity,
                feedName = "Scanner Diagnostic",
                excerpt = "Alert intensity verified at ${intensity.label} level.",
                timestampMs = System.currentTimeMillis(),
            ),
        )
    }

    fun clearTriggerAlerts() {
        viewModelScope.launch {
            repository.clearTriggerAlerts()
            showBanner("Cleared alert log")
        }
    }

    // ---- Custom Map Markers ----

    fun toggleDropMarkerMode() {
        mapState.update {
            it.copy(
                isDropMarkerMode = !it.isDropMarkerMode,
                selectedIncident = null,
                selectedMapFeed = null,
                selectedMarker = null,
            )
        }
    }

    fun toggleUserMarkersLayer() {
        mapState.update { it.copy(showUserMarkersLayer = !it.showUserMarkersLayer) }
    }

    fun startAddMarkerAt(lat: Double, lon: Double) {
        mapState.update {
            it.copy(
                isDropMarkerMode = false,
                pendingMarkerCoord = lat to lon,
                editingMarker = null,
                selectedIncident = null,
                selectedMapFeed = null,
                selectedMarker = null,
            )
        }
    }

    fun startEditMarker(marker: CustomMapMarker) {
        mapState.update {
            it.copy(
                editingMarker = marker,
                pendingMarkerCoord = marker.latitude to marker.longitude,
                selectedMarker = null,
            )
        }
    }

    fun dismissMarkerComposer() {
        mapState.update { it.copy(pendingMarkerCoord = null, editingMarker = null) }
    }

    fun saveCustomMarker(
        label: String,
        iconType: MarkerIconType,
        notes: String,
        lat: Double,
        lon: Double,
        existingId: String? = null,
    ) {
        val cleanLabel = label.trim().ifBlank { iconType.label }
        viewModelScope.launch {
            repository.upsertCustomMarker(
                CustomMapMarker(
                    id = existingId ?: UUID.randomUUID().toString(),
                    label = cleanLabel,
                    iconType = iconType,
                    colorHex = iconType.defaultColorHex,
                    notes = notes.trim(),
                    latitude = lat,
                    longitude = lon,
                    createdAtMs = System.currentTimeMillis(),
                ),
            )
            mapState.update { it.copy(pendingMarkerCoord = null, editingMarker = null) }
            showBanner("Pinned \"$cleanLabel\" on map")
        }
    }

    fun selectMarker(marker: CustomMapMarker?) {
        mapState.update {
            it.copy(
                selectedMarker = marker,
                selectedIncident = null,
                selectedMapFeed = null,
            )
        }
    }

    fun deleteCustomMarker(id: String) {
        viewModelScope.launch {
            repository.deleteCustomMarker(id)
            mapState.update { it.copy(selectedMarker = null) }
            showBanner("Marker removed")
        }
    }

    // ---- Navigation / Directory / Playback ----

    fun selectTab(tab: ScannerTab) {
        controls.update { it.copy(currentTab = tab) }
        if (tab == ScannerTab.MAP) {
            if (mapState.value.incidents.isEmpty() && !mapState.value.isLoadingIncidents) {
                refreshMapIncidents()
            }
            if (mapState.value.radar.frames.isEmpty() && !mapState.value.radar.isLoading) {
                refreshRadar()
            }
            syncRadarLoop()
        } else {
            radarLoopJob?.cancel()
            radarLoopJob = null
        }
    }

    // ---- Auto-Pin & Camera Focus ----

    fun toggleAutoPinLocations(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoPinLocations(enabled)
            showBanner(if (enabled) "Auto-pin locations enabled" else "Auto-pin locations paused")
        }
    }

    fun clearAutoPinnedMarkers() {
        viewModelScope.launch {
            repository.clearAutoPinnedMarkers()
            mapState.update { state ->
                if (state.selectedMarker?.isAutoPinned == true) state.copy(selectedMarker = null)
                else state
            }
            showBanner("Cleared auto-pinned transcript markers")
        }
    }

    fun focusMarkerOnMap(markerId: String) {
        val target = uiState.value.customMarkers.firstOrNull { it.id == markerId } ?: return
        controls.update { it.copy(currentTab = ScannerTab.MAP) }
        mapState.update {
            it.copy(
                showUserMarkersLayer = true,
                selectedMarker = target,
                selectedIncident = null,
                selectedMapFeed = null,
                cameraFocusTarget = CameraFocusTarget(
                    id = UUID.randomUUID().toString(),
                    latitude = target.latitude,
                    longitude = target.longitude,
                    zoom = 14.5,
                ),
            )
        }
        syncRadarLoop()
    }

    fun focusBradleyCounty() {
        mapState.update {
            it.copy(
                cameraFocusTarget = CameraFocusTarget(
                    id = UUID.randomUUID().toString(),
                    latitude = LocalAgenciesData.BRADLEY_CENTER_LAT,
                    longitude = LocalAgenciesData.BRADLEY_CENTER_LON,
                    zoom = 11.5,
                ),
            )
        }
    }

    fun clearCameraFocus() {
        mapState.update { it.copy(cameraFocusTarget = null) }
    }

    // ---- Local Agency Stream URL Editing ----

    fun openEditAgencyUrl(feed: ScannerFeed) {
        controls.update { it.copy(editingAgencyFeed = feed) }
    }

    fun dismissEditAgencyUrl() {
        controls.update { it.copy(editingAgencyFeed = null) }
    }

    fun saveAgencyStreamUrl(feedId: String, streamUrl: String, playImmediately: Boolean) {
        val clean = streamUrl.trim()
        viewModelScope.launch {
            repository.updateFeedStreamUrl(feedId, clean)
            controls.update { it.copy(editingAgencyFeed = null) }
            showBanner(
                if (clean.isBlank()) "Cleared stream URL (kept on map)"
                else "Updated agency stream URL",
            )
            if (playImmediately && clean.isNotBlank()) {
                val updated = uiState.value.feeds.firstOrNull { it.id == feedId }
                if (updated != null) {
                    tuneFeed(updated.copy(streamUrl = clean, isOnline = true))
                }
            }
        }
    }

    // ---- RainViewer Live Weather Radar ----

    fun refreshRadar() {
        viewModelScope.launch {
            mapState.update { it.copy(radar = it.radar.copy(isLoading = true, error = null)) }
            val result = repository.fetchRadarTimeline()
            mapState.update { current ->
                val lastIdx = (result.frames.size - 1).coerceAtLeast(0)
                current.copy(
                    radar = current.radar.copy(
                        isLoading = false,
                        error = result.error,
                        host = result.host.ifBlank { current.radar.host },
                        frames = result.frames.ifEmpty { current.radar.frames },
                        currentFrameIndex = if (result.frames.isNotEmpty()) lastIdx else current.radar.currentFrameIndex,
                    ),
                )
            }
            syncRadarLoop()
        }
    }

    fun toggleRadarLayer() {
        val nextShow = !mapState.value.radar.showRadarLayer
        mapState.update { it.copy(radar = it.radar.copy(showRadarLayer = nextShow)) }
        if (nextShow && mapState.value.radar.frames.isEmpty() && !mapState.value.radar.isLoading) {
            refreshRadar()
        }
        syncRadarLoop()
    }

    fun toggleRadarPlay() {
        mapState.update { it.copy(radar = it.radar.copy(isPlaying = !it.radar.isPlaying)) }
        syncRadarLoop()
    }

    fun scrubRadarFrame(index: Int) {
        mapState.update { current ->
            val max = (current.radar.frames.size - 1).coerceAtLeast(0)
            current.copy(
                radar = current.radar.copy(
                    currentFrameIndex = index.coerceIn(0, max),
                    isPlaying = false,
                ),
            )
        }
        syncRadarLoop()
    }

    fun cycleRadarOpacity() {
        mapState.update { current ->
            val next = when {
                current.radar.opacity >= 0.8f -> 0.45f
                current.radar.opacity >= 0.6f -> 0.85f
                else -> 0.65f
            }
            current.copy(radar = current.radar.copy(opacity = next))
        }
    }

    private fun syncRadarLoop() {
        radarLoopJob?.cancel()
        val radar = mapState.value.radar
        val shouldPlay = controls.value.currentTab == ScannerTab.MAP &&
            radar.showRadarLayer &&
            radar.isPlaying &&
            radar.frames.size > 1
        if (!shouldPlay) return
        radarLoopJob = viewModelScope.launch {
            while (true) {
                delay(650L)
                mapState.update { current ->
                    val count = current.radar.frames.size
                    if (count <= 1) return@update current
                    val nextIdx = (current.radar.currentFrameIndex + 1) % count
                    current.copy(radar = current.radar.copy(currentFrameIndex = nextIdx))
                }
            }
        }
    }

    fun selectCategory(category: FeedCategory) {
        controls.update { it.copy(selectedCategory = category) }
        val existingCount = uiState.value.feeds.count {
            when (category) {
                FeedCategory.ALL -> true
                FeedCategory.HLS -> it.isHls
                else -> it.category == category
            }
        }
        if (existingCount < 4) refreshFeeds(category)
    }

    fun updateSearchQuery(query: String) {
        controls.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length >= 3) {
            searchJob = viewModelScope.launch {
                delay(450L)
                val result = repository.searchRemote(query)
                if (result is DirectorySyncResult.Error) {
                    controls.update { it.copy(syncError = result.message) }
                } else {
                    controls.update { it.copy(syncError = null) }
                }
            }
        }
    }

    fun updateCodeSearchQuery(query: String) = controls.update { it.copy(codeSearchQuery = query) }
    fun selectCodeGroup(group: CodeGroup) = controls.update { it.copy(selectedCodeGroup = group) }

    fun refreshFeeds(category: FeedCategory = controls.value.selectedCategory) {
        viewModelScope.launch {
            controls.update { it.copy(isRefreshing = true, syncError = null) }
            val primaryUrl = uiState.value.settings.primaryHlsServerUrl
            when (val result = repository.refreshDirectory(category, primaryUrl)) {
                is DirectorySyncResult.Success -> {
                    controls.update {
                        it.copy(
                            isRefreshing = false,
                            syncError = null,
                            lastSyncSource = result.sourceLabel,
                        )
                    }
                    showBanner("Synced ${result.fetchedCount} feeds · ${result.sourceLabel}")
                }
                is DirectorySyncResult.Error -> {
                    controls.update { it.copy(isRefreshing = false, syncError = result.message) }
                }
            }
        }
    }

    fun refreshMapIncidents() {
        viewModelScope.launch {
            mapState.update { it.copy(isLoadingIncidents = true, incidentError = null) }
            val nwsResult = repository.fetchNwsAlerts()
            val customUrl = uiState.value.settings.customGeoJsonUrl
            val customResult = if (customUrl.isNotBlank()) repository.fetchCustomGeoJson(customUrl) else null

            val combinedIncidents = buildList {
                if (nwsResult is IncidentSyncResult.Success) addAll(nwsResult.incidents)
                if (customResult is IncidentSyncResult.Success) addAll(customResult.incidents)
            }.sortedBy { it.severity.ordinal }

            val err = when {
                nwsResult is IncidentSyncResult.Error && customResult is IncidentSyncResult.Error ->
                    "${nwsResult.message} · ${customResult.message}"
                nwsResult is IncidentSyncResult.Error -> nwsResult.message
                customResult is IncidentSyncResult.Error -> customResult.message
                else -> null
            }

            mapState.update { current ->
                current.copy(
                    incidents = combinedIncidents,
                    nwsPolygonsJson = (nwsResult as? IncidentSyncResult.Success)?.polygonFeatureCollectionJson
                        ?: current.nwsPolygonsJson,
                    nwsPointsJson = (nwsResult as? IncidentSyncResult.Success)?.pointFeatureCollectionJson
                        ?: current.nwsPointsJson,
                    customPolygonsJson = (customResult as? IncidentSyncResult.Success)?.polygonFeatureCollectionJson
                        ?: MapOverlayState.EMPTY_FC,
                    customPointsJson = (customResult as? IncidentSyncResult.Success)?.pointFeatureCollectionJson
                        ?: MapOverlayState.EMPTY_FC,
                    isLoadingIncidents = false,
                    incidentError = err,
                )
            }
        }
    }

    fun toggleFeedsLayer() = mapState.update { it.copy(showFeedsLayer = !it.showFeedsLayer) }
    fun toggleNwsLayer() = mapState.update { it.copy(showNwsLayer = !it.showNwsLayer) }
    fun toggleCustomLayer() = mapState.update { it.copy(showCustomLayer = !it.showCustomLayer) }
    fun selectIncident(incident: MapIncident?) =
        mapState.update { it.copy(selectedIncident = incident, selectedMapFeed = null, selectedMarker = null) }
    fun selectMapFeed(feed: ScannerFeed?) =
        mapState.update { it.copy(selectedMapFeed = feed, selectedIncident = null, selectedMarker = null) }

    fun tuneFeed(feed: ScannerFeed) {
        if (feed.streamUrl.isBlank()) {
            controls.update { it.copy(editingAgencyFeed = feed) }
            showBanner("Add an authorized stream URL for ${feed.name} first.")
            return
        }
        audioController.playFeed(feed)
        viewModelScope.launch { repository.markPlayed(feed) }
    }

    fun togglePlayPause() = audioController.togglePlayPause()
    fun retryStream() = audioController.retry()

    fun stopStream() {
        if (audioRecorder.isRecording.value) toggleRecording()
        audioController.stop()
        controls.update { it.copy(isPlayerExpanded = false) }
    }

    fun tuneNext() {
        val list = activeQueue()
        if (list.isEmpty()) return
        val currentId = uiState.value.playerState.activeFeed?.id
        val index = list.indexOfFirst { it.id == currentId }
        tuneFeed(list[(index + 1) % list.size])
    }

    fun tunePrevious() {
        val list = activeQueue()
        if (list.isEmpty()) return
        val currentId = uiState.value.playerState.activeFeed?.id
        val index = list.indexOfFirst { it.id == currentId }
        val prevIndex = if (index <= 0) list.lastIndex else index - 1
        tuneFeed(list[prevIndex])
    }

    private fun activeQueue(): List<ScannerFeed> {
        val state = uiState.value
        return when (state.currentTab) {
            ScannerTab.MAP -> state.geoFeeds
            else -> state.filteredFeeds
        }.ifEmpty { state.feeds }
    }

    fun toggleFavorite(feed: ScannerFeed) {
        val targetFav = !feed.isFavorite
        audioController.syncFavoriteFlag(feed.id, targetFav)
        viewModelScope.launch { repository.toggleFavorite(feed) }
        showBanner(if (targetFav) "Saved to Favorites" else "Removed from Favorites")
    }

    fun toggleScanMode() {
        if (uiState.value.playerState.activeFeed == null) {
            activeQueue().firstOrNull()?.let { tuneFeed(it) }
        }
        audioController.toggleScanMode()
        val enabled = audioController.state.value.isScanModeEnabled
        showBanner(
            if (enabled) "Auto-scan active (${uiState.value.settings.scanIntervalSeconds}s dwell)"
            else "Auto-scan paused",
        )
    }

    fun setSleepTimer(minutes: Int?) {
        audioController.startSleepTimer(minutes)
        showBanner(
            if (minutes == null || minutes <= 0) "Sleep timer cleared"
            else "Sleep timer set for ${minutes}m",
        )
    }

    fun setBandpassEnabled(enabled: Boolean) {
        audioController.setBandpassEnabled(enabled)
        viewModelScope.launch { preferences.setBandpassEnabled(enabled) }
    }

    fun setCompressorEnabled(enabled: Boolean) {
        audioController.setCompressorEnabled(enabled)
        viewModelScope.launch { preferences.setCompressorEnabled(enabled) }
    }

    fun setGain(gain: Float) = audioController.setGain(gain)
    fun setSquelchThreshold(threshold: Float) = audioController.setSquelchThreshold(threshold)

    fun setAutoSquelchTranscribe(enabled: Boolean) {
        val useWebSquelch = !uiState.value.settings.sttProvider.isLocalOnnx && enabled
        audioController.setAutoSquelch(useWebSquelch)
        viewModelScope.launch { preferences.setAutoSquelchTranscribe(enabled) }
    }

    fun triggerBurstCapture() = triggerManualLocalTranscribe()

    fun setSttProvider(provider: SttProvider) {
        viewModelScope.launch {
            preferences.setSttProvider(provider)
            showBanner("STT model switched to ${provider.shortBadge}")
            if (provider.isLocalOnnx && !localWhisperEngine.isLoaded) {
                ensureLocalOnnxModel(false)
            }
        }
    }

    fun savePrimaryHlsServerUrl(url: String) {
        viewModelScope.launch {
            preferences.setPrimaryHlsServerUrl(url)
            if (url.isNotBlank()) {
                controls.update { it.copy(isRefreshing = true) }
                when (val res = repository.syncPrimaryHlsServer(url)) {
                    is DirectorySyncResult.Success -> {
                        controls.update { it.copy(isRefreshing = false, lastSyncSource = res.sourceLabel) }
                        showBanner("Connected HLS server · ${res.fetchedCount} feed(s)")
                    }
                    is DirectorySyncResult.Error -> {
                        controls.update { it.copy(isRefreshing = false, syncError = res.message) }
                        showBanner(res.message)
                    }
                }
            } else {
                showBanner("Cleared primary HLS server (Radio Browser active)")
            }
        }
    }

    fun saveCustomGeoJsonUrl(url: String) {
        viewModelScope.launch {
            preferences.setCustomGeoJsonUrl(url)
            showBanner(if (url.isBlank()) "Cleared custom GeoJSON layer" else "Custom GeoJSON layer saved")
            refreshMapIncidents()
        }
    }

    fun saveCustomWhisperUrl(url: String) {
        viewModelScope.launch {
            preferences.setCustomWhisperUrl(url)
            showBanner(if (url.isBlank()) "Cleared custom Whisper URL" else "Custom Whisper URL saved")
        }
    }

    fun clearTranscripts() {
        viewModelScope.launch {
            repository.clearTranscripts()
            showBanner("Cleared transcript history")
        }
    }

    fun dismissSttNotice() = controls.update { it.copy(sttNotice = null) }
    fun setPlayerExpanded(expanded: Boolean) = controls.update { it.copy(isPlayerExpanded = expanded) }
    fun setShowAddCustomDialog(show: Boolean) = controls.update { it.copy(showAddCustomDialog = show) }

    fun addCustomFeed(
        name: String,
        streamUrl: String,
        category: FeedCategory,
        location: String,
        playImmediately: Boolean = true,
    ) {
        viewModelScope.launch {
            val saved = repository.addCustomFeed(name, streamUrl, category, location)
            controls.update { it.copy(showAddCustomDialog = false) }
            showBanner("Added custom stream: ${saved.name}")
            if (playImmediately) tuneFeed(saved)
        }
    }

    fun deleteCustomFeed(feed: ScannerFeed) {
        if (uiState.value.playerState.activeFeed?.id == feed.id) audioController.stop()
        viewModelScope.launch { repository.deleteCustomFeed(feed.id) }
        showBanner("Removed ${feed.name}")
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoReconnect(enabled) }
    }

    fun setShowOnlineOnly(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowOnlineOnly(enabled) }
    }

    fun setScanIntervalSeconds(seconds: Int) {
        viewModelScope.launch { preferences.setScanIntervalSeconds(seconds) }
    }

    fun setDefaultSleepMinutes(minutes: Int) {
        viewModelScope.launch { preferences.setDefaultSleepMinutes(minutes) }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearCache()
            showBanner("Cleared cached directory feeds (favorites kept)")
        }
    }

    fun clearBanner() = controls.update { it.copy(statusBanner = null) }

    private fun showBanner(message: String) {
        controls.update { it.copy(statusBanner = message) }
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(3_200L)
            controls.update { it.copy(statusBanner = null) }
        }
    }

    override fun onCleared() {
        triggerTailJob?.cancel()
        radarLoopJob?.cancel()
        recordingPlayer.stop()
        audioController.release()
        super.onCleared()
    }

    class Factory(
        private val repository: ScannerRepository,
        private val preferences: ScannerPreferences,
        private val audioController: WebAudioHlsController,
        private val sttClient: RadioSttClient,
        private val onnxModelManager: OnnxModelManager,
        private val localWhisperEngine: LocalWhisperEngine,
        private val audioRecorder: AudioRingBufferAndRecorder,
        private val recordingPlayer: RecordingPlayer,
        private val triggerAlertEngine: TriggerAlertEngine,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScannerViewModel(
                repository,
                preferences,
                audioController,
                sttClient,
                onnxModelManager,
                localWhisperEngine,
                audioRecorder,
                recordingPlayer,
                triggerAlertEngine,
            ) as T
        }
    }
}
