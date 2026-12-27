package com.example.data.model

enum class FeedSourceType {
    SELF_HOSTED,
    LOCAL_DIRECTORY,
    RADIO_BROWSER,
    CUSTOM,
    ;

    companion object {
        fun fromKey(key: String): FeedSourceType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: RADIO_BROWSER
    }
}

enum class FeedCategory(
    val label: String,
    val shortCode: String,
    val searchTags: List<String>,
) {
    ALL("All Live", "ALL", listOf("scanner", "police", "fire", "weather", "aviation", "atc")),
    HLS("HLS Only", "HLS", listOf("scanner", "police", "weather", "news", "aviation")),
    POLICE("Police", "PD", listOf("police", "scanner")),
    FIRE_EMS("Fire / EMS", "FD", listOf("fire", "ems", "emergency", "scanner")),
    WEATHER("Weather", "WX", listOf("weather", "noaa")),
    AVIATION("Aviation", "ATC", listOf("aviation", "atc", "air traffic")),
    RAIL_MARINE("Rail / Marine", "RM", listOf("railroad", "rail", "marine", "ais")),
    AMATEUR("Ham / Tech", "HAM", listOf("amateur", "ham radio", "shortwave", "sdr")),
    ;

    companion object {
        fun fromKey(key: String): FeedCategory =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: POLICE

        fun inferFromTagsAndName(name: String, tags: String): FeedCategory {
            val text = "$name $tags".lowercase()
            return when {
                text.contains("police") || text.contains("sheriff") || text.contains("dispatch") ||
                    text.contains("law enforcement") || text.contains("patrol") || text.contains("pd ") -> POLICE
                text.contains("fire") || text.contains("ems") || text.contains("rescue") ||
                    text.contains("ambulance") || text.contains("paramedic") || text.contains("fd ") -> FIRE_EMS
                text.contains("noaa") || text.contains("weather") || text.contains("wx") ||
                    text.contains("metar") || text.contains("storm") -> WEATHER
                text.contains("atc") || text.contains("aviation") || text.contains("tower") ||
                    text.contains("approach") || text.contains("airport") || text.contains("air traffic") -> AVIATION
                text.contains("rail") || text.contains("train") || text.contains("csx") ||
                    text.contains("bnsf") || text.contains("marine") || text.contains("coast guard") -> RAIL_MARINE
                text.contains("ham") || text.contains("amateur") || text.contains("repeater") ||
                    text.contains("sdr") || text.contains("shortwave") -> AMATEUR
                else -> POLICE
            }
        }
    }
}

data class ScannerFeed(
    val id: String,
    val name: String,
    val streamUrl: String,
    val category: FeedCategory,
    val isHls: Boolean = false,
    val sourceType: FeedSourceType = FeedSourceType.RADIO_BROWSER,
    val country: String = "",
    val countryCode: String = "",
    val state: String = "",
    val tags: String = "",
    val codec: String = "MP3",
    val bitrateKbps: Int = 0,
    val clickCount: Int = 0,
    val votes: Int = 0,
    val isOnline: Boolean = true,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val homepageUrl: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastPlayedAt: Long = 0L,
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0

    val locationLine: String
        get() = listOf(state.trim(), country.trim())
            .filter { it.isNotEmpty() }
            .joinToString(", ")
            .ifEmpty {
                when {
                    sourceType == FeedSourceType.SELF_HOSTED -> "Self-Hosted HLS Server"
                    isCustom -> "Custom Stream URL"
                    else -> "Public Broadcast"
                }
            }

    val technicalSpec: String
        get() = buildString {
            append(if (isHls) "HLS" else codec.ifBlank { "STREAM" }.uppercase())
            if (bitrateKbps > 0) {
                append(" · ")
                append(bitrateKbps)
                append("k")
            }
        }
}

fun isValidHttpUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    return (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)) &&
        !trimmed.contains(" ")
}

fun looksLikeHlsUrl(raw: String): Boolean {
    val lower = raw.lowercase()
    return lower.contains(".m3u8") || lower.contains("/hls/") || lower.contains("format=hls")
}
