package com.trillai.trillestradio.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.trillai.trillestradio.R
import com.trillai.trillestradio.data.model.CustomMapMarker
import com.trillai.trillestradio.data.model.IncidentSeverity
import com.trillai.trillestradio.data.model.MapIncident
import com.trillai.trillestradio.data.model.MarkerIconType
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.ui.components.CategoryBadge
import com.trillai.trillestradio.ui.components.MarkerComposerDialog
import com.trillai.trillestradio.ui.components.MonoSpecPill
import com.trillai.trillestradio.ui.components.composeColor
import com.trillai.trillestradio.ui.components.composeIcon
import com.trillai.trillestradio.ui.state.ScannerUiState
import com.trillai.trillestradio.ui.state.WeatherRadarState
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
import com.trillai.trillestradio.ui.theme.WeatherSky
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.TransitionOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val STYLE_OPENFREEMAP_DARK = "https://tiles.openfreemap.org/styles/dark"
private const val SRC_RADAR_PREFIX = "rainviewer-radar-src"
private const val SRC_FEEDS = "scanner-feeds-src"
private const val SRC_NWS_POLYS = "nws-polys-src"
private const val SRC_NWS_POINTS = "nws-points-src"
private const val SRC_CUSTOM_POLYS = "custom-polys-src"
private const val SRC_CUSTOM_POINTS = "custom-points-src"
private const val SRC_USER_MARKERS = "user-markers-src"

private const val LYR_RADAR_PREFIX = "rainviewer-radar-layer"
private const val LYR_NWS_FILL = "nws-fill-layer"
private const val LYR_NWS_LINE = "nws-line-layer"
private const val LYR_NWS_DOTS = "nws-dots-layer"
private const val LYR_CUSTOM_FILL = "custom-fill-layer"
private const val LYR_CUSTOM_LINE = "custom-line-layer"
private const val LYR_CUSTOM_DOTS = "custom-dots-layer"
private const val LYR_FEEDS_GLOW = "feeds-glow-layer"
private const val LYR_FEEDS_DOTS = "feeds-dots-layer"
private const val LYR_USER_MARKERS = "user-markers-symbol-layer"

private fun radarSourceId(index: Int, tileUrl: String) =
    "$SRC_RADAR_PREFIX-$index-${tileUrl.hashCode().toUInt().toString(16)}"

private fun radarLayerId(index: Int, tileUrl: String) =
    "$LYR_RADAR_PREFIX-$index-${tileUrl.hashCode().toUInt().toString(16)}"

