package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AddCustomFeedDialog
import com.example.ui.components.EditAgencyStreamDialog
import com.example.ui.components.MiniTunerBar
import com.example.ui.components.TriggerAlertBanner
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.ClipsScreen
import com.example.ui.screens.IncidentMapScreen
import com.example.ui.screens.LiveConsoleScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.ReceiverDeckOverlay
import com.example.ui.state.ScannerTab
import com.example.ui.state.ScannerViewModel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PoliceScannerTheme
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.RadarCyanContainer
import com.example.ui.theme.SurfaceDeck
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {

    private val viewModel: ScannerViewModel by viewModels {
        val container = (application as PoliceScannerApp).container
        ScannerViewModel.Factory(
            repository = container.repository,
            preferences = container.preferences,
            audioController = container.audioController,
            sttClient = container.sttClient,
            onnxModelManager = container.onnxModelManager,
            localWhisperEngine = container.localWhisperEngine,
            audioRecorder = container.audioRecorder,
            recordingPlayer = container.recordingPlayer,
            triggerAlertEngine = container.triggerAlertEngine,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(SurfaceDeck.toArgb()),
        )

        setContent {
            PoliceScannerTheme {
                PoliceScannerRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun PoliceScannerRoot(viewModel: ScannerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var moreInitialSection by remember { mutableIntStateOf(0) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Audio playback & in-app alerts run regardless */ }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    fun requestNotifAndTune(feed: com.example.data.model.ScannerFeed) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        viewModel.tuneFeed(feed)
    }

    if (state.currentTab != ScannerTab.CONSOLE && !state.isPlayerExpanded) {
        BackHandler {
            viewModel.selectTab(ScannerTab.CONSOLE)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SurfaceElevated,
                        contentColor = TextPrimary,
                    )
                }
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = state.currentTab != ScannerTab.CONSOLE &&
                            state.playerState.activeFeed != null &&
                            !state.isPlayerExpanded,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        MiniTunerBar(
                            playerState = state.playerState,
                            onExpand = { viewModel.setPlayerExpanded(true) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onRetry = viewModel::retryStream,
                            onNext = viewModel::tuneNext,
                        )
                    }

                    NavigationBar(
                        containerColor = SurfaceDeck,
                        contentColor = TextPrimary,
                    ) {
                        val navItems = listOf(
                            NavEntry(ScannerTab.CONSOLE, stringResource(R.string.nav_console), Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
                            NavEntry(ScannerTab.CHANNELS, stringResource(R.string.nav_channels), Icons.Filled.Radio, Icons.Outlined.Radio),
                            NavEntry(ScannerTab.MAP, stringResource(R.string.nav_map), Icons.Filled.Map, Icons.Outlined.Map),
                            NavEntry(ScannerTab.CLIPS, stringResource(R.string.nav_clips), Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
                            NavEntry(ScannerTab.MORE, stringResource(R.string.nav_more), Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
                        )

                        navItems.forEach { entry ->
                            val selected = state.currentTab == entry.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(entry.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = entry.label,
                                    )
                                },
                                label = { Text(entry.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RadarCyan,
                                    selectedTextColor = RadarCyan,
                                    indicatorColor = RadarCyanContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag("nav_tab_${entry.tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color.Transparent),
            ) {
                when (state.currentTab) {
                    ScannerTab.CONSOLE -> LiveConsoleScreen(
                        state = state,
                        onTuneFeed = ::requestNotifAndTune,
                        onOpenDeck = { viewModel.setPlayerExpanded(true) },
                        onOpenChannels = { viewModel.selectTab(ScannerTab.CHANNELS) },
                        onOpenTriggers = {
                            moreInitialSection = 0
                            viewModel.selectTab(ScannerTab.MORE)
                        },
                        onToggleRecording = viewModel::toggleRecording,
                        onSaveLastClip = viewModel::saveLastClip,
                        onCaptureTranscribe = viewModel::triggerBurstCapture,
                        onToggleAutoSquelch = viewModel::setAutoSquelchTranscribe,
                        onRetryModelDownload = { viewModel.ensureLocalOnnxModel(false) },
                        onCancelModelDownload = viewModel::cancelModelDownload,
                        onDismissSttNotice = viewModel::dismissSttNotice,
                        onClearTranscripts = viewModel::clearTranscripts,
                        onJumpToMarker = viewModel::focusMarkerOnMap,
                    )

                    ScannerTab.CHANNELS -> ChannelsScreen(
                        state = state,
                        onSelectCategory = viewModel::selectCategory,
                        onSearchChange = viewModel::updateSearchQuery,
                        onRefresh = { viewModel.refreshFeeds() },
                        onTuneFeed = ::requestNotifAndTune,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onEditAgencyUrl = viewModel::openEditAgencyUrl,
                        onDeleteCustom = viewModel::deleteCustomFeed,
                        onOpenAddCustom = { viewModel.setShowAddCustomDialog(true) },
                        onOpenPlayer = { viewModel.setPlayerExpanded(true) },
                        onToggleScan = viewModel::toggleScanMode,
                        onOpenMap = { viewModel.selectTab(ScannerTab.MAP) },
                    )

                    ScannerTab.MAP -> IncidentMapScreen(
                        state = state,
                        onRefreshIncidents = viewModel::refreshMapIncidents,
                        onToggleFeedsLayer = viewModel::toggleFeedsLayer,
                        onToggleNwsLayer = viewModel::toggleNwsLayer,
                        onToggleCustomLayer = viewModel::toggleCustomLayer,
                        onToggleUserMarkersLayer = viewModel::toggleUserMarkersLayer,
                        onToggleDropMarkerMode = viewModel::toggleDropMarkerMode,
                        onStartAddMarkerAt = viewModel::startAddMarkerAt,
                        onStartEditMarker = viewModel::startEditMarker,
                        onDismissMarkerComposer = viewModel::dismissMarkerComposer,
                        onSaveCustomMarker = viewModel::saveCustomMarker,
                        onDeleteCustomMarker = viewModel::deleteCustomMarker,
                        onSelectMarker = viewModel::selectMarker,
                        onSelectIncident = viewModel::selectIncident,
                        onSelectFeed = viewModel::selectMapFeed,
                        onTuneFeed = ::requestNotifAndTune,
                        onEditAgencyUrl = viewModel::openEditAgencyUrl,
                        onFocusBradleyCounty = viewModel::focusBradleyCounty,
                        onClearCameraFocus = viewModel::clearCameraFocus,
                        onToggleAutoPin = viewModel::toggleAutoPinLocations,
                        onToggleRadarLayer = viewModel::toggleRadarLayer,
                        onToggleRadarPlay = viewModel::toggleRadarPlay,
                        onScrubRadarFrame = viewModel::scrubRadarFrame,
                        onCycleRadarOpacity = viewModel::cycleRadarOpacity,
                        onRefreshRadar = viewModel::refreshRadar,
                    )

                    ScannerTab.CLIPS -> ClipsScreen(
                        state = state,
                        onTogglePlayRecording = viewModel::togglePlayRecording,
                        onSeekRecording = viewModel::seekRecording,
                        onShareRecording = viewModel::shareRecording,
                        onRenameRecording = viewModel::renameRecording,
                        onDeleteRecording = viewModel::deleteRecording,
                        onClearAlerts = viewModel::clearTriggerAlerts,
                    )

                    ScannerTab.MORE -> MoreScreen(
                        state = state,
                        initialSection = moreInitialSection,
                        onAddTriggerRule = viewModel::addTriggerRule,
                        onToggleTriggerRule = viewModel::toggleTriggerRule,
                        onDeleteTriggerRule = viewModel::deleteTriggerRule,
                        onSetAlertIntensity = viewModel::setAlertIntensity,
                        onToggleAutoClip = viewModel::setAutoClipOnTrigger,
                        onToggleAutoPin = viewModel::toggleAutoPinLocations,
                        onClearAutoPins = viewModel::clearAutoPinnedMarkers,
                        onTestAlert = viewModel::testTriggerAlert,
                        onDownloadOrRetryModel = { viewModel.ensureLocalOnnxModel(false) },
                        onDeleteModel = viewModel::deleteLocalModel,
                        onCodeSearchChange = viewModel::updateCodeSearchQuery,
                        onSelectCodeGroup = viewModel::selectCodeGroup,
                        onSavePrimaryHlsUrl = viewModel::savePrimaryHlsServerUrl,
                        onSaveCustomGeoJsonUrl = viewModel::saveCustomGeoJsonUrl,
                        onSelectSttProvider = viewModel::setSttProvider,
                        onSaveCustomWhisperUrl = viewModel::saveCustomWhisperUrl,
                        onToggleAutoReconnect = viewModel::setAutoReconnect,
                        onToggleShowOnlineOnly = viewModel::setShowOnlineOnly,
                        onSetScanInterval = viewModel::setScanIntervalSeconds,
                        onClearCache = viewModel::clearCache,
                        onClearTranscripts = viewModel::clearTranscripts,
                    )
                }

                // Floating Global Trigger-Word Alert Banner (Medium/High)
                AnimatedVisibility(
                    visible = state.activeAlertBanner != null,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    state.activeAlertBanner?.let { banner ->
                        TriggerAlertBanner(
                            banner = banner,
                            onJumpToConsole = {
                                viewModel.selectTab(ScannerTab.CONSOLE)
                                viewModel.dismissAlertBanner()
                            },
                            onDismiss = viewModel::dismissAlertBanner,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.isPlayerExpanded && state.playerState.activeFeed != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            ReceiverDeckOverlay(
                state = state,
                onCollapse = { viewModel.setPlayerExpanded(false) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onRetry = viewModel::retryStream,
                onPrevious = viewModel::tunePrevious,
                onNext = viewModel::tuneNext,
                onStop = viewModel::stopStream,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleScan = viewModel::toggleScanMode,
                onSetSleepTimer = viewModel::setSleepTimer,
                onToggleBandpass = viewModel::setBandpassEnabled,
                onToggleCompressor = viewModel::setCompressorEnabled,
                onChangeGain = viewModel::setGain,
                onChangeSquelch = viewModel::setSquelchThreshold,
                onToggleAutoSquelch = viewModel::setAutoSquelchTranscribe,
                onSelectSttProvider = viewModel::setSttProvider,
                onTriggerBurstCapture = viewModel::triggerBurstCapture,
                onDismissSttNotice = viewModel::dismissSttNotice,
            )
        }

        if (state.showAddCustomDialog) {
            AddCustomFeedDialog(
                onDismiss = { viewModel.setShowAddCustomDialog(false) },
                onAdd = { name, url, category, location ->
                    viewModel.addCustomFeed(name, url, category, location, playImmediately = true)
                },
            )
        }

        state.editingAgencyFeed?.let { agency ->
            EditAgencyStreamDialog(
                feed = agency,
                onDismiss = viewModel::dismissEditAgencyUrl,
                onSave = { streamUrl, playImmediately ->
                    viewModel.saveAgencyStreamUrl(agency.id, streamUrl, playImmediately)
                },
            )
        }
    }
}

private data class NavEntry(
    val tab: ScannerTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)
