package com.trillai.trillestradio.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.trillai.trillestradio.R
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.permissions.AppPermissions
import com.trillai.trillestradio.ui.components.MonoSpecPill
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.DispatchCrimson
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.RadarCyanContainer
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalAmberContainer
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.SurfaceDeck
import com.trillai.trillestradio.ui.theme.TextInverse
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: ScannerUiState,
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
    var geoJsonInput by remember { mutableStateOf(state.settings.customGeoJsonUrl) }
    var whisperUrlInput by remember { mutableStateOf(state.settings.customWhisperUrl) }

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
                    Text("Manual HLS integrations, map overlays, key-free STT & receiver", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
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
                SectionCard(title = "KEY-FREE TRANSCRIPTION") {
                    Text(
                        text = "Choose an on-device model or a key-free self-hosted Whisper endpoint. Hosted API-key vendors are not used.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    SttProvider.entries.forEach { provider ->
                        val configured = provider.isConfigured(
                            customServerUrl = state.settings.customWhisperUrl,
                            localModelReady = state.whisperOnnxModelState.isReady,
                            parakeetModelReady = state.parakeetOnnxModelState.isReady,
                        )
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
                        subtitle = "Hide offline HLS integrations (keeps saved feeds)",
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

            // Permissions & battery (runtime grants + system settings entry points)
            item {
                PermissionsSection()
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
                        text = "Transcription runs locally or through your own key-free server. No vendor API keys are required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SignalEmerald,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsSection() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-check grants whenever the screen resumes (e.g. returning from Settings).
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Read on every recomposition keyed by refreshTick + the granted state below.
    val notificationsGranted = remember(refreshTick) { AppPermissions.hasPostNotifications(context) }
    val locationGranted = remember(refreshTick) { AppPermissions.hasAnyLocation(context) }
    val batteryUnrestricted = remember(refreshTick) {
        AppPermissions.isIgnoringBatteryOptimizations(context)
    }

    var notificationsGrantedLive by remember { mutableStateOf(notificationsGranted) }
    var locationGrantedLive by remember { mutableStateOf(locationGranted) }
    LaunchedEffect(notificationsGranted) { notificationsGrantedLive = notificationsGranted }
    LaunchedEffect(locationGranted) { locationGrantedLive = locationGranted }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsGrantedLive = granted || AppPermissions.hasPostNotifications(context) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        locationGrantedLive = results.values.any { it } || AppPermissions.hasAnyLocation(context)
    }

    SectionCard(title = stringResource(R.string.perm_section_title)) {
        PermissionRow(
            title = stringResource(R.string.perm_notifications_title),
            body = stringResource(R.string.perm_notifications_body),
            granted = notificationsGrantedLive,
            grantedLabel = stringResource(R.string.perm_granted),
            notGrantedLabel = stringResource(R.string.perm_not_granted),
            actionLabel = stringResource(R.string.perm_allow),
            settingsLabel = stringResource(R.string.perm_open_settings),
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    AppPermissions.openNotificationSettings(context)
                }
            },
            onOpenSettings = { AppPermissions.openNotificationSettings(context) },
            testTagPrefix = "settings_perm_notifications",
        )

        PermissionRow(
            title = stringResource(R.string.perm_location_title),
            body = stringResource(R.string.perm_location_body),
            granted = locationGrantedLive,
            grantedLabel = stringResource(R.string.perm_granted),
            notGrantedLabel = stringResource(R.string.perm_not_granted),
            actionLabel = stringResource(R.string.perm_allow),
            settingsLabel = stringResource(R.string.perm_open_settings),
            onAction = {
                locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            onOpenSettings = { AppPermissions.openAppSettings(context) },
            testTagPrefix = "settings_perm_location",
        )

        PermissionRow(
            title = stringResource(R.string.perm_battery_title),
            body = stringResource(R.string.perm_battery_body),
            granted = batteryUnrestricted,
            grantedLabel = stringResource(R.string.perm_unrestricted),
            notGrantedLabel = stringResource(R.string.perm_optimized),
            actionLabel = stringResource(R.string.perm_allow_unrestricted_battery),
            settingsLabel = null,
            onAction = { AppPermissions.requestIgnoreBatteryOptimizations(context) },
            onOpenSettings = null,
            testTagPrefix = "settings_perm_battery",
        )

        Text(
            text = stringResource(R.string.perm_microphone_note),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    body: String,
    granted: Boolean,
    grantedLabel: String,
    notGrantedLabel: String,
    actionLabel: String,
    settingsLabel: String?,
    onAction: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    testTagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            MonoSpecPill(
                text = if (granted) grantedLabel else notGrantedLabel,
                color = if (granted) SignalEmerald else SignalAmber,
            )
        }
        Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (!granted) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_action"),
                ) {
                    Text(actionLabel)
                }
                if (settingsLabel != null && onOpenSettings != null) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_settings"),
                    ) {
                        Text(settingsLabel, color = TextPrimary)
                    }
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
