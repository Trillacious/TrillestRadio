package com.trillai.trillestradio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.data.model.AlertPresentation
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.data.model.TranscriptSegment
import com.trillai.trillestradio.stt.OnnxModelState
import com.trillai.trillestradio.stt.OnnxModelStatus
import com.trillai.trillestradio.ui.components.MonoSpecPill
import com.trillai.trillestradio.ui.components.SignalBarsVisualizer
import com.trillai.trillestradio.ui.components.composeIcon
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.DispatchCrimsonContainer
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalAmberContainer
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SignalEmeraldContainer
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextMuted
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveConsoleScreen(
    state: ScannerUiState,
    onTuneFeed: (ScannerFeed) -> Unit,
    onOpenDeck: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenTriggers: () -> Unit,
    onToggleRecording: () -> Unit,
    onSaveLastClip: () -> Unit,
    onCaptureTranscribe: () -> Unit,
    onToggleAutoSquelch: (Boolean) -> Unit,
    onRetryModelDownload: () -> Unit,
    onCancelModelDownload: () -> Unit,
    onDismissSttNotice: () -> Unit,
    onClearTranscripts: () -> Unit,
    onJumpToMarker: (String) -> Unit,
    onPlayTranscriptAudio: (TranscriptSegment) -> Unit,
    onShareTranscriptAudio: (TranscriptSegment) -> Unit,
    onCorrectTranscript: (String, String) -> Unit,
    onUpdateMatterNotes: (TranscriptSegment, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFeed = state.playerState.activeFeed
    val isLive = state.playerState.status == PlaybackStatus.LIVE
    val quickFeeds = (state.favorites + state.recentFeeds + state.filteredFeeds)
        .distinctBy { it.id }
        .take(10)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Spacer(Modifier.height(4.dp))

        // Compact Live Tuner Header with FFT scope
        Surface(
            color = SurfaceDeck,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    if (isLive) RadarCyan.copy(alpha = 0.5f) else BorderHairline,
                    RoundedCornerShape(16.dp),
                )
                .clickable {
                    if (activeFeed != null) onOpenDeck() else onOpenChannels()
                }
                .testTag("console_tuner_header"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        state.isRecording -> DispatchCrimson
                                        isLive -> SignalEmerald
                                        state.playerState.status == PlaybackStatus.BUFFERING -> SignalAmber
                                        else -> TextMuted
                                    },
                                ),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeFeed?.name ?: "No Channel Tuned",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    activeFeed == null -> "Tap to pick a police/fire/EMS channel"
                                    state.isRecording && state.isTriggerPreRollActive -> "REC [PRE 9s + LIVE] ${formatDurationMs(state.recordingDurationMs)}"
                                    state.isRecording -> "REC ${formatDurationMs(state.recordingDurationMs)} · 16 kHz WAV"
                                    state.isTranscribing -> "${state.settings.sttProvider.shortBadge} transcribing burst…"
                                    isLive && state.playerState.corsAudioAvailable -> "LIVE · Local ONNX PCM feed active"
                                    isLive -> "LIVE · Stream blocks CORS PCM tap"
                                    else -> "${state.playerState.status.name} · ${activeFeed.technicalSpec}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    state.isRecording -> DispatchCrimson
                                    state.isTranscribing -> SignalAmber
                                    isLive && state.playerState.corsAudioAvailable -> SignalEmerald
                                    else -> TextSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (activeFeed != null) {
                        MonoSpecPill(
                            text = state.settings.sttProvider.shortBadge,
                            color = if (state.onnxModelState.isReady || !state.settings.sttProvider.isLocalOnnx) RadarCyan else SignalAmber,
                        )
                    } else {
                        Button(
                            onClick = onOpenChannels,
                            colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("console_pick_channel_btn"),
                        ) {
                            Text("Tune")
                        }
                    }
                }

                if (isLive) {
                    SignalBarsVisualizer(
                        status = state.playerState.status,
                        fftBins = state.playerState.fftBins,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                    )
                }
            }
        }

        // Collapsible ONNX Model Download / Status Strip
        AnimatedVisibility(visible = state.settings.sttProvider.isLocalOnnx && !state.onnxModelState.isReady) {
            OnnxModelProgressCard(
                modelState = state.onnxModelState,
                onDownloadOrRetry = onRetryModelDownload,
                onCancel = onCancelModelDownload,
            )
        }

        // Primary Tactical Action Bar: REC / Clip / Transcribe / Auto-STT / DSP
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            item {
                val recColor = if (state.isRecording) DispatchCrimson else SurfaceElevated
                val recContent = if (state.isRecording) Color.White else DispatchCrimson
                Surface(
                    color = recColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, DispatchCrimson.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleRecording)
                        .testTag("console_record_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            contentDescription = "Record radio",
                            tint = recContent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = when {
                                state.isRecording && state.isTriggerPreRollActive -> "PRE 9s + ${formatDurationMs(state.recordingDurationMs)}"
                                state.isRecording -> "STOP ${formatDurationMs(state.recordingDurationMs)}"
                                else -> "REC"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = recContent,
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onCaptureTranscribe,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadarCyanContainer,
                        contentColor = RadarCyan,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, RadarCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("console_transcribe_button"),
                ) {
                    if (state.isTranscribing) {
                        CircularProgressIndicator(color = RadarCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Transcribe", style = MaterialTheme.typography.labelMedium)
                }
            }

            item {
                OutlinedButton(
                    onClick = onSaveLastClip,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("console_clip_button"),
                ) {
                    Icon(Icons.Filled.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalAmber)
                    Spacer(Modifier.width(6.dp))
                    Text("Clip 14s", style = MaterialTheme.typography.labelMedium, color = SignalAmber)
                }
            }

            item {
                FilterChip(
                    selected = state.settings.autoSquelchTranscribe,
                    onClick = { onToggleAutoSquelch(!state.settings.autoSquelchTranscribe) },
                    label = { Text("Auto-STT", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceDeck,
                        selectedContainerColor = SignalEmeraldContainer,
                        selectedLabelColor = SignalEmerald,
                        selectedLeadingIconColor = SignalEmerald,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("console_auto_stt_chip"),
                )
            }

            item {
                OutlinedButton(
                    onClick = onOpenDeck,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("console_dsp_button"),
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                    Spacer(Modifier.width(6.dp))
                    Text("DSP", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }

        // Optional inline STT Notice
        AnimatedVisibility(visible = state.sttNotice != null) {
            state.sttNotice?.let { notice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SignalAmberContainer)
                        .border(1.dp, SignalAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissSttNotice) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss notice", tint = TextSecondary)
                    }
                }
            }
        }

        // Live Transcripts Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LIVE TRANSCRIPT FEED",
                    style = MaterialTheme.typography.labelMedium,
                    color = RadarCyan,
                    fontWeight = FontWeight.Bold,
                )
                MonoSpecPill(
                    text = "${state.transcripts.size}",
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = SignalAmberContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clickable(onClick = onOpenTriggers)
                        .testTag("console_triggers_badge"),
                ) {
                    Text(
                        text = "TRIGGERS: ${state.settings.alertIntensity.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                if (state.transcripts.isNotEmpty()) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable(onClick = onClearTranscripts)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Dominant Live Transcript Stream
        if (state.transcripts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDeck)
                    .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = RadarCyan.copy(alpha = 0.7f),
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "Waiting for radio transmissions",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = when {
                            activeFeed == null -> "Pick a live HLS scanner channel below to begin monitoring & local ONNX transcription."
                            state.onnxModelState.status == OnnxModelStatus.DOWNLOADING -> "Downloading ${state.onnxModelState.modelName} weights (${state.onnxModelState.sizeMbLabel}). Audio plays immediately."
                            !state.onnxModelState.isReady && state.settings.sttProvider.isLocalOnnx -> "Download the ${state.onnxModelState.modelName} model above for free offline police-radio transcription."
                            else -> "Auto-STT listens on live CORS audio bursts. Tap \"Transcribe\" anytime to decode the latest buffer."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("console_transcript_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(state.transcripts, key = { it.id }) { segment ->
                    TranscriptCard(
                        segment = segment,
                        onJumpToMarker = onJumpToMarker,
                        onPlayAudio = onPlayTranscriptAudio,
                        onShareAudio = onShareTranscriptAudio,
                        onCorrectText = onCorrectTranscript,
                        onUpdateMatterNotes = onUpdateMatterNotes,
                    )
                }
            }
        }

        // Quick-Tune Horizontal Channel Strip
        if (quickFeeds.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(quickFeeds, key = { it.id }) { feed ->
                    val selected = activeFeed?.id == feed.id
                    Surface(
                        color = if (selected) RadarCyanContainer else SurfaceDeck,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(
                                1.dp,
                                if (selected) RadarCyan else BorderHairline,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onTuneFeed(feed) }
                            .testTag("quick_tune_${feed.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = if (selected) RadarCyan else TextMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = feed.name.take(22),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) RadarCyan else TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnnxModelProgressCard(
    modelState: OnnxModelState,
    onDownloadOrRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SignalAmber.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("onnx_progress_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = modelState.modelName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = when (modelState.status) {
                            OnnxModelStatus.DOWNLOADING -> "${modelState.currentFileLabel} · ${modelState.sizeMbLabel}"
                            OnnxModelStatus.INITIALIZING -> "Initializing Sherpa-ONNX runtime…"
                            OnnxModelStatus.ERROR -> modelState.errorMessage ?: "Download failed"
                            else -> "Free offline speech model (~161 MB). Zero API keys required."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (modelState.status == OnnxModelStatus.ERROR) DispatchCrimson else SignalAmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                when (modelState.status) {
                    OnnxModelStatus.DOWNLOADING -> {
                        OutlinedButton(
                            onClick = onCancel,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Cancel", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OnnxModelStatus.INITIALIZING -> {
                        CircularProgressIndicator(color = RadarCyan, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    }
                    else -> {
                        Button(
                            onClick = onDownloadOrRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = TextInverse),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("onnx_download_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (modelState.status == OnnxModelStatus.ERROR) "Retry" else "Download")
                        }
                    }
                }
            }

            if (modelState.status == OnnxModelStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { modelState.progressFraction },
                    color = SignalAmber,
                    trackColor = BorderHairline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranscriptCard(
    segment: TranscriptSegment,
    onJumpToMarker: (String) -> Unit,
    onPlayAudio: (TranscriptSegment) -> Unit,
    onShareAudio: (TranscriptSegment) -> Unit,
    onCorrectText: (String, String) -> Unit,
    onUpdateMatterNotes: (TranscriptSegment, String) -> Unit,
) {
    val hasTrigger = segment.matchedTriggers.isNotEmpty()
    val visual = AlertPresentation.styleFor(AlertPresentation.classify(segment.text, segment.feedName))
    val visualColor = Color(android.graphics.Color.parseColor(visual.primaryColorHex))
    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(segment.timestampMs))
    var expanded by remember(segment.id) { mutableStateOf(false) }
    var editingText by remember(segment.id) { mutableStateOf(false) }
    var editingNotes by remember(segment.id) { mutableStateOf(false) }
    var correction by remember(segment.id, segment.text) { mutableStateOf(segment.text) }
    var matterNotes by remember(segment.id, segment.matterNotes) { mutableStateOf(segment.matterNotes) }

    val urgencyColor = when (segment.urgencyLevel.lowercase(Locale.US)) {
        "critical" -> DispatchCrimson
        "elevated" -> SignalAmber
        else -> SignalEmerald
    }
    val hasBreakdown = segment.plainEnglishSummary.isNotBlank() ||
        segment.decodedTermsSummary.isNotBlank() ||
        segment.resolvedLocationLabel.isNotBlank()

    Surface(
        color = if (hasTrigger) {
            Color(android.graphics.Color.parseColor(visual.screenTintHex)).copy(alpha = 0.65f)
        } else {
            SurfaceDeck
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (hasTrigger) visualColor.copy(alpha = 0.75f) else BorderHairline,
                RoundedCornerShape(14.dp),
            )
            .clickable { expanded = !expanded }
            .testTag("transcript_card_${segment.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = segment.feedName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hasTrigger) DispatchCrimson else RadarCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = visual.iconType.composeIcon(),
                    contentDescription = visual.division.label,
                    tint = visualColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "$timeStr · ${segment.model.take(14)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = TextMuted,
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse transcript details" else "Expand transcript details",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = segment.text,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
            )

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextButton(onClick = { onPlayAudio(segment) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Review audio", style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                }
                TextButton(onClick = { onShareAudio(segment) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Share clip", style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                }
                TextButton(
                    onClick = {
                        correction = segment.text
                        editingText = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Correct text", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }

            if (segment.matterId != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(RadarCyanContainer.copy(alpha = 0.45f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "MATTER · ${segment.matterTitle} · ${segment.matterTranscriptCount} related report(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = RadarCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Start ${formatClock(segment.matterStartMs)}  ·  End ${formatClock(segment.matterEndMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                    if (segment.matterNotes.isNotBlank()) {
                        Text(segment.matterNotes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    TextButton(
                        onClick = {
                            matterNotes = segment.matterNotes
                            editingNotes = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Edit matter notes", style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                    }
                }
            }

            // Plain-English Breakdown strip
            if (hasBreakdown) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, urgencyColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            MonoSpecPill(
                                text = segment.incidentCategory.uppercase(Locale.US),
                                color = RadarCyan,
                            )
                            MonoSpecPill(
                                text = segment.urgencyLevel.uppercase(Locale.US),
                                color = urgencyColor,
                            )
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Collapse breakdown" else "Expand breakdown",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    if (segment.plainEnglishSummary.isNotBlank()) {
                        Text(
                            text = segment.plainEnglishSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }

                    AnimatedVisibility(visible = expanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (segment.decodedTermsSummary.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "DECODED TERMS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalAmber,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = segment.decodedTermsSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            if (segment.osmDisplayName.isNotBlank() || segment.resolvedLocationLabel.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (segment.locationMatchQuality == "ROAD_FALLBACK") {
                                        Text(
                                            text = "Road-level match — review the saved audio before relying on this pin.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalAmber,
                                        )
                                        Text(
                                            text = "Possible matched address: ${segment.possibleMatchedAddress.ifBlank { segment.osmDisplayName }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                        )
                                    } else {
                                        Text(
                                            text = "Location: ${segment.osmDisplayName.ifBlank { segment.resolvedLocationLabel }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalEmerald,
                                        )
                                    }
                                    if (segment.audioRecordingId != null) {
                                        Text(
                                            text = "Original audio clip saved for review",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                            if (segment.originalText.isNotBlank() && segment.originalText != segment.text) {
                                Text(
                                    text = "Original transcription: ${segment.originalText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }

                    val markerId = segment.linkedMarkerId
                    if (markerId != null) {
                        OutlinedButton(
                            onClick = { onJumpToMarker(markerId) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("jump_to_map_${segment.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = SignalEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "View on Map",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalEmerald,
                            )
                        }
                    }
                }
            }

            if (segment.detectedCodes.isNotEmpty() || segment.matchedTriggers.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    segment.matchedTriggers.forEach { hit ->
                        MonoSpecPill(
                            text = "ALERT: ${hit.uppercase()}",
                            color = DispatchCrimson,
                        )
                    }
                    segment.detectedCodes.forEach { code ->
                        MonoSpecPill(
                            text = code,
                            color = SignalAmber,
                        )
                    }
                }
            }
                }
            }

            if (editingText) {
                AlertDialog(
                    onDismissRequest = { editingText = false },
                    title = { Text("Correct transcript", color = TextPrimary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = correction,
                                onValueChange = { correction = it },
                                label = { Text("Corrected text") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "This correction will be reused for matching future transcriptions. The original text and audio remain available.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onCorrectText(segment.id, correction)
                                editingText = false
                            },
                        ) { Text("Save correction", color = RadarCyan) }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingText = false }) { Text("Cancel", color = TextSecondary) }
                    },
                )
            }

            if (editingNotes) {
                AlertDialog(
                    onDismissRequest = { editingNotes = false },
                    title = { Text("Matter notes", color = TextPrimary) },
                    text = {
                        OutlinedTextField(
                            value = matterNotes,
                            onValueChange = { matterNotes = it },
                            label = { Text("Notes for all related reports") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onUpdateMatterNotes(segment, matterNotes)
                                editingNotes = false
                            },
                        ) { Text("Save notes", color = RadarCyan) }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingNotes = false }) { Text("Cancel", color = TextSecondary) }
                    },
                )
            }
        }
    }
}

private fun formatClock(ms: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ms))

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
