package com.trillai.trillestradio.data.model

enum class IncidentSeverity(val label: String) {
    EXTREME("Extreme"),
    SEVERE("Severe"),
    MODERATE("Moderate"),
    MINOR("Minor"),
    INFO("Advisory"),
    ;

    companion object {
        fun fromNws(raw: String?): IncidentSeverity = when (raw?.trim()?.lowercase()) {
            "extreme" -> EXTREME
            "severe" -> SEVERE
            "moderate" -> MODERATE
            "minor" -> MINOR
            else -> INFO
        }
    }
}

enum class IncidentSource(val label: String) {
    NWS_ALERT("NWS Weather Alert"),
    CUSTOM_GEOJSON("Custom GeoJSON"),
}

data class MapPoint(
    val latitude: Double,
    val longitude: Double,
)

data class MapIncident(
    val id: String,
    val title: String,
    val event: String,
    val severity: IncidentSeverity,
    val areaDesc: String,
    val headline: String,
    val instruction: String,
    val expiresAt: String,
    val source: IncidentSource,
    val centerPoint: MapPoint? = null,
    val rawFeatureGeoJson: String? = null,
)
