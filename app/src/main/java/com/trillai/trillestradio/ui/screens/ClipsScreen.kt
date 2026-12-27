package com.trillai.trillestradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.RadioRecording
import com.trillai.trillestradio.data.model.TriggerAlertEvent
import com.trillai.trillestradio.ui.components.MonoSpecPill
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.DispatchCrimsonContainer
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.SurfaceElevated
import com.trillai.trillestradio.ui.theme.TextMuted
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClipsScreen(
    state: ScannerUiState,
    onTogglePlayRecording: (RadioRecording) -> Unit,
    onSeekRecording: (Int) -> Unit,
    onShareRecording: (RadioRecording) -> Unit,
    onRenameRecording: (String, String) -> Unit,
    onDeleteRecording: (RadioRecording) -> Unit,
    onClearAlerts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var renameTarget by remember { mutableStateOf<RadioRecording?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Clips & Alert Log",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = segment == 0,
                onClick = { segment = 0 },
                label = { Text("Recordings (${state.recordings.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SurfaceDeck,
                    selectedContainerColor = RadarCyanContainer,
                    selectedLabelColor = RadarCyan,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("clips_tab_recordings"),
            )
            FilterChip(
                selected = segment == 1,
                onClick = { segment = 1 },
                label = { Text("Alert Log (${state.triggerAlerts.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SurfaceDeck,
                    selectedContainerColor = DispatchCrimsonContainer,
                    selectedLabelColor = DispatchCrimson,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("clips_tab_alerts"),
            )
        }

        if (segment == 0) {
            if (state.recordings.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No WAV recordings yet.\nTap REC or Clip 14s on the Console, or let trigger alerts auto-clip.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(state.recordings, key = { it.id }) { rec ->
                        val isActive = state.recordingPlayback.activeRecordingId == rec.id
                        val isPlaying = isActive && state.recordingPlayback.isPlaying
                        RecordingCard(
                            recording = rec,
                            isActive = isActive,
                            isPlaying = isPlaying,
                            positionMs = if (isActive) state.recordingPlayback.positionMs else 0,
                            durationMs = if (isActive && state.recordingPlayback.durationMs > 0) {
                                state.recordingPlayback.durationMs
                            } else {
                                rec.durationMs.toInt().coerceAtLeast(1)
                            },
                            onTogglePlay = { onTogglePlayRecording(rec) },
                            onSeek = onSeekRecording,
                            onShare = { onShareRecording(rec) },
                            onRenameClick = { renameTarget = rec },
                            onDelete = { onDeleteRecording(rec) },
                        )
                    }
                }
            }
        } else {
            if (state.triggerAlerts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onClearAlerts, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Clear Alert Log", color = TextSecondary)
                    }
                }
            }

            if (state.triggerAlerts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No trigger-word alerts logged yet.\nConfigure monitored phrases in More → Triggers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(state.triggerAlerts, key = { it.id }) { alert ->
                        AlertEventCard(alert)
                    }
                }
            }
        }
    }

    renameTarget?.let { rec ->
        var text by remember(rec.id) { mutableStateOf(rec.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = SurfaceElevated,
            title = { Text("Rename Recording", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameRecording(rec.id, text)
                        renameTarget = null
                    },
                ) { Text("Save", color = RadarCyan) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }
}

@Composable
private fun RecordingCard(
    recording: RadioRecording,
    isActive: Boolean,
    isPlaying: Boolean,
    positionMs: Int,
    durationMs: Int,
    onTogglePlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onShare: () -> Unit,
    onRenameClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateStr = SimpleDateFormat("MMM d · HH:mm", Locale.US).format(Date(recording.createdAtMs))
    val kb = recording.fileSizeBytes / 1024L

    Surface(
        color = SurfaceDeck,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (recording.triggerPhrase != null) DispatchCrimson.copy(alpha = 0.6f)
                else if (isActive) RadarCyan.copy(alpha = 0.6f)
                else BorderHairline,
                RoundedCornerShape(14.dp),
            ),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(48.dp)
                        .background(RadarCyanContainer, RoundedCornerShape(12.dp)),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play recording",
                        tint = RadarCyan,
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = recording.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${recording.feedName} · $dateStr · ${durationMs / 1000}s · ${kb} KB",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        recording.triggerPhrase?.let {
                            MonoSpecPill("TRIGGER: ${it.uppercase()}", color = DispatchCrimson)
                        }
                        if (recording.preRollSeconds > 0) {
                            MonoSpecPill("PRE ${recording.preRollSeconds}s", color = SignalAmber)
                        }
                    }
                }
            }

            if (recording.breakdownSummary.isNotBlank()) {
                Text(
                    text = recording.breakdownSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = RadarCyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (recording.transcriptText.isNotBlank()) {
                Text(
                    text = recording.transcriptText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isActive) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                    colors = SliderDefaults.colors(thumbColor = RadarCyan, activeTrackColor = RadarCyan),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onRenameClick) {
                    Icon(Icons.Filled.Edit, contentDescription = "Rename", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Share WAV", tint = RadarCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete recording", tint = DispatchCrimson, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AlertEventCard(alert: TriggerAlertEvent) {
    val accent = when (alert.intensity) {
        AlertIntensity.HIGH -> DispatchCrimson
        AlertIntensity.MEDIUM -> SignalAmber
        AlertIntensity.LOW -> RadarCyan
    }
    val timeStr = SimpleDateFormat("MMM d · HH:mm:ss", Locale.US).format(Date(alert.timestampMs))

    Surface(
        color = SurfaceDeck,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoSpecPill(alert.phrase.uppercase(), color = accent)
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = TextMuted,
                    )
                }
                Text(
                    text = alert.feedName,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                )
                Text(
                    text = alert.transcriptExcerpt,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}
