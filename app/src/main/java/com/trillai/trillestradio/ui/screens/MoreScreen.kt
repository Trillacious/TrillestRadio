package com.trillai.trillestradio.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.AlertTone
import com.trillai.trillestradio.data.model.CodeGroup
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.data.model.TranscriptCastState
import com.trillai.trillestradio.data.model.TriggerRule
import com.trillai.trillestradio.stt.OnnxModelState
import com.trillai.trillestradio.stt.OnnxModelStatus
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalAmberContainer
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextMuted
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@Composable
fun MoreScreen(
    state: ScannerUiState,
    initialSection: Int = 0,
    onAddTriggerRule: (String) -> Unit,
    onToggleTriggerRule: (TriggerRule) -> Unit,
    onDeleteTriggerRule: (String) -> Unit,
    onSetAlertIntensity: (AlertIntensity) -> Unit,
    onSetAlertTone: (AlertTone) -> Unit,
    onToggleAutoClip: (Boolean) -> Unit,
    onToggleAutoPin: (Boolean) -> Unit,
    onClearAutoPins: () -> Unit,
    onTestAlert: () -> Unit,
    onDownloadOrRetryModel: (SttProvider) -> Unit,
    onDeleteModel: (SttProvider) -> Unit,
    onCodeSearchChange: (String) -> Unit,
    onSelectCodeGroup: (CodeGroup) -> Unit,
    onSaveCustomGeoJsonUrl: (String) -> Unit,
    onSelectSttProvider: (SttProvider) -> Unit,
    onSaveCustomWhisperUrl: (String) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleShowOnlineOnly: (Boolean) -> Unit,
    onSetScanInterval: (Int) -> Unit,
    onClearCache: () -> Unit,
    onClearTranscripts: () -> Unit,
    onToggleTranscriptCast: () -> Unit,
    onOpenSpeed: () -> Unit,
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
            val tabs = listOf("Triggers", "AI Model", "10-Codes", "Settings", "Cast", "Guide")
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
                onSetTone = onSetAlertTone,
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
            4 -> CastPanel(
                state = state.castState,
                onToggle = onToggleTranscriptCast,
                modifier = Modifier.weight(1f),
            )
            3 -> SettingsScreen(
                state = state,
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
            5 -> GuidePanel(onOpenSpeed = onOpenSpeed, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun GuidePanel(
    onOpenSpeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
    ) {
        item {
            Surface(color = SurfaceDeck, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TRILL PRODUCTIONS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SignalAmber)
                    Text("Trill Neighborhood Informer", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text(
                        text = "Version ${com.trillai.trillestradio.BuildConfig.VERSION_NAME} (${com.trillai.trillestradio.BuildConfig.VERSION_CODE}) · Official production branding",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
        item {
            Surface(color = SurfaceDeck, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quick start", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("1. Finish the truck animation and accept the terms to enter the receiver.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("2. Open Channels to tune the Cleveland feed or add your own HLS integration.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("3. Open Speed and allow location for live speed, direction, and the faint map.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("4. Use More → Cast only when you want transcripts available on your LAN.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = onOpenSpeed,
                        colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text("Open Speed HUD") }
                }
            }
        }
        item {
            Surface(color = SurfaceDeck, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Touch & gestures", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Speed HUD: tap the dial to switch MPH/KM/H; double-tap to follow your location; swipe vertically to show or hide details.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Intro: tap a 3D scene or use Next. Skip intro only skips branding—the truck and terms gate still apply.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Map: long-press to place a pin; use the layer chips to show feeds, alerts, radar, and saved pins.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
        item {
            Surface(color = SurfaceDeck, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy & safe use", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Transcription uses the selected on-device model by default. LAN casting is off until you enable it and anyone on that LAN can read the current transcripts.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("This is not an emergency dispatch service. Follow local laws and the terms of any stream you add.", style = MaterialTheme.typography.bodySmall, color = SignalAmber)
                    Text("The separate website folder is a static browser companion for playback, HUD, and this guide. It does not silently enable hosted transcription.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun CastPanel(
    state: TranscriptCastState,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "LAN transcription cast",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
        )
        Surface(
            color = SurfaceDeck,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (state.isRunning) "Casting is on" else "Casting is off",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.isRunning) SignalEmerald else TextPrimary,
                )
                if (state.isRunning && state.url.isBlank()) {
                    Text(
                        text = "Server bound on port ${state.port}; no LAN URL is available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (state.url.isNotBlank()) {
                    Text(
                        text = state.url,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = RadarCyan,
                    )
                    Text(
                        text = "On another device connected to the same Wi-Fi, open this address. The browser page uses relative requests and works without a cloud service.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                state.error?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = DispatchCrimson)
                }
                Text(
                    text = "Anyone who can reach this LAN address can read the current transcripts. Stop casting when you are finished.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalAmber,
                )
                Button(
                    onClick = onToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) DispatchCrimson else RadarCyan,
                        contentColor = TextInverse,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Text(if (state.isRunning) "Stop casting" else "Start casting on this LAN")
                }
            }
        }
        Text(
            text = "The browser page includes transcription-first cards, expandable details, full-screen mode, a windowed layout, and adjustable large text.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}

@Composable
private fun TriggersPanel(
    state: ScannerUiState,
    onAddRule: (String) -> Unit,
    onToggleRule: (TriggerRule) -> Unit,
    onDeleteRule: (String) -> Unit,
    onSetIntensity: (AlertIntensity) -> Unit,
    onSetTone: (AlertTone) -> Unit,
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
                    Text("Alert tone", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AlertTone.entries) { tone ->
                            FilterChip(
                                selected = state.settings.alertTone == tone,
                                onClick = { onSetTone(tone) },
                                label = { Text(tone.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ObsidianBg,
                                    selectedContainerColor = RadarCyanContainer,
                                    selectedLabelColor = RadarCyan,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("alert_tone_${tone.name.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        text = state.settings.alertTone.description,
                        style = MaterialTheme.typography.labelSmall,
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
    onDownloadOrRetry: (SttProvider) -> Unit,
    onDeleteModel: (SttProvider) -> Unit,
    onSelectProvider: (SttProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            LocalOnnxModelCard(
                provider = SttProvider.LOCAL_ONNX_WHISPER_BASE,
                model = state.whisperOnnxModelState,
                isActive = state.settings.sttProvider == SttProvider.LOCAL_ONNX_WHISPER_BASE,
                onDownloadOrRetry = onDownloadOrRetry,
                onDeleteModel = onDeleteModel,
                onSelectProvider = onSelectProvider,
            )
        }
        item {
            LocalOnnxModelCard(
                provider = SttProvider.LOCAL_ONNX_PARAKEET_TDT_V3_Q4,
                model = state.parakeetOnnxModelState,
                isActive = state.settings.sttProvider == SttProvider.LOCAL_ONNX_PARAKEET_TDT_V3_Q4,
                onDownloadOrRetry = onDownloadOrRetry,
                onDeleteModel = onDeleteModel,
                onSelectProvider = onSelectProvider,
            )
        }
    }
}

@Composable
private fun LocalOnnxModelCard(
    provider: SttProvider,
    model: OnnxModelState,
    isActive: Boolean,
    onDownloadOrRetry: (SttProvider) -> Unit,
    onDeleteModel: (SttProvider) -> Unit,
    onSelectProvider: (SttProvider) -> Unit,
) {
    val description = when (provider) {
        SttProvider.LOCAL_ONNX_PARAKEET_TDT_V3_Q4 ->
            "FastConformer transducer using the requested fyychs 4-bit MatMulNBits encoder (~650 MB), with separate INT8 decoder and joiner files."
        else ->
            "Runs entirely on-device using Sherpa-ONNX (INT8 quantized). Tuned with a police-radio 10-code/abbreviation post-processor. Completely free with zero API keys."
    }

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
            Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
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
                    onClick = { onDownloadOrRetry(provider) },
                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (model.isReady) "Verify / Reload" else "Download Model")
                }
                if (model.downloadedBytes > 0L || model.isReady) {
                    OutlinedButton(
                        onClick = { onDeleteModel(provider) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Delete", color = DispatchCrimson)
                    }
                }
            }
            Button(
                onClick = { onSelectProvider(provider) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RadarCyanContainer,
                    contentColor = RadarCyan,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(if (isActive) "Active Transcription Engine" else "Use ${provider.shortBadge}")
            }
        }
    }
}
