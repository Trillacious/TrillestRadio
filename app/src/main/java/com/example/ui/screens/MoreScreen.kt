package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertIntensity
import com.example.data.model.CodeGroup
import com.example.data.model.SttProvider
import com.example.data.model.TriggerRule
import com.example.stt.OnnxModelStatus
import com.example.ui.state.ScannerUiState
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DispatchCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.RadarCyanContainer
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SurfaceDeck
import com.example.ui.theme.TextInverse
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MoreScreen(
    state: ScannerUiState,
    initialSection: Int = 0,
    onAddTriggerRule: (String) -> Unit,
    onToggleTriggerRule: (TriggerRule) -> Unit,
    onDeleteTriggerRule: (String) -> Unit,
    onSetAlertIntensity: (AlertIntensity) -> Unit,
    onToggleAutoClip: (Boolean) -> Unit,
    onToggleAutoPin: (Boolean) -> Unit,
    onClearAutoPins: () -> Unit,
    onTestAlert: () -> Unit,
    onDownloadOrRetryModel: () -> Unit,
    onDeleteModel: () -> Unit,
    onCodeSearchChange: (String) -> Unit,
    onSelectCodeGroup: (CodeGroup) -> Unit,
    onSavePrimaryHlsUrl: (String) -> Unit,
    onSaveCustomGeoJsonUrl: (String) -> Unit,
    onSelectSttProvider: (SttProvider) -> Unit,
    onSaveCustomWhisperUrl: (String) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleShowOnlineOnly: (Boolean) -> Unit,
    onSetScanInterval: (Int) -> Unit,
    onClearCache: () -> Unit,
    onClearTranscripts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable(initialSection) { mutableIntStateOf(initialSection) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tabs = listOf("Triggers", "AI Model", "10-Codes", "Settings")
            items(tabs.size) { index ->
                FilterChip(
                    selected = section == index,
                    onClick = { section = index },
                    label = { Text(tabs[index], style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceDeck,
                        selectedContainerColor = RadarCyanContainer,
                        selectedLabelColor = RadarCyan,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("more_section_${tabs[index].lowercase()}"),
                )
            }
        }

        when (section) {
            0 -> TriggersPanel(
                state = state,
                onAddRule = onAddTriggerRule,
                onToggleRule = onToggleTriggerRule,
                onDeleteRule = onDeleteTriggerRule,
                onSetIntensity = onSetAlertIntensity,
                onToggleAutoClip = onToggleAutoClip,
                onToggleAutoPin = onToggleAutoPin,
                onClearAutoPins = onClearAutoPins,
                onTestAlert = onTestAlert,
                modifier = Modifier.weight(1f),
            )
            1 -> OnnxModelPanel(
                state = state,
                onDownloadOrRetry = onDownloadOrRetryModel,
                onDeleteModel = onDeleteModel,
                onSelectProvider = onSelectSttProvider,
                modifier = Modifier.weight(1f),
            )
            2 -> CodesScreen(
                state = state,
                onSearchChange = onCodeSearchChange,
                onSelectGroup = onSelectCodeGroup,
                modifier = Modifier.weight(1f),
            )
            else -> SettingsScreen(
                state = state,
                onSavePrimaryHlsUrl = onSavePrimaryHlsUrl,
                onSaveCustomGeoJsonUrl = onSaveCustomGeoJsonUrl,
                onSelectSttProvider = onSelectSttProvider,
                onSaveCustomWhisperUrl = onSaveCustomWhisperUrl,
                onToggleAutoReconnect = onToggleAutoReconnect,
                onToggleShowOnlineOnly = onToggleShowOnlineOnly,
                onSetScanInterval = onSetScanInterval,
                onClearCache = onClearCache,
                onClearTranscripts = onClearTranscripts,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TriggersPanel(
    state: ScannerUiState,
    onAddRule: (String) -> Unit,
    onToggleRule: (TriggerRule) -> Unit,
    onDeleteRule: (String) -> Unit,
    onSetIntensity: (AlertIntensity) -> Unit,
    onToggleAutoClip: (Boolean) -> Unit,
    onToggleAutoPin: (Boolean) -> Unit,
    onClearAutoPins: () -> Unit,
    onTestAlert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftPhrase by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            Surface(
                color = SurfaceDeck,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Alert Intensity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AlertIntensity.entries.forEach { level ->
                            val selected = state.settings.alertIntensity == level
                            FilterChip(
                                selected = selected,
                                onClick = { onSetIntensity(level) },
                                label = { Text(level.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ObsidianBg,
                                    selectedContainerColor = if (level == AlertIntensity.HIGH) DispatchCrimson.copy(alpha = 0.25f) else SignalAmberContainer,
                                    selectedLabelColor = if (level == AlertIntensity.HIGH) DispatchCrimson else SignalAmber,
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("intensity_${level.name.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        text = state.settings.alertIntensity.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-clip audio on hit", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Prepends 9s pre-trigger audio + live tail on Medium/High alerts", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = state.settings.autoClipOnTrigger,
                            onCheckedChange = onToggleAutoClip,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-pin locations from transcripts", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Local Bradley County index + bounded OSM fallback", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = state.settings.autoPinLocations,
                            onCheckedChange = onToggleAutoPin,
                            modifier = Modifier.testTag("toggle_auto_pin_switch"),
                        )
                    }
                    val autoPinCount = state.customMarkers.count { it.isAutoPinned }
                    if (autoPinCount > 0) {
                        OutlinedButton(
                            onClick = onClearAutoPins,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clear_auto_pins_btn"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Clear Auto-Pins ($autoPinCount)", color = TextSecondary)
                        }
                    }
                    OutlinedButton(
                        onClick = onTestAlert,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("test_trigger_alert_btn"),
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Test ${state.settings.alertIntensity.label} Alert", color = SignalAmber)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draftPhrase,
                    onValueChange = { draftPhrase = it },
                    label = { Text("Add trigger phrase or 10-code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trigger_phrase_input"),
                )
                Button(
                    onClick = {
                        if (draftPhrase.trim().length >= 2) {
                            onAddRule(draftPhrase)
                            draftPhrase = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                    modifier = Modifier.heightIn(min = 52.dp).testTag("add_trigger_btn"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add trigger")
                }
            }
        }

        items(state.triggerRules, key = { it.id }) { rule ->
            Surface(
                color = SurfaceDeck,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderHairline, RoundedCornerShape(12.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rule.phrase.uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (rule.isEnabled) TextPrimary else TextMuted,
                        )
                        Text(
                            text = "${rule.hitCount} hit(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rule.hitCount > 0) SignalAmber else TextMuted,
                        )
                    }
                    Switch(
                        checked = rule.isEnabled,
                        onCheckedChange = { onToggleRule(rule) },
                    )
                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete trigger", tint = DispatchCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnnxModelPanel(
    state: ScannerUiState,
    onDownloadOrRetry: () -> Unit,
    onDeleteModel: () -> Unit,
    onSelectProvider: (SttProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    val model = state.onnxModelState
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            Surface(
                color = SurfaceDeck,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (model.isReady) SignalEmerald.copy(alpha = 0.6f) else BorderHairline,
                        RoundedCornerShape(16.dp),
                    ),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(model.modelName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Runs entirely on-device using Sherpa-ONNX (INT8 quantized). Tuned with a police-radio 10-code/abbreviation post-processor. Completely free with zero API keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "Status: ${model.status.name} · ${model.sizeMbLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = when (model.status) {
                            OnnxModelStatus.READY -> SignalEmerald
                            OnnxModelStatus.ERROR -> DispatchCrimson
                            else -> SignalAmber
                        },
                    )
                    if (model.status == OnnxModelStatus.DOWNLOADING) {
                        LinearProgressIndicator(
                            progress = { model.progressFraction },
                            color = SignalAmber,
                            trackColor = BorderHairline,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        )
                    }
                    model.errorMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = DispatchCrimson)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onDownloadOrRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (model.isReady) "Verify / Reload" else "Download Model")
                        }
                        if (model.downloadedBytes > 0L || model.isReady) {
                            OutlinedButton(
                                onClick = onDeleteModel,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Delete", color = DispatchCrimson)
                            }
                        }
                    }
                    Button(
                        onClick = { onSelectProvider(SttProvider.LOCAL_ONNX_WHISPER_BASE) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RadarCyanContainer,
                            contentColor = RadarCyan,
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            if (state.settings.sttProvider.isLocalOnnx) "Active Transcription Engine"
                            else "Switch Active Engine to Local Whisper",
                        )
                    }
                }
            }
        }
    }
}
