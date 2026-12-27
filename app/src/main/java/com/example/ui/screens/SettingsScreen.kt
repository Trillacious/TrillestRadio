package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SttProvider
import com.example.ui.components.MonoSpecPill
import com.example.ui.state.ScannerUiState
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DispatchCrimson
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.RadarCyanContainer
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SurfaceDeck
import com.example.ui.theme.TextInverse
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: ScannerUiState,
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
    var hlsUrlInput by remember { mutableStateOf(state.settings.primaryHlsServerUrl) }
    var geoJsonInput by remember { mutableStateOf(state.settings.customGeoJsonUrl) }
    var whisperUrlInput by remember { mutableStateOf(state.settings.customWhisperUrl) }

    LaunchedEffect(state.settings.primaryHlsServerUrl) {
        if (hlsUrlInput.isEmpty() && state.settings.primaryHlsServerUrl.isNotEmpty()) {
            hlsUrlInput = state.settings.primaryHlsServerUrl
        }
    }
    LaunchedEffect(state.settings.customGeoJsonUrl) {
        if (geoJsonInput.isEmpty() && state.settings.customGeoJsonUrl.isNotEmpty()) {
            geoJsonInput = state.settings.customGeoJsonUrl
        }
    }
    LaunchedEffect(state.settings.customWhisperUrl) {
        if (whisperUrlInput.isEmpty() && state.settings.customWhisperUrl.isNotEmpty()) {
            whisperUrlInput = state.settings.customWhisperUrl
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("HLS Server, Map Incidents, STT Vendors & Receiver", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            // Primary Self-Hosted HLS Server
            item {
                SectionCard(title = "PRIMARY SELF-HOSTED HLS SERVER") {
                    Text(
                        text = "Enter a direct .m3u8 playlist URL or a JSON feed manifest URL. Radio Browser acts as automatic backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = hlsUrlInput,
                        onValueChange = { hlsUrlInput = it },
                        label = { Text("HLS Server or Manifest URL") },
                        placeholder = { Text("https://scanner.yourdomain.com/feeds.json") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_hls_url_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSavePrimaryHlsUrl(hlsUrlInput.trim()) },
                            colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("settings_save_hls_button"),
                        ) {
                            Text("Save & Sync")
                        }
                        if (hlsUrlInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    hlsUrlInput = ""
                                    onSavePrimaryHlsUrl("")
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Clear", color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Custom Incident GeoJSON Overlay
            item {
                SectionCard(title = "CUSTOM INCIDENT GEOJSON LAYER") {
                    Text(
                        text = "Overlay any public CAD, 911, or wildfire GeoJSON FeatureCollection alongside live NWS active alerts on the Map tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = geoJsonInput,
                        onValueChange = { geoJsonInput = it },
                        label = { Text("GeoJSON Incidents URL") },
                        placeholder = { Text("https://example.org/incidents.geojson") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_geojson_input"),
                    )
                    Button(
                        onClick = { onSaveCustomGeoJsonUrl(geoJsonInput.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = TextInverse),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("settings_save_geojson_button"),
                    ) {
                        Text("Apply Map Overlay")
                    }
                }
            }

            // STT Models & Secret Status
            item {
                SectionCard(title = "SHORT-RESPONSE STT ENGINE") {
                    Text(
                        text = "Vendor API keys are managed securely in the AI Studio Secrets panel (DEEPGRAM_API_KEY, GROQ_API_KEY, OPENAI_API_KEY).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    SttProvider.entries.forEach { provider ->
                        val configured = provider.isConfigured(state.settings.customWhisperUrl)
                        val selected = provider == state.settings.sttProvider
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) SignalAmberContainer else SurfaceDeck)
                                .border(
                                    1.dp,
                                    if (selected) SignalAmber else BorderHairline,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(provider.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                MonoSpecPill(
                                    text = if (configured) "READY" else provider.secretName,
                                    color = if (configured) SignalEmerald else DispatchCrimson,
                                )
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectSttProvider(provider) },
                                    label = { Text(if (selected) "Active" else "Select", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RadarCyanContainer,
                                        selectedLabelColor = RadarCyan,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = whisperUrlInput,
                        onValueChange = { whisperUrlInput = it },
                        label = { Text("Custom Whisper Server URL (Optional)") },
                        placeholder = { Text("http://your-host:8000/v1/audio/transcriptions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = { onSaveCustomWhisperUrl(whisperUrlInput.trim()) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Save Custom Whisper URL", color = TextPrimary)
                    }
                }
            }

            // Receiver & Scan Preferences
            item {
                SectionCard(title = "RECEIVER CONTROLS") {
                    ToggleRow(
                        title = "Auto-reconnect dropped streams",
                        subtitle = "Retries live HLS/HTTP broadcasts up to 2 times",
                        checked = state.settings.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect,
                    )
                    ToggleRow(
                        title = "Online-verified feeds only",
                        subtitle = "Hide offline directory channels (keeps saved/custom)",
                        checked = state.settings.showOnlineOnly,
                        onCheckedChange = onToggleShowOnlineOnly,
                    )
                    Text("AUTO-SCAN DWELL INTERVAL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8, 12, 20, 30).forEach { sec ->
                            FilterChip(
                                selected = state.settings.scanIntervalSeconds == sec,
                                onClick = { onSetScanInterval(sec) },
                                label = { Text("${sec}s") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            // Maintenance
            item {
                SectionCard(title = "STORAGE & DATA") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onClearCache,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("Clear Feed Cache", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onClearTranscripts,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("Clear Transcripts", color = DispatchCrimson)
                        }
                    }
                }
            }

            // Unofficial / Community Disclosure
            item {
                SectionCard(title = stringResource(R.string.disclaimer_title).uppercase()) {
                    Text(
                        text = stringResource(R.string.disclaimer_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "Prototype Security Notice: External STT keys injected via BuildConfig can be extracted from decompiled APKs. Do not share built APKs publicly when keys are populated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SignalAmber,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDeck)
            .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = RadarCyan)
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = RadarCyan, checkedThumbColor = TextInverse),
        )
    }
}
