package com.trillai.trillestradio.data.network

import com.trillai.trillestradio.data.model.IncidentSeverity
import com.trillai.trillestradio.data.model.IncidentSource
import com.trillai.trillestradio.data.model.MapIncident
import com.trillai.trillestradio.data.model.MapPoint
import com.trillai.trillestradio.data.model.isValidHttpUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed class IncidentSyncResult {
    data class Success(
        val incidents: List<MapIncident>,
        val polygonFeatureCollectionJson: String,
        val pointFeatureCollectionJson: String,
    ) : IncidentSyncResult()

    data class Error(val message: String) : IncidentSyncResult()
}

class IncidentFeedClient(private val httpClient: OkHttpClient) {

    suspend fun fetchNwsAlerts(): IncidentSyncResult = withContext(Dispatchers.IO) {
        val url = "https://api.weather.gov/alerts/active?status=actual"
        fetchGeoJsonIncidents(
            url = url,
            source = IncidentSource.NWS_ALERT,
            acceptHeader = "application/geo+json",
            maxItems = 80,
        )
    }

    suspend fun fetchCustomGeoJson(url: String): IncidentSyncResult = withContext(Dispatchers.IO) {
        if (!isValidHttpUrl(url)) {
            return@withContext IncidentSyncResult.Error("Custom GeoJSON URL must start with http:// or https://")
        }
        fetchGeoJsonIncidents(
            url = url.trim(),
            source = IncidentSource.CUSTOM_GEOJSON,
            acceptHeader = "application/geo+json, application/json",
            maxItems = 120,
        )
    }

    private fun fetchGeoJsonIncidents(
        url: String,
        source: IncidentSource,
        acceptHeader: String,
        maxItems: Int,
    ): IncidentSyncResult {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", acceptHeader)
                .header("User-Agent", "TrillNeighborhoodInformer/1.0 (Android; ClevelandTNScanner)")
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return IncidentSyncResult.Error("${source.label} returned HTTP ${resp.code}")
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) {
                    return IncidentSyncResult.Error("${source.label} returned empty response")
                }

                val root = JSONObject(raw)
                val features = root.optJSONArray("features") ?: JSONArray()
                val incidents = mutableListOf<MapIncident>()
                val polygonFeatures = JSONArray()
                val pointFeatures = JSONArray()

                val limit = features.length().coerceAtMost(maxItems)
                for (i in 0 until limit) {
                    val feature = features.optJSONObject(i) ?: continue
                    val props = feature.optJSONObject("properties") ?: JSONObject()
                    val geometry = feature.optJSONObject("geometry")

                    val id = feature.optString("id")
                        .ifBlank { props.optString("id") }
                        .ifBlank { "${source.name}-${UUID.randomUUID()}" }
                    val event = props.optString("event")
                        .ifBlank { props.optString("type") }
                        .ifBlank { props.optString("category") }
                        .ifBlank { if (source == IncidentSource.NWS_ALERT) "Weather Alert" else "Incident" }
                    val title = props.optString("headline")
                        .ifBlank { props.optString("title") }
                        .ifBlank { props.optString("name") }
                        .ifBlank { event }
                    val severity = IncidentSeverity.fromNws(
                        props.optString("severity").ifBlank { props.optString("priority") },
                    )
                    val area = props.optString("areaDesc")
                        .ifBlank { props.optString("address") }
                        .ifBlank { props.optString("location") }
                        .ifBlank { "Regional area" }
                    val instruction = props.optString("instruction")
                        .ifBlank { props.optString("description") }
                        .trim()
                        .take(520)
                    val expires = props.optString("expires")
                        .ifBlank { props.optString("timestamp") }

                    val center = extractCenterPoint(geometry)
                    val enrichedProps = JSONObject().apply {
                        put("id", id)
                        put("title", event)
                        put("severity", severity.name)
                        put("source", source.name)
                    }

                    if (geometry != null) {
                        val geomType = geometry.optString("type")
                        val mapFeature = JSONObject().apply {
                            put("type", "Feature")
                            put("geometry", geometry)
                            put("properties", enrichedProps)
                        }
                        if (geomType.equals("Polygon", true) || geomType.equals("MultiPolygon", true)) {
                            polygonFeatures.put(mapFeature)
                            if (center != null) {
                                pointFeatures.put(
                                    JSONObject().apply {
                                        put("type", "Feature")
                                        put(
                                            "geometry",
                                            JSONObject().apply {
                                                put("type", "Point")
                                                put("coordinates", JSONArray().put(center.longitude).put(center.latitude))
                                            },
                                        )
                                        put("properties", enrichedProps)
                                    },
                                )
                            }
                        } else if (geomType.equals("Point", true)) {
                            pointFeatures.put(mapFeature)
                        }
                    }

                    incidents.add(
                        MapIncident(
                            id = id,
                            title = title,
                            event = event,
                            severity = severity,
                            areaDesc = area,
                            headline = title,
                            instruction = instruction,
                            expiresAt = expires,
                            source = source,
                            centerPoint = center,
                            rawFeatureGeoJson = geometry?.toString(),
                        ),
                    )
                }

                // Sort extreme/severe first
                val sorted = incidents.sortedBy { it.severity.ordinal }

                val polyCollection = JSONObject().apply {
                    put("type", "FeatureCollection")
                    put("features", polygonFeatures)
                }.toString()

                val pointCollection = JSONObject().apply {
                    put("type", "FeatureCollection")
                    put("features", pointFeatures)
                }.toString()

                IncidentSyncResult.Success(
                    incidents = sorted,
                    polygonFeatureCollectionJson = polyCollection,
                    pointFeatureCollectionJson = pointCollection,
                )
            }
        } catch (t: Throwable) {
            IncidentSyncResult.Error(t.localizedMessage ?: "Failed to load ${source.label}")
        }
    }

    private fun extractCenterPoint(geometry: JSONObject?): MapPoint? {
        if (geometry == null) return null
        return runCatching {
            when (geometry.optString("type")) {
                "Point" -> {
                    val coords = geometry.optJSONArray("coordinates") ?: return null
                    val lon = coords.getDouble(0)
                    val lat = coords.getDouble(1)
                    if (lat in -90.0..90.0 && lon in -180.0..180.0) MapPoint(lat, lon) else null
                }
                "Polygon" -> {
                    val ring = geometry.optJSONArray("coordinates")?.optJSONArray(0) ?: return null
                    centroidOfRing(ring)
                }
                "MultiPolygon" -> {
                    val ring = geometry.optJSONArray("coordinates")
                        ?.optJSONArray(0)
                        ?.optJSONArray(0) ?: return null
                    centroidOfRing(ring)
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun centroidOfRing(ring: JSONArray): MapPoint? {
        var latSum = 0.0
        var lonSum = 0.0
        var count = 0
        for (i in 0 until ring.length()) {
            val pt = ring.optJSONArray(i) ?: continue
            val lon = pt.optDouble(0)
            val lat = pt.optDouble(1)
            if (!lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0) {
                latSum += lat
                lonSum += lon
                count++
            }
        }
        return if (count > 0) MapPoint(latSum / count, lonSum / count) else null
    }
}