@Composable
fun IncidentMapScreen(
    state: ScannerUiState,
    onRefreshIncidents: () -> Unit,
    onToggleFeedsLayer: () -> Unit,
    onToggleNwsLayer: () -> Unit,
    onToggleCustomLayer: () -> Unit,
    onToggleUserMarkersLayer: () -> Unit,
    onToggleDropMarkerMode: () -> Unit,
    onStartAddMarkerAt: (Double, Double) -> Unit,
    onStartEditMarker: (CustomMapMarker) -> Unit,
    onDismissMarkerComposer: () -> Unit,
    onSaveCustomMarker: (label: String, iconType: MarkerIconType, notes: String, lat: Double, lon: Double, existingId: String?) -> Unit,
    onDeleteCustomMarker: (String) -> Unit,
    onSelectMarker: (CustomMapMarker?) -> Unit,
    onSelectIncident: (MapIncident?) -> Unit,
    onSelectFeed: (ScannerFeed?) -> Unit,
    onTuneFeed: (ScannerFeed) -> Unit,
    onEditAgencyUrl: (ScannerFeed) -> Unit,
    onFocusBradleyCounty: () -> Unit,
    onClearCameraFocus: () -> Unit,
    onToggleAutoPin: (Boolean) -> Unit,
    onToggleRadarLayer: () -> Unit,
    onToggleRadarPlay: () -> Unit,
    onScrubRadarFrame: (Int) -> Unit,
    onCycleRadarOpacity: () -> Unit,
    onRefreshRadar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var installedRadarSignature by remember { mutableStateOf<String?>(null) }

    val latestState by rememberUpdatedState(state)
    val latestOnStartAdd by rememberUpdatedState(onStartAddMarkerAt)
    val latestOnSelectMarker by rememberUpdatedState(onSelectMarker)
    val latestOnSelectFeed by rememberUpdatedState(onSelectFeed)
    val latestOnSelectIncident by rememberUpdatedState(onSelectIncident)

    remember {
        MapLibre.getInstance(context.applicationContext)
        true
    }

    val mapView = remember { MapView(context).apply { onCreate(null) } }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) centerOnLastKnownLocation(context, mapRef)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    val feedsGeoJson = remember(state.geoFeeds) { buildFeedsGeoJson(state.geoFeeds) }
    val userMarkersGeoJson = remember(state.customMarkers) { buildUserMarkersGeoJson(state.customMarkers) }
    val radar = state.mapState.radar

    LaunchedEffect(state.mapState.cameraFocusTarget, mapRef) {
        val target = state.mapState.cameraFocusTarget ?: return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(target.latitude, target.longitude), target.zoom),
        )
        onClearCameraFocus()
    }

    val radarUrls = remember(radar.host, radar.frames) {
        radar.frames.map { it.buildTileUrl(radar.host) }
    }
    val radarSignature = remember(radarUrls) { radarUrls.joinToString("\n") }

    // Install every observed frame once. Playback only changes opacity, so no source or
    // layer is torn down while the loop advances and the previous frame cannot flash away.
    LaunchedEffect(styleReady, radarSignature) {
        if (!styleReady || radarUrls.isEmpty()) return@LaunchedEffect
        val style = mapRef?.style ?: return@LaunchedEffect
        if (installedRadarSignature == radarSignature) return@LaunchedEffect
        runCatching {
            style.layers.filter { it.id.startsWith(LYR_RADAR_PREFIX) }.forEach {
                style.removeLayer(it.id)
            }
            style.sources.filter { it.id.startsWith(SRC_RADAR_PREFIX) }.forEach {
                style.removeSource(it.id)
            }
            radarUrls.forEachIndexed { index, tileUrl ->
                val sourceId = radarSourceId(index, tileUrl)
                val layerId = radarLayerId(index, tileUrl)
                style.addSource(RasterSource(sourceId, tileUrl, 256))
                val layer = RasterLayer(layerId, sourceId).withProperties(
                    PropertyFactory.rasterOpacity(0f),
                    PropertyFactory.rasterFadeDuration(0f),
                    PropertyFactory.visibility(Property.VISIBLE),
                )
                layer.setRasterOpacityTransition(TransitionOptions(0L, 0L))
                if (style.getLayer(LYR_NWS_FILL) != null) {
                    style.addLayerBelow(layer, LYR_NWS_FILL)
                } else {
                    style.addLayer(layer)
                }
            }
            installedRadarSignature = radarSignature
        }
    }

    LaunchedEffect(
        styleReady,
        radarSignature,
        installedRadarSignature,
        radar.showRadarLayer,
        radar.currentFrameIndex,
        radar.opacity,
    ) {
        if (!styleReady) return@LaunchedEffect
        val style = mapRef?.style ?: return@LaunchedEffect
        radarUrls.forEachIndexed { index, tileUrl ->
            val active = radar.showRadarLayer && index == radar.currentFrameIndex.coerceIn(0, radarUrls.lastIndex)
            style.getLayerAs<RasterLayer>(radarLayerId(index, tileUrl))?.let { layer ->
                layer.setProperties(
                    PropertyFactory.visibility(Property.VISIBLE),
                    PropertyFactory.rasterOpacity(if (active) radar.opacity else 0f),
                    PropertyFactory.rasterFadeDuration(0f),
                )
                layer.setRasterOpacityTransition(TransitionOptions(0L, 0L))
            }
        }
    }

    if (styleReady) {
        val style = mapRef?.style
        if (style != null) {
            style.getSourceAs<GeoJsonSource>(SRC_FEEDS)?.setGeoJson(feedsGeoJson)
            style.getSourceAs<GeoJsonSource>(SRC_NWS_POLYS)?.setGeoJson(state.mapState.nwsPolygonsJson)
            style.getSourceAs<GeoJsonSource>(SRC_NWS_POINTS)?.setGeoJson(state.mapState.nwsPointsJson)
            style.getSourceAs<GeoJsonSource>(SRC_CUSTOM_POLYS)?.setGeoJson(state.mapState.customPolygonsJson)
            style.getSourceAs<GeoJsonSource>(SRC_CUSTOM_POINTS)?.setGeoJson(state.mapState.customPointsJson)
            style.getSourceAs<GeoJsonSource>(SRC_USER_MARKERS)?.setGeoJson(userMarkersGeoJson)

            val feedVis = if (state.mapState.showFeedsLayer) Property.VISIBLE else Property.NONE
            style.getLayer(LYR_FEEDS_GLOW)?.setProperties(PropertyFactory.visibility(feedVis))
            style.getLayer(LYR_FEEDS_DOTS)?.setProperties(PropertyFactory.visibility(feedVis))

            val nwsVis = if (state.mapState.showNwsLayer) Property.VISIBLE else Property.NONE
            style.getLayer(LYR_NWS_FILL)?.setProperties(PropertyFactory.visibility(nwsVis))
            style.getLayer(LYR_NWS_LINE)?.setProperties(PropertyFactory.visibility(nwsVis))
            style.getLayer(LYR_NWS_DOTS)?.setProperties(PropertyFactory.visibility(nwsVis))

            val customVis = if (state.mapState.showCustomLayer) Property.VISIBLE else Property.NONE
            style.getLayer(LYR_CUSTOM_FILL)?.setProperties(PropertyFactory.visibility(customVis))
            style.getLayer(LYR_CUSTOM_LINE)?.setProperties(PropertyFactory.visibility(customVis))
            style.getLayer(LYR_CUSTOM_DOTS)?.setProperties(PropertyFactory.visibility(customVis))

            val markersVis = if (state.mapState.showUserMarkersLayer) Property.VISIBLE else Property.NONE
            style.getLayer(LYR_USER_MARKERS)?.setProperties(PropertyFactory.visibility(markersVis))
        }
    }

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        AndroidView(
            factory = {
                mapView.getMapAsync { map ->
                    mapRef = map
                    map.uiSettings.isAttributionEnabled = true
                    map.uiSettings.isCompassEnabled = true
                    map.uiSettings.isLogoEnabled = false
                    map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(LatLng(38.5, -96.5), 3.6),
                    )
                    map.setStyle(Style.Builder().fromUri(STYLE_OPENFREEMAP_DARK)) { style ->
                        installLayers(style, feedsGeoJson, userMarkersGeoJson, latestState)
                        styleReady = true
                    }
                    map.addOnMapLongClickListener { latLng ->
                        latestOnStartAdd(latLng.latitude, latLng.longitude)
                        true
                    }
                    map.addOnMapClickListener { latLng ->
                        val s = latestState
                        if (s.mapState.isDropMarkerMode) {
                            latestOnStartAdd(latLng.latitude, latLng.longitude)
                            return@addOnMapClickListener true
                        }
                        val screenPt = map.projection.toScreenLocation(latLng)

                        val markerHits = map.queryRenderedFeatures(screenPt, LYR_USER_MARKERS)
                        if (markerHits.isNotEmpty()) {
                            val id = markerHits.first().getStringProperty("id")
                            val found = s.customMarkers.firstOrNull { it.id == id }
                            if (found != null) {
                                latestOnSelectMarker(found)
                                return@addOnMapClickListener true
                            }
                        }

                        val feedHits = map.queryRenderedFeatures(screenPt, LYR_FEEDS_DOTS)
                        if (feedHits.isNotEmpty()) {
                            val id = feedHits.first().getStringProperty("id")
                            val found = s.geoFeeds.firstOrNull { it.id == id }
                            if (found != null) {
                                latestOnSelectFeed(found)
                                return@addOnMapClickListener true
                            }
                        }

                        val incHits = map.queryRenderedFeatures(
                            screenPt,
                            LYR_NWS_DOTS,
                            LYR_CUSTOM_DOTS,
                            LYR_NWS_FILL,
                            LYR_CUSTOM_FILL,
                        )
                        if (incHits.isNotEmpty()) {
                            val id = incHits.first().getStringProperty("id")
                            val found = s.mapState.incidents.firstOrNull { it.id == id }
                            if (found != null) {
                                latestOnSelectIncident(found)
                                return@addOnMapClickListener true
                            }
                        }

                        latestOnSelectMarker(null)
                        latestOnSelectFeed(null)
                        latestOnSelectIncident(null)
                        false
                    }
                }
                mapView
            },
            modifier = Modifier.fillMaxSize().testTag("maplibre_canvas"),
        )

        // Top Overlay Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceDeck.copy(alpha = 0.92f))
                    .border(
                        1.dp,
                        if (state.mapState.isDropMarkerMode) SignalAmber else BorderHairline,
                        RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.mapState.isDropMarkerMode) "Tap Map to Place Marker" else "Live Tactical Map",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.mapState.isDropMarkerMode) SignalAmber else TextPrimary,
                    )
                    Text(
                        text = "${state.geoFeeds.size} feeds · ${state.mapState.incidents.size} alerts · ${state.customMarkers.size} pins",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }

                Row {
                    IconButton(
                        onClick = onFocusBradleyCounty,
                        modifier = Modifier.testTag("map_focus_bradley_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GpsFixed,
                            contentDescription = "Focus Bradley County",
                            tint = SignalEmerald,
                        )
                    }
                    IconButton(
                        onClick = onToggleDropMarkerMode,
                        modifier = Modifier.testTag("map_drop_marker_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddLocationAlt,
                            contentDescription = "Drop custom marker",
                            tint = if (state.mapState.isDropMarkerMode) SignalAmber else RadarCyan,
                        )
                    }
                    IconButton(
                        onClick = {
                            val granted = listOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ).any { permission ->
                                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
                            }
                            if (granted) {
                                centerOnLastKnownLocation(context, mapRef)
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                        },
                        modifier = Modifier.testTag("map_center_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = stringResource(R.string.cd_center_map),
                            tint = RadarCyan,
                        )
                    }
                    IconButton(
                        onClick = onRefreshIncidents,
                        modifier = Modifier.testTag("map_refresh_button"),
                    ) {
                        if (state.mapState.isLoadingIncidents) {
                            CircularProgressIndicator(
                                color = SignalAmber,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_map),
                                tint = SignalAmber,
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.mapState.showUserMarkersLayer,
                        onClick = onToggleUserMarkersLayer,
                        label = { Text("My Pins (${state.customMarkers.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDeck.copy(alpha = 0.92f),
                            selectedContainerColor = SignalAmberContainer,
                            selectedLabelColor = SignalAmber,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("layer_pins_chip"),
                    )
                }
                item {
                    FilterChip(
                        selected = state.mapState.showFeedsLayer,
                        onClick = onToggleFeedsLayer,
                        label = { Text("Feeds (${state.geoFeeds.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDeck.copy(alpha = 0.92f),
                            selectedContainerColor = RadarCyanContainer,
                            selectedLabelColor = RadarCyan,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("layer_feeds_chip"),
                    )
                }
                item {
                    FilterChip(
                        selected = state.mapState.showNwsLayer,
                        onClick = onToggleNwsLayer,
                        label = { Text("NWS Alerts", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDeck.copy(alpha = 0.92f),
                            selectedContainerColor = DispatchCrimsonContainer,
                            selectedLabelColor = DispatchCrimson,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("layer_nws_chip"),
                    )
                }
                item {
                    FilterChip(
                        selected = radar.showRadarLayer,
                        onClick = onToggleRadarLayer,
                        leadingIcon = {
                            Icon(Icons.Filled.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Radar", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDeck.copy(alpha = 0.92f),
                            selectedContainerColor = WeatherSky.copy(alpha = 0.25f),
                            selectedLabelColor = WeatherSky,
                            selectedLeadingIconColor = WeatherSky,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("layer_radar_chip"),
                    )
                }
                item {
                    FilterChip(
                        selected = state.settings.autoPinLocations,
                        onClick = { onToggleAutoPin(!state.settings.autoPinLocations) },
                        label = { Text("Auto-Pin", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDeck.copy(alpha = 0.92f),
                            selectedContainerColor = SignalEmeraldContainer,
                            selectedLabelColor = SignalEmerald,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("layer_autopin_chip"),
                    )
                }
                item {
                    FilterChip(
                        selected = state.mapState.showCustomLayer,
                        onClick = onToggleCustomLayer,
                        label = { Text("Cleveland + Custom", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceDeck.copy(alpha = 0.92f),
                            selectedContainerColor = SignalAmberContainer,
                            selectedLabelColor = SignalAmber,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("layer_custom_chip"),
                    )
                }
            }
        }

        // Bottom Selection Overlays
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val selectedMarker = state.mapState.selectedMarker
            val selectedFeed = state.mapState.selectedMapFeed
            val selectedIncident = state.mapState.selectedIncident

            AnimatedVisibility(visible = selectedMarker != null) {
                selectedMarker?.let { marker ->
                    val accent = marker.iconType.composeColor()
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = marker.iconType.composeIcon(),
                                contentDescription = marker.iconType.label,
                                tint = accent,
                                modifier = Modifier.size(28.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MonoSpecPill(marker.iconType.label.uppercase(), color = accent)
                                    if (marker.isAutoPinned) {
                                        MonoSpecPill("AUTO-PIN", color = SignalEmerald)
                                    }
                                }
                                Text(marker.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                if (marker.osmDisplayName.isNotBlank()) {
                                    Text(
                                        text = marker.osmDisplayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalEmerald,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (marker.notes.isNotBlank()) {
                                    Text(marker.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { onStartEditMarker(marker) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit marker", tint = RadarCyan)
                            }
                            IconButton(onClick = { onDeleteCustomMarker(marker.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete marker", tint = DispatchCrimson)
                            }
                            IconButton(onClick = { onSelectMarker(null) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedFeed != null) {
                selectedFeed?.let { feed ->
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, RadarCyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CategoryBadge(feed.category)
                                    MonoSpecPill(feed.technicalSpec, color = if (feed.isHls) SignalEmerald else TextSecondary)
                                }
                                Text(feed.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(feed.locationLine, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                            }
                            val needsUrl = feed.streamUrl.isBlank()
                            Button(
                                onClick = {
                                    if (needsUrl) onEditAgencyUrl(feed) else onTuneFeed(feed)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (needsUrl) SignalAmber else RadarCyan,
                                    contentColor = TextInverse,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("map_tune_feed_button"),
                            ) {
                                Icon(
                                    imageVector = if (needsUrl) Icons.Filled.Edit else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(if (needsUrl) "Set URL" else "Tune")
                            }
                            IconButton(onClick = { onSelectFeed(null) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedIncident != null) {
                selectedIncident?.let { incident ->
                    val severityColor = when (incident.severity) {
                        IncidentSeverity.EXTREME -> DispatchCrimson
                        IncidentSeverity.SEVERE -> SignalAmber
                        IncidentSeverity.MODERATE -> WeatherSky
                        else -> RadarCyan
                    }
                    val nearestFeed = remember(incident, state.geoFeeds) {
                        val pt = incident.centerPoint ?: return@remember state.geoFeeds.firstOrNull()
                        state.geoFeeds.minByOrNull { f ->
                            val dLat = (f.latitude ?: 0.0) - pt.latitude
                            val dLon = (f.longitude ?: 0.0) - pt.longitude
                            sqrt(dLat.pow(2) + dLon.pow(2))
                        }
                    }
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, severityColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = severityColor, modifier = Modifier.size(16.dp))
                                    MonoSpecPill(incident.severity.label.uppercase(), color = severityColor)
                                }
                                IconButton(onClick = { onSelectIncident(null) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextMuted)
                                }
                            }
                            Text(incident.event, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(incident.areaDesc, style = MaterialTheme.typography.bodySmall, color = severityColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (nearestFeed != null) {
                                Button(
                                    onClick = { onTuneFeed(nearestFeed) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = TextInverse),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Text("Tune Nearest: ${nearestFeed.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (selectedMarker == null && selectedFeed == null && selectedIncident == null && radar.showRadarLayer) {
                RadarLoopBar(
                    radar = radar,
                    onTogglePlay = onToggleRadarPlay,
                    onScrubFrame = onScrubRadarFrame,
                    onCycleOpacity = onCycleRadarOpacity,
                    onRefreshRadar = onRefreshRadar,
                )
            }

            if (selectedMarker == null && selectedFeed == null && selectedIncident == null && !radar.showRadarLayer && state.mapState.incidents.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.mapState.incidents.take(8), key = { it.id }) { alert ->
                        val color = when (alert.severity) {
                            IncidentSeverity.EXTREME -> DispatchCrimson
                            IncidentSeverity.SEVERE -> SignalAmber
                            else -> WeatherSky
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceDeck.copy(alpha = 0.93f))
                                .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectIncident(alert)
                                    alert.centerPoint?.let { pt ->
                                        mapRef?.animateCamera(
                                            CameraUpdateFactory.newLatLngZoom(LatLng(pt.latitude, pt.longitude), 6.5),
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(alert.severity.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = color)
                            Text(alert.event, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                            Text(alert.areaDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    val pendingCoord = state.mapState.pendingMarkerCoord
    if (pendingCoord != null) {
        MarkerComposerDialog(
            latitude = pendingCoord.first,
            longitude = pendingCoord.second,
            editingMarker = state.mapState.editingMarker,
            onDismiss = onDismissMarkerComposer,
            onSave = { label, iconType, notes ->
                onSaveCustomMarker(
                    label,
                    iconType,
                    notes,
                    pendingCoord.first,
                    pendingCoord.second,
                    state.mapState.editingMarker?.id,
                )
            },
        )
    }
}

private fun installLayers(
    style: Style,
    feedsGeoJson: String,
    userMarkersGeoJson: String,
    state: ScannerUiState,
) {
    // Register crisp Canvas-rendered badge sprites for all 8 marker icon types
    MarkerIconType.entries.forEach { iconType ->
        style.addImage("marker_${iconType.name}", createMarkerBitmap(iconType))
    }

    style.addSource(GeoJsonSource(SRC_NWS_POLYS, state.mapState.nwsPolygonsJson))
    style.addSource(GeoJsonSource(SRC_NWS_POINTS, state.mapState.nwsPointsJson))
    style.addSource(GeoJsonSource(SRC_CUSTOM_POLYS, state.mapState.customPolygonsJson))
    style.addSource(GeoJsonSource(SRC_CUSTOM_POINTS, state.mapState.customPointsJson))
    style.addSource(GeoJsonSource(SRC_FEEDS, feedsGeoJson))
    style.addSource(GeoJsonSource(SRC_USER_MARKERS, userMarkersGeoJson))

    val severityColorExpr = Expression.match(
        Expression.get("severity"),
        Expression.literal("EXTREME"), Expression.color(AndroidColor.parseColor("#FF4D5A")),
        Expression.literal("SEVERE"), Expression.color(AndroidColor.parseColor("#FFB300")),
        Expression.literal("MODERATE"), Expression.color(AndroidColor.parseColor("#4FC3F7")),
        Expression.color(AndroidColor.parseColor("#00E5FF")),
    )

    style.addLayer(
        FillLayer(LYR_NWS_FILL, SRC_NWS_POLYS).withProperties(
            PropertyFactory.fillColor(severityColorExpr),
            PropertyFactory.fillOpacity(0.22f),
        ),
    )
    style.addLayer(
        LineLayer(LYR_NWS_LINE, SRC_NWS_POLYS).withProperties(
            PropertyFactory.lineColor(severityColorExpr),
            PropertyFactory.lineWidth(1.5f),
            PropertyFactory.lineOpacity(0.75f),
        ),
    )
    style.addLayer(
        CircleLayer(LYR_NWS_DOTS, SRC_NWS_POINTS).withProperties(
            PropertyFactory.circleColor(severityColorExpr),
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleStrokeColor(AndroidColor.parseColor("#0B0E14")),
            PropertyFactory.circleStrokeWidth(1.5f),
        ),
    )
    style.addLayer(
        FillLayer(LYR_CUSTOM_FILL, SRC_CUSTOM_POLYS).withProperties(
            PropertyFactory.fillColor(AndroidColor.parseColor("#FFB300")),
            PropertyFactory.fillOpacity(0.28f),
        ),
    )
    style.addLayer(
        LineLayer(LYR_CUSTOM_LINE, SRC_CUSTOM_POLYS).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor("#00E5FF")),
            PropertyFactory.lineWidth(2f),
            PropertyFactory.lineOpacity(0.85f),
        ),
    )
    style.addLayer(
        CircleLayer(LYR_CUSTOM_DOTS, SRC_CUSTOM_POINTS).withProperties(
            PropertyFactory.circleColor(AndroidColor.parseColor("#FFB300")),
            PropertyFactory.circleRadius(7f),
            PropertyFactory.circleStrokeColor(AndroidColor.parseColor("#0B0E14")),
            PropertyFactory.circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        CircleLayer(LYR_FEEDS_GLOW, SRC_FEEDS).withProperties(
            PropertyFactory.circleColor(AndroidColor.parseColor("#00E5FF")),
            PropertyFactory.circleRadius(14f),
            PropertyFactory.circleOpacity(0.18f),
        ),
    )
    style.addLayer(
        CircleLayer(LYR_FEEDS_DOTS, SRC_FEEDS).withProperties(
            PropertyFactory.circleColor(
                Expression.match(
                    Expression.get("isHls"),
                    Expression.literal(true), Expression.color(AndroidColor.parseColor("#2EE59D")),
                    Expression.color(AndroidColor.parseColor("#00E5FF")),
                ),
            ),
            PropertyFactory.circleRadius(6.5f),
            PropertyFactory.circleStrokeColor(AndroidColor.parseColor("#0B0E14")),
            PropertyFactory.circleStrokeWidth(2f),
        ),
    )

    // User custom markers with icon sprite + outlined label
    style.addLayer(
        SymbolLayer(LYR_USER_MARKERS, SRC_USER_MARKERS).withProperties(
            PropertyFactory.iconImage(Expression.concat(Expression.literal("marker_"), Expression.get("iconType"))),
            PropertyFactory.iconSize(0.85f),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.textField(Expression.get("label")),
            PropertyFactory.textSize(12f),
            PropertyFactory.textOffset(arrayOf(0f, 1.55f)),
            PropertyFactory.textColor(AndroidColor.parseColor("#EBF1F8")),
            PropertyFactory.textHaloColor(AndroidColor.parseColor("#0B0E14")),
            PropertyFactory.textHaloWidth(1.6f),
            PropertyFactory.textAllowOverlap(false),
        ),
    )
}

private fun createMarkerBitmap(type: MarkerIconType): Bitmap {
    val size = 72
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    val accent = AndroidColor.parseColor(type.defaultColorHex)

    val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0B0E14")
        style = Paint.Style.FILL
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        alpha = 65
        style = Paint.Style.FILL
    }
    val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    canvas.drawCircle(cx, cy, 30f, outerPaint)
    canvas.drawCircle(cx, cy, 28f, fillPaint)
    canvas.drawCircle(cx, cy, 28f, ringPaint)

    val fm = glyphPaint.fontMetrics
    val baseline = cy - (fm.ascent + fm.descent) / 2f
    canvas.drawText(type.glyph, cx, baseline, glyphPaint)
    return bmp
}

private fun buildFeedsGeoJson(feeds: List<ScannerFeed>): String {
    val features = JSONArray()
    feeds.forEach { feed ->
        val lat = feed.latitude ?: return@forEach
        val lon = feed.longitude ?: return@forEach
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", JSONObject().apply {
                    put("type", "Point")
                    put("coordinates", JSONArray().put(lon).put(lat))
                })
                put("properties", JSONObject().apply {
                    put("id", feed.id)
                    put("name", feed.name)
                    put("isHls", feed.isHls)
                })
            },
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

private fun buildUserMarkersGeoJson(markers: List<CustomMapMarker>): String {
    val features = JSONArray()
    markers.forEach { m ->
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", JSONObject().apply {
                    put("type", "Point")
                    put("coordinates", JSONArray().put(m.longitude).put(m.latitude))
                })
                put("properties", JSONObject().apply {
                    put("id", m.id)
                    put("label", m.label)
                    put("iconType", m.iconType.name)
                })
            },
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

@SuppressLint("MissingPermission")
private fun centerOnLastKnownLocation(context: Context, map: MapLibreMap?) {
    if (map == null) return
    runCatching {
        val lm = context.getSystemService(LocationManager::class.java) ?: return
        val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: return
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 7.2),
        )
    }
}

@Composable
private fun RadarLoopBar(
    radar: WeatherRadarState,
    onTogglePlay: () -> Unit,
    onScrubFrame: (Int) -> Unit,
    onCycleOpacity: () -> Unit,
    onRefreshRadar: () -> Unit,
) {
    val activeFrame = radar.activeFrame
    val timeLabel = remember(activeFrame, radar.frames.size, radar.currentFrameIndex) {
        when {
            activeFrame == null -> if (radar.isLoading) "LOADING…" else "NO DATA"
            radar.currentFrameIndex >= radar.frames.lastIndex -> "LATEST"
            else -> {
                val minsAgo = ((System.currentTimeMillis() / 1000L - activeFrame.timestampEpochSec) / 60L).coerceAtLeast(0L)
                val clock = SimpleDateFormat("HH:mm", Locale.US).format(Date(activeFrame.timestampEpochSec * 1000L))
                "-${minsAgo}m · $clock"
            }
        }
    }

    Surface(
        color = SurfaceElevated.copy(alpha = 0.95f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WeatherSky.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("radar_loop_bar"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    enabled = radar.frames.size > 1,
                    modifier = Modifier.testTag("radar_play_pause_btn"),
                ) {
                    Icon(
                        imageVector = if (radar.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (radar.isPlaying) "Pause radar loop" else "Play radar loop",
                        tint = WeatherSky,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "RainViewer Live Radar",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = WeatherSky,
                        )
                    }
                    if (radar.frames.size > 1) {
                        Slider(
                            value = radar.currentFrameIndex.toFloat(),
                            onValueChange = { onScrubFrame(it.roundToInt()) },
                            valueRange = 0f..(radar.frames.size - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = WeatherSky,
                                activeTrackColor = WeatherSky,
                            ),
                            modifier = Modifier.testTag("radar_scrubber"),
                        )
                    } else if (radar.error != null) {
                        Text(
                            text = radar.error,
                            style = MaterialTheme.typography.labelSmall,
                            color = DispatchCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onCycleOpacity,
                    modifier = Modifier.testTag("radar_opacity_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Opacity,
                        contentDescription = "Cycle radar opacity (${(radar.opacity * 100).roundToInt()}%)",
                        tint = TextSecondary,
                    )
                }

                IconButton(
                    onClick = onRefreshRadar,
                    modifier = Modifier.testTag("radar_refresh_btn"),
                ) {
                    if (radar.isLoading) {
                        CircularProgressIndicator(
                            color = WeatherSky,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh radar",
                            tint = WeatherSky,
                        )
                    }
                }
            }
        }
    }
}
