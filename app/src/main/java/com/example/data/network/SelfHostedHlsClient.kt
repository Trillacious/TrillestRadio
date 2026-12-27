package com.example.data.network

import com.example.data.model.FeedCategory
import com.example.data.model.FeedSourceType
import com.example.data.model.ScannerFeed
import com.example.data.model.isValidHttpUrl
import com.example.data.model.looksLikeHlsUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed class HlsManifestResult {
    data class Success(val feeds: List<ScannerFeed>, val mode: String) : HlsManifestResult()
    data class Error(val message: String) : HlsManifestResult()
}

class SelfHostedHlsClient(private val httpClient: OkHttpClient) {

    suspend fun fetchFeeds(serverUrl: String): HlsManifestResult = withContext(Dispatchers.IO) {
        val cleaned = serverUrl.trim()
        if (!isValidHttpUrl(cleaned)) {
            return@withContext HlsManifestResult.Error("Self-hosted HLS URL must start with http:// or https://")
        }

        // Direct .m3u8 playlist URL registers immediately as primary HLS channel
        if (cleaned.substringBefore("?").endsWith(".m3u8", ignoreCase = true)) {
            val label = cleaned
                .substringAfterLast("/")
                .substringBefore("?")
                .removeSuffix(".m3u8")
                .replace(Regex("[-_]"), " ")
                .ifBlank { "Primary HLS Channel" }
                .replaceFirstChar { it.uppercase() }

            val directFeed = ScannerFeed(
                id = "self-direct-${cleaned.hashCode().toUInt()}",
                name = label,
                streamUrl = cleaned,
                category = FeedCategory.inferFromTagsAndName(label, "hls police scanner"),
                isHls = true,
                sourceType = FeedSourceType.SELF_HOSTED,
                state = "Self-Hosted HLS",
                tags = "hls,self-hosted,primary",
                codec = "HLS",
                bitrateKbps = 0,
                isOnline = true,
                isFavorite = false,
                isCustom = false,
            )
            return@withContext HlsManifestResult.Success(listOf(directFeed), "Direct HLS Stream")
        }

        try {
            val req = Request.Builder()
                .url(cleaned)
                .header("Accept", "application/json, application/vnd.apple.mpegurl, text/plain")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext HlsManifestResult.Error("HLS server returned HTTP ${resp.code}")
                }
                val body = resp.body?.string()?.trim().orEmpty()
                if (body.isEmpty()) {
                    return@withContext HlsManifestResult.Error("HLS server returned an empty response")
                }

                // If server returns an M3U playlist directly without .m3u8 extension
                if (body.startsWith("#EXTM3U", ignoreCase = true)) {
                    val directFeed = ScannerFeed(
                        id = "self-m3u-${cleaned.hashCode().toUInt()}",
                        name = "Self-Hosted HLS Master",
                        streamUrl = cleaned,
                        category = FeedCategory.POLICE,
                        isHls = true,
                        sourceType = FeedSourceType.SELF_HOSTED,
                        state = "Self-Hosted HLS",
                        tags = "hls,self-hosted,m3u8",
                        codec = "HLS",
                        isOnline = true,
                    )
                    return@withContext HlsManifestResult.Success(listOf(directFeed), "M3U8 Master Playlist")
                }

                val array: JSONArray = when {
                    body.startsWith("[") -> JSONArray(body)
                    body.startsWith("{") -> {
                        val obj = JSONObject(body)
                        obj.optJSONArray("feeds")
                            ?: obj.optJSONArray("streams")
                            ?: obj.optJSONArray("channels")
                            ?: obj.optJSONArray("items")
                            ?: JSONArray().also {
                                if (obj.has("url") || obj.has("streamUrl") || obj.has("hlsUrl")) {
                                    it.put(obj)
                                }
                            }
                    }
                    else -> return@withContext HlsManifestResult.Error(
                        "Expected an .m3u8 stream or JSON feed manifest array.",
                    )
                }

                val baseOrigin = cleaned.substringBeforeLast("/") + "/"
                val parsed = mutableListOf<ScannerFeed>()
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val rawUrl = item.optString("streamUrl")
                        .ifBlank { item.optString("hlsUrl") }
                        .ifBlank { item.optString("url") }
                        .trim()
                    if (rawUrl.isEmpty()) continue
                    val resolvedUrl = if (isValidHttpUrl(rawUrl)) {
                        rawUrl
                    } else if (!rawUrl.contains(":")) {
                        baseOrigin + rawUrl.removePrefix("/")
                    } else {
                        continue
                    }

                    val name = item.optString("name")
                        .ifBlank { item.optString("title") }
                        .ifBlank { "HLS Channel ${i + 1}" }
                        .trim()
                    val tags = item.optString("tags", "hls,self-hosted")
                    val categoryStr = item.optString("category")
                    val category = if (categoryStr.isNotBlank()) {
                        FeedCategory.fromKey(categoryStr)
                    } else {
                        FeedCategory.inferFromTagsAndName(name, tags)
                    }
                    val lat = listOf("lat", "latitude", "geo_lat")
                        .firstNotNullOfOrNull { k -> item.optDouble(k).takeIf { !it.isNaN() && it in -90.0..90.0 && it != 0.0 } }
                    val lon = listOf("lon", "lng", "longitude", "geo_long")
                        .firstNotNullOfOrNull { k -> item.optDouble(k).takeIf { !it.isNaN() && it in -180.0..180.0 && it != 0.0 } }

                    parsed.add(
                        ScannerFeed(
                            id = item.optString("id").ifBlank { "self-${UUID.nameUUIDFromBytes(resolvedUrl.toByteArray())}" },
                            name = name,
                            streamUrl = resolvedUrl,
                            category = if (category == FeedCategory.ALL || category == FeedCategory.HLS) FeedCategory.POLICE else category,
                            isHls = looksLikeHlsUrl(resolvedUrl) || item.optBoolean("hls", true),
                            sourceType = FeedSourceType.SELF_HOSTED,
                            country = item.optString("country"),
                            state = item.optString("state").ifBlank { item.optString("location") },
                            tags = tags,
                            codec = item.optString("codec").ifBlank { if (looksLikeHlsUrl(resolvedUrl)) "HLS" else "MP3" },
                            bitrateKbps = item.optInt("bitrate", 0),
                            isOnline = item.optBoolean("online", true),
                            latitude = lat,
                            longitude = lon,
                        ),
                    )
                }

                if (parsed.isEmpty()) {
                    HlsManifestResult.Error("No valid http/https streams found in manifest.")
                } else {
                    HlsManifestResult.Success(parsed, "Self-Hosted JSON Manifest")
                }
            }
        } catch (t: Throwable) {
            HlsManifestResult.Error(t.localizedMessage ?: "Failed to connect to self-hosted HLS server.")
        }
    }
}
