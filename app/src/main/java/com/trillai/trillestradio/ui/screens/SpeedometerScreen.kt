package com.trillai.trillestradio.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.trillai.trillestradio.data.model.LocationFix
import com.trillai.trillestradio.data.model.MotionTelemetry
import com.trillai.trillestradio.data.model.MotionTelemetryReducer
import com.trillai.trillestradio.ui.motion.compassLabel
import com.trillai.trillestradio.data.model.formatSpeed
import com.trillai.trillestradio.ui.motion.metersPerSecondToKph
import com.trillai.trillestradio.ui.motion.metersPerSecondToMph
import com.trillai.trillestradio.ui.theme.BorderHairline
import com.trillai.trillestradio.ui.theme.ObsidianBg
import com.trillai.trillestradio.ui.theme.RadarCyan
import com.trillai.trillestradio.ui.theme.SignalAmber
import com.trillai.trillestradio.ui.theme.SignalEmerald
import com.trillai.trillestradio.ui.theme.TextPrimary
import com.trillai.trillestradio.ui.theme.TextSecondary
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
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.util.Locale
import kotlin.math.abs

private const val HUD_STYLE = "https://tiles.openfreemap.org/styles/dark"
private const val HUD_LOCATION_SOURCE = "trill-hud-location"
private const val HUD_LOCATION_GLOW = "trill-hud-location-glow"
private const val HUD_LOCATION_DOT = "trill-hud-location-dot"
private const val HUD_LOCATION_ARROW = "trill-hud-location-arrow"

/**
 * Live speed/direction HUD with a deliberately faint 2D map. The opaque, high-contrast instrument
 * panel is intended to remain legible through a window reflection in daylight.
 */
