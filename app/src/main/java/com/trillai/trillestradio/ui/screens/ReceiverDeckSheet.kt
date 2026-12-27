package com.trillai.trillestradio.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.R
import com.trillai.trillestradio.audio.PlaybackStatus
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.ui.components.CategoryBadge
import com.trillai.trillestradio.ui.components.LiveStatusBadge
import com.trillai.trillestradio.ui.components.MonoSpecPill
import com.trillai.trillestradio.ui.components.OscilloscopeWave
import com.trillai.trillestradio.ui.components.SignalBarsVisualizer
import com.trillai.trillestradio.ui.components.formatElapsed
import com.trillai.trillestradio.ui.components.visual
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
fun ReceiverDeckOverlay(
    state: ScannerUiState,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRetry: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onToggleFavorite: (ScannerFeed) -> Unit,
    onToggleScan: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onToggleBandpass: (Boolean) -> Unit,
    onToggleCompressor: (Boolean) -> Unit,
    onChangeGain: (Float) -> Unit,
    onChangeSquelch: (Float) -> Unit,
    onToggleAutoSquelch: (Boolean) -> Unit,
    onSelectSttProvider: (SttProvider) -> Unit,
    onTriggerBurstCapture: () -> Unit,
    onDismissSttNotice: () -> Unit,
) {
    BackHandler { onCollapse() }

    val context = LocalContext.current
    val player = state.playerState
    val feed = player.activeFeed ?: return
    val accent = feed.category.visual().accent
    var showSleepPicker by remember { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.testTag("collapse_player_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_collapse_player),
                            tint = TextPrimary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        LiveStatusBadge(status = player.status)
                        MonoSpecPill(
                            text = if (player.corsAudioAvailable) "DSP ACTIVE" else "PASS-THROUGH",
                            color = if (player.corsAudioAvailable) SignalEmerald else SignalAmber,
                        )
                    }
                    IconButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${feed.name}\n${feed.streamUrl}")
                            }
                            context.startActivity(Intent.createChooser(share, "Share feed URL"))
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_feed),
                            tint = TextSecondary,
                        )
                    }
                }
            }

            // Channel Header & Visualizer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceDeck)
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CategoryBadge(feed.category)
                        MonoSpecPill(feed.technicalSpec, color = if (feed.isHls) SignalEmerald else TextSecondary)
                        Spacer(Modifier.weight(1f))
                        if (player.status == PlaybackStatus.LIVE) {
                            Text(
                                text = formatElapsed(player.elapsedSeconds),
                                style = MaterialTheme.typography.labelLarge,
                                color = SignalAmber,
                            )
                        }
                    }

                    Text(
                        text = feed.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = player.icyTitle.ifBlank { feed.locationLine },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    OscilloscopeWave(
                        status = player.status,
                        fftBins = player.fftBins,
                        primaryColor = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                    )

                    SignalBarsVisualizer(
                        status = player.status,
                        fftBins = player.fftBins,
                        barCount = 24,
                        accentColor = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    )

                    if (player.status == PlaybackStatus.ERROR && !player.errorMessage.isNullOrBlank()) {
                        Text(
                            text = player.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchCrimson,
                        )
                    }
                }
            }

            // Primary Transport Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onToggleFavorite(feed) }) {
                        Icon(
                            imageVector = if (feed.isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (feed.isFavorite) SignalAmber else TextSecondary,
                        )
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_prev_feed),
                            tint = TextPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (player.status == PlaybackStatus.ERROR) DispatchCrimson else RadarCyan),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(
                            onClick = if (player.status == PlaybackStatus.ERROR) onRetry else onTogglePlayPause,
                            modifier = Modifier.fillMaxSize().testTag("expanded_play_button"),
                        ) {
                            when (player.status) {
                                PlaybackStatus.BUFFERING -> CircularProgressIndicator(
                                    color = TextInverse,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                                PlaybackStatus.LIVE -> Icon(
                                    Icons.Filled.Pause,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = TextInverse,
                                    modifier = Modifier.size(30.dp),
                                )
                                PlaybackStatus.ERROR -> Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                                else -> Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = TextInverse,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_feed),
                            tint = TextPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    IconButton(onClick = onStop) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_stop),
                            tint = DispatchCrimson,
                        )
                    }
                }
            }

            // Scan & Sleep Timer quick strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleScan,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(
                            Icons.Filled.Radar,
                            contentDescription = null,
                            tint = if (player.isScanModeEnabled) SignalAmber else TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (player.isScanModeEnabled) "Scan ON" else "Auto-Scan",
                            color = if (player.isScanModeEnabled) SignalAmber else TextPrimary,
                        )
                    }
                    OutlinedButton(
                        onClick = { showSleepPicker = !showSleepPicker },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(
                            Icons.Filled.Timer,
                            contentDescription = null,
                            tint = if (player.sleepRemainingSeconds != null) SignalEmerald else TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = player.sleepRemainingSeconds?.let { formatElapsed(it) } ?: "Sleep",
                            color = if (player.sleepRemainingSeconds != null) SignalEmerald else TextPrimary,
                        )
                    }
                }
                if (showSleepPicker) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m", 90 to "90m").forEach { (mins, label) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onSetSleepTimer(mins)
                                    showSleepPicker = false
                                },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            // Web Audio DSP Console
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDeck)
                        .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                        Text("WEB AUDIO DSP CONSOLE", style = MaterialTheme.typography.labelLarge, color = RadarCyan)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Bandpass EQ (300Hz–3.4kHz)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Cuts hum, sirens, and high-frequency hiss", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = player.bandpassEnabled,
                            onCheckedChange = onToggleBandpass,
                            colors = SwitchDefaults.colors(checkedTrackColor = RadarCyan, checkedThumbColor = TextInverse),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AGC Voice Compressor", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Evens out weak field units and loud dispatch", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = player.compressorEnabled,
                            onCheckedChange = onToggleCompressor,
                            colors = SwitchDefaults.colors(checkedTrackColor = RadarCyan, checkedThumbColor = TextInverse),
                        )
                    }
                    Text(
                        text = "GAIN  ${(player.gain * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Slider(
                        value = player.gain,
                        onValueChange = onChangeGain,
                        valueRange = 0f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = RadarCyan, activeTrackColor = RadarCyan),
                    )
                    Text(
                        text = "AUTO-SQUELCH THRESHOLD  ${(player.squelchThreshold * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Slider(
                        value = player.squelchThreshold,
                        onValueChange = onChangeSquelch,
                        valueRange = 0.01f..0.35f,
                        colors = SliderDefaults.colors(thumbColor = SignalAmber, activeTrackColor = SignalAmber),
                    )
                }
            }

            // Short-Utterance Police Radio STT Console
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDeck)
                        .border(1.dp, SignalAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Mic, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                            Text("RADIO STT (ONNX / CLOUD)", style = MaterialTheme.typography.labelLarge, color = SignalAmber)
                        }
                        if (state.isTranscribing) {
                            CircularProgressIndicator(color = SignalAmber, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SttProvider.entries, key = { it.name }) { provider ->
                            val selected = provider == state.settings.sttProvider
                            val configured = provider.isConfigured(
                                customServerUrl = state.settings.customWhisperUrl,
                                localModelReady = state.whisperOnnxModelState.isReady,
                                parakeetModelReady = state.parakeetOnnxModelState.isReady,
                            )
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSttProvider(provider) },
                                label = {
                                    Text(
                                        text = if (configured) "${provider.shortBadge} • OK" else provider.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SignalAmberContainer,
                                    selectedLabelColor = SignalAmber,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("stt_chip_${provider.name.lowercase()}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onTriggerBurstCapture,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (player.isCapturingBurst) DispatchCrimson else SignalAmber,
                                contentColor = if (player.isCapturingBurst) TextPrimary else TextInverse,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("capture_burst_button"),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (player.isCapturingBurst) "Stop & Transcribe" else "Capture Burst (9s)")
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Auto", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(Modifier.size(4.dp))
                            Switch(
                                checked = state.settings.autoSquelchTranscribe,
                                onCheckedChange = onToggleAutoSquelch,
                                colors = SwitchDefaults.colors(checkedTrackColor = SignalAmber, checkedThumbColor = TextInverse),
                            )
                        }
                    }

                    val activeProvider = state.settings.sttProvider
                    if (!activeProvider.isConfigured(
                            customServerUrl = state.settings.customWhisperUrl,
                            localModelReady = state.whisperOnnxModelState.isReady,
                            parakeetModelReady = state.parakeetOnnxModelState.isReady,
                        )) {
                        Text(
                            text = if (activeProvider.isLocalOnnx) {
                                "Download ${activeProvider.label} from AI Model to transcribe live audio bursts on-device."
                            } else {
                                "Configure ${activeProvider.secretName} in AI Studio Secrets (or Settings URL for Custom Whisper) to transcribe live audio bursts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SignalAmber,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SignalAmberContainer)
                                .padding(10.dp),
                        )
                    }

                    if (state.sttNotice != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(DispatchCrimsonContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.sttNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onDismissSttNotice) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Recent Transcripts Feed
            if (state.transcripts.isNotEmpty()) {
                item {
                    Text(
                        text = "RECENT DISPATCH TRANSCRIPTS (${state.transcripts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                }
                items(state.transcripts.take(15), key = { it.id }) { seg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${timeFormatter.format(Date(seg.timestampMs))} · ${seg.model}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RadarCyan,
                            )
                            Text(
                                text = seg.feedName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = seg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                        if (seg.detectedCodes.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                seg.detectedCodes.forEach { code ->
                                    MonoSpecPill(code, color = SignalAmber)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
