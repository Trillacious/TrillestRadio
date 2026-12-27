package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RadioBrowserStationDto(
    @Json(name = "stationuuid") val stationUuid: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "url_resolved") val urlResolved: String? = null,
    @Json(name = "homepage") val homepage: String? = null,
    @Json(name = "tags") val tags: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "countrycode") val countryCode: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "votes") val votes: Int? = 0,
    @Json(name = "codec") val codec: String? = null,
    @Json(name = "bitrate") val bitrate: Int? = 0,
    @Json(name = "hls") val hls: Int? = 0,
    @Json(name = "lastcheckok") val lastCheckOk: Int? = 0,
    @Json(name = "clickcount") val clickCount: Int? = 0,
    @Json(name = "geo_lat") val geoLat: Double? = null,
    @Json(name = "geo_long") val geoLong: Double? = null,
) {
    fun toDomain(categoryHint: FeedCategory? = null): ScannerFeed? {
        val id = stationUuid?.trim().orEmpty()
        val rawName = name?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
        val resolved = urlResolved?.trim()?.takeIf { isValidHttpUrl(it) }
            ?: url?.trim()?.takeIf { isValidHttpUrl(it) }
            ?: return null
        if (id.isEmpty() || rawName.isEmpty()) return null

        val rawTags = tags?.trim().orEmpty()
        val inferred = FeedCategory.inferFromTagsAndName(rawName, rawTags)
        val finalCategory = if (categoryHint != null && categoryHint != FeedCategory.ALL && categoryHint != FeedCategory.HLS) {
            categoryHint
        } else {
            inferred
        }
        val isHlsStream = (hls ?: 0) == 1 || looksLikeHlsUrl(resolved)
        val validLat = geoLat?.takeIf { it in -90.0..90.0 && it != 0.0 }
        val validLon = geoLong?.takeIf { it in -180.0..180.0 && it != 0.0 }

        return ScannerFeed(
            id = id,
            name = rawName,
            streamUrl = resolved,
            category = finalCategory,
            isHls = isHlsStream,
            sourceType = FeedSourceType.RADIO_BROWSER,
            country = country?.trim().orEmpty(),
            countryCode = countryCode?.trim().orEmpty(),
            state = state?.trim().orEmpty(),
            tags = rawTags,
            codec = codec?.trim()?.ifBlank { if (isHlsStream) "HLS" else "MP3" } ?: if (isHlsStream) "HLS" else "MP3",
            bitrateKbps = bitrate ?: 0,
            clickCount = clickCount ?: 0,
            votes = votes ?: 0,
            isOnline = (lastCheckOk ?: 0) == 1,
            homepageUrl = homepage?.trim().orEmpty(),
            latitude = validLat,
            longitude = validLon,
        )
    }
}