@Composable
fun SpeedometerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducer = remember { MotionTelemetryReducer() }
    var telemetry by remember { mutableStateOf(MotionTelemetry()) }
    var hasPermission by remember { mutableStateOf(hasLocationPermission(context)) }
    var locationMessage by remember { mutableStateOf("Allow location to start the live HUD.") }
    var kilometersPerHour by remember { mutableStateOf(false) }
    var followLocation by remember { mutableStateOf(true) }
    var hudMode by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestMap by rememberUpdatedState(mapRef)

    fun acceptLocation(location: Location) {
        val fix = LocationFix(
            latitude = location.latitude,
            longitude = location.longitude,
            speedMps = if (location.hasSpeed()) location.speed else null,
            bearingDegrees = if (location.hasBearing()) location.bearing else null,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
            timestampEpochMs = if (location.time > 0L) location.time else System.currentTimeMillis(),
        )
        telemetry = reducer.update(fix)
        locationMessage = "Live device location · updates approximately every second"
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        hasPermission = hasLocationPermission(context)
        locationMessage = if (hasPermission) {
            "Location enabled · waiting for a fix"
        } else {
            "Location permission is needed for speed and direction. You can choose approximate location."
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission(context)) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    DisposableEffect(context, lifecycleOwner, hasPermission) {
        var manager: LocationManager? = null
        var listener: LocationListener? = null
        if (hasPermission) {
            val activeManager = context.getSystemService(LocationManager::class.java)
            if (activeManager == null) {
                locationMessage = "Location service is unavailable."
            } else {
                manager = activeManager
                val activeListener = object : LocationListener {
                    override fun onLocationChanged(location: Location) = acceptLocation(location)
                    @Suppress("DEPRECATION")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                listener = activeListener
                val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                    .filter { provider -> runCatching { activeManager.isProviderEnabled(provider) }.getOrDefault(false) }
                providers.forEach { provider ->
                    try {
                        activeManager.requestLocationUpdates(
                            provider,
                            1_000L,
                            0f,
                            activeListener,
                            Looper.getMainLooper(),
                        )
                    } catch (error: Exception) {
                        locationMessage = error.localizedMessage ?: "A location provider is unavailable."
                    }
                }
                providers.mapNotNull { provider ->
                    runCatching { activeManager.getLastKnownLocation(provider) }.getOrNull()
                }.maxByOrNull { it.time }?.let { acceptLocation(it) }
                if (providers.isEmpty()) locationMessage = "Enable location services, then reopen the HUD."
            }
        }
        onDispose {
            try {
                manager?.removeUpdates(listener)
            } catch (_: Exception) {
                // Permission can be revoked while this screen is visible.
            }
            reducer.reset()
        }
    }

    remember { MapLibre.getInstance(context.applicationContext) }
    val mapView = remember { MapView(context).apply { onCreate(null) } }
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

    LaunchedEffect(styleReady, telemetry.updatedAtEpochMs, followLocation) {
        if (!styleReady) return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(HUD_LOCATION_SOURCE)?.setGeoJson(locationGeoJson(telemetry))
        if (followLocation && telemetry.updatedAtEpochMs > 0L) {
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(telemetry.latitude, telemetry.longitude),
                    15.0,
                ),
            )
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
                        CameraUpdateFactory.newLatLngZoom(LatLng(35.1595, -84.8765), 12.0),
                    )
                    map.setStyle(Style.Builder().fromUri(HUD_STYLE)) { style ->
                        installHudLayers(style)
                        styleReady = true
                    }
                }
                mapView
            },
            modifier = Modifier.fillMaxSize().alpha(0.42f).testTag("hud_faint_map"),
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = RadarCyan)
                    Column {
                        Text("SPEED HUD", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("LIVE DEVICE LOCATION", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                    }
                }
                Row {
                    IconButton(onClick = { hudMode = !hudMode }) {
                        Icon(Icons.Filled.Navigation, contentDescription = if (hudMode) "Exit HUD mode" else "Enter HUD mode", tint = if (hudMode) SignalAmber else RadarCyan)
                    }
                    IconButton(onClick = { followLocation = !followLocation }) {
                        Icon(Icons.Filled.MyLocation, contentDescription = if (followLocation) "Stop following location" else "Follow location", tint = if (followLocation) SignalEmerald else TextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (!hasPermission) {
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan, contentColor = ObsidianBg),
                ) { Text("Enable live location") }
            }

            SurfacePanel(
                expanded = detailsExpanded || hudMode,
                modifier = Modifier.fillMaxWidth().testTag("hud_instrument_panel"),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (hudMode) "HIGH-CONTRAST HUD MODE" else "LIVE SPEEDOMETER",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hudMode) SignalAmber else RadarCyan,
                        )
                        OutlinedButton(onClick = { kilometersPerHour = !kilometersPerHour }) {
                            Text(if (kilometersPerHour) "KM/H" else "MPH")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (hudMode) 224.dp else 184.dp)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { kilometersPerHour = !kilometersPerHour },
                                        onDoubleTap = {
                                            view.performHapticFeedback(HapticFeedbackType.LongPress)
                                            followLocation = true
                                            latestMap?.animateCamera(
                                                CameraUpdateFactory.newLatLngZoom(
                                                    LatLng(latestTelemetry.latitude, latestTelemetry.longitude),
                                                    16.0,
                                                ),
                                            )
                                        },
                                    )
                                }
                                .pointerInput(Unit) {
                                    var dragDistance = 0f
                                    detectVerticalDrag(
                                        onDragStart = { dragDistance = 0f },
                                        onVerticalDrag = { _, amount -> dragDistance += amount.y },
                                        onDragEnd = {
                                            if (abs(dragDistance) > 70f) detailsExpanded = !detailsExpanded
                                        },
                                    )
                                }
                                .testTag("speedometer_gesture_surface"),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpeedometerDial(
                                speedMps = telemetry.speedMps,
                                kilometersPerHour = kilometersPerHour,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (telemetry.hasSpeed) formatSpeed(telemetry.speedMps, kilometersPerHour) else "—",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = if (hudMode) 58.sp else 46.sp),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (kilometersPerHour) "KM/H" else "MPH",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RadarCyan,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompassRose(
                                heading = telemetry.headingDegrees,
                                hasHeading = telemetry.hasHeading,
                                modifier = Modifier.size(104.dp),
                            )
                            Text(
                                text = if (telemetry.hasHeading) "${compassLabel(telemetry.headingDegrees)}  ${"%.0f".format(telemetry.headingDegrees)}°" else "DIRECTION —",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace,
                                color = if (telemetry.hasHeading) SignalAmber else TextSecondary,
                            )
                            Text(
                                text = if (telemetry.isStationary) "STATIONARY" else "MOVING",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (telemetry.isStationary) SignalEmerald else RadarCyan,
                            )
                        }
                    }

                    Text(
                        text = locationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasPermission) TextSecondary else SignalAmber,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (detailsExpanded || hudMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (telemetry.updatedAtEpochMs > 0L) "${"%.5f".format(Locale.US, telemetry.latitude)}, ${"%.5f".format(Locale.US, telemetry.longitude)}" else "Waiting for coordinates…",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary,
                            )
                            Text(
                                text = telemetry.accuracyMeters?.let { "Accuracy ±${"%.0f".format(it)} m" } ?: "Accuracy unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = "Gestures: tap speed for units · double-tap to follow · swipe vertically for details",
                                style = MaterialTheme.typography.labelSmall,
                                color = RadarCyan,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurfacePanel(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xF705090F))
            .border(1.dp, if (expanded) SignalAmber else BorderHairline, RoundedCornerShape(20.dp))
            .padding(12.dp),
    ) { content() }
}

