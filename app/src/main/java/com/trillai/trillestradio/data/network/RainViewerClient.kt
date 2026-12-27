package com.trillai.trillestradio.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class RadarFrame(
    val timestampEpochSec: Long,
    val path: String,
) {
    fun buildTileUrl(host: String): String =
        "${host.trimEnd('/')}$path/256/{z}/{x}/{y}/2/1_1.png"
}

data class RadarTimelineResult(
    val host: String,
    val frames: List<RadarFrame>,
    val error: String? = null,
)

/**
 * Free RainViewer public weather radar client (`https://api.rainviewer.com/public/weather-maps.json`).
 * Zero API key required. Produces standard XYZ raster tile URLs for MapLibre RasterSource.
 */
class RainViewerClient(
    private val httpClient: OkHttpClient,
) {
    companion object {
        private const val MAPS_ENDPOINT = "https://api.rainviewer.com/public/weather-maps.json"
    }

    suspend fun fetchRadarTimeline(): RadarTimelineResult = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(MAPS_ENDPOINT)
            .header("User-Agent", "TrillNeighborhoodInformerAndroid/3.0 (RainViewerRadar)")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use RadarTimelineResult(
                        host = "",
                        frames = emptyList(),
                        error = "RainViewer HTTP ${resp.code}",
                    )
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val host = json.optString("host").ifBlank { "https://tilecache.rainviewer.com" }
                val past = json.optJSONObject("radar")?.optJSONArray("past")
                val frames = mutableListOf<RadarFrame>()
                if (past != null) {
                    for (i in 0 until past.length()) {
                        val item = past.optJSONObject(i) ?: continue
                        val time = item.optLong("time", 0L)
                        val path = item.optString("path")
                        if (time > 0L && path.isNotBlank()) {
                            frames.add(RadarFrame(timestampEpochSec = time, path = path))
                        }
                    }
                }
                RadarTimelineResult(
                    host = host,
                    frames = frames.sortedBy { it.timestampEpochSec },
                )
            }
        }.getOrElse { err ->
            RadarTimelineResult(
                host = "",
                frames = emptyList(),
                error = err.localizedMessage ?: "Radar unavailable",
            )
        }
    }
}