@Composable
private fun SpeedometerDial(
    speedMps: Float,
    kilometersPerHour: Boolean,
    modifier: Modifier = Modifier,
) {
    val displayedSpeed = if (kilometersPerHour) metersPerSecondToKph(speedMps) else metersPerSecondToMph(speedMps)
    val maximum = if (kilometersPerHour) 160f else 100f
    val progress = (displayedSpeed / maximum).coerceIn(0f, 1f)
    Canvas(modifier = modifier.padding(8.dp)) {
        val stroke = 15.dp.toPx()
        val inset = stroke / 2f + 4.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = Color(0xFF18313D),
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
        drawArc(
            color = if (progress > 0.8f) SignalAmber else RadarCyan,
            startAngle = 135f,
            sweepAngle = 270f * progress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }
}

@Composable
private fun CompassRose(
    heading: Float,
    hasHeading: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minOf(size.width, size.height) * 0.42f
        drawCircle(Color(0xFF0D1B25), radius = radius + 5.dp.toPx(), center = center)
        drawCircle(RadarCyan.copy(alpha = 0.65f), radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
        if (hasHeading) {
            rotate(degrees = heading, pivot = center) {
                val path = Path().apply {
                    moveTo(center.x, center.y - radius * 0.72f)
                    lineTo(center.x + radius * 0.34f, center.y + radius * 0.52f)
                    lineTo(center.x, center.y + radius * 0.28f)
                    lineTo(center.x - radius * 0.34f, center.y + radius * 0.52f)
                    close()
                }
                drawPath(path, SignalAmber)
            }
        } else {
            drawCircle(TextSecondary, radius = 5.dp.toPx(), center = center)
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun locationGeoJson(telemetry: MotionTelemetry): String {
    if (telemetry.updatedAtEpochMs <= 0L) return "{\"type\":\"FeatureCollection\",\"features\":[]}"
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", JSONArray().put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", JSONObject().apply {
                    put("type", "Point")
                    put("coordinates", JSONArray().put(telemetry.longitude).put(telemetry.latitude))
                })
                put("properties", JSONObject().apply {
                    put("bearing", if (telemetry.hasHeading) telemetry.headingDegrees else 0f)
                })
            },
        ))
    }.toString()
}

private fun installHudLayers(style: Style) {
    style.addImage("hud-arrow", createArrowBitmap())
    style.addSource(GeoJsonSource(HUD_LOCATION_SOURCE, locationGeoJson(MotionTelemetry())))
    style.addLayer(
        CircleLayer(HUD_LOCATION_GLOW, HUD_LOCATION_SOURCE).withProperties(
            PropertyFactory.circleColor(android.graphics.Color.parseColor("#00E5FF")),
            PropertyFactory.circleRadius(22f),
            PropertyFactory.circleOpacity(0.18f),
        ),
    )
    style.addLayer(
        CircleLayer(HUD_LOCATION_DOT, HUD_LOCATION_SOURCE).withProperties(
            PropertyFactory.circleColor(android.graphics.Color.parseColor("#00E5FF")),
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
            PropertyFactory.circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        SymbolLayer(HUD_LOCATION_ARROW, HUD_LOCATION_SOURCE).withProperties(
            PropertyFactory.iconImage("hud-arrow"),
            PropertyFactory.iconRotate(Expression.get("bearing")),
            PropertyFactory.iconSize(1.15f),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.visibility(Property.VISIBLE),
        ),
    )
}

private fun createArrowBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val path = android.graphics.Path().apply {
        moveTo(48f, 7f)
        lineTo(79f, 82f)
        lineTo(48f, 63f)
        lineTo(17f, 82f)
        close()
    }
    canvas.drawPath(path, paint)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.drawPath(path, stroke)
    return bitmap
}
