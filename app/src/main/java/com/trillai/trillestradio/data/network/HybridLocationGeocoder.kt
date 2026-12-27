package com.trillai.trillestradio.data.network

import com.trillai.trillestradio.data.local.GeocodeCacheDao
import com.trillai.trillestradio.data.local.GeocodeCacheEntity
import com.trillai.trillestradio.data.repository.LocalAgenciesData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.Locale

data class ResolvedLocation(
    val queryLabel: String,
    val latitude: Double,
    val longitude: Double,
    val osmDisplayName: String,
    val source: String, // "LOCAL" | "CACHE" | "NOMINATIM" | "ROAD_FALLBACK"
    val isRoadFallback: Boolean = false,
    val possibleMatchedAddress: String = "",
)

private data class LocalLandmark(
    val keywords: List<String>,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val context: String,
)

/**
 * Extracts locations from radio transcripts and resolves them via:
 * 1) Verified built-in Bradley County / Cleveland, TN landmark & agency index (instant, offline)
 * 2) Room GeocodeCache table
 * 3) Rate-limited (1 req/sec), bounded OpenStreetMap Nominatim API with custom User-Agent
 */
class HybridLocationGeocoder(
    private val httpClient: OkHttpClient,
    private val cacheDao: GeocodeCacheDao,
) {
    private val nominatimMutex = Mutex()
    private var lastNominatimRequestMs = 0L

    private val localLandmarks: List<LocalLandmark> = listOf(
        LocalLandmark(
            keywords = listOf("cleveland police", "cleveland pd", "church street", "100 church"),
            label = "Cleveland City Police",
            latitude = 35.15949,
            longitude = -84.87428,
            context = "100 Church St NE, Cleveland, TN 37311",
        ),
        LocalLandmark(
            keywords = listOf("bradley sheriff", "cleveland sheriff", "sheriff's office, cleveland", "blythe ave", "blythe avenue", "2290 blythe"),
            label = "Bradley County Sheriff's Office",
            latitude = 35.13334,
            longitude = -84.88323,
            context = "2290 Blythe Ave SE, Cleveland, TN 37311",
        ),
        LocalLandmark(
            keywords = listOf("bradley county courthouse", "cleveland courthouse", "155 n ocoee", "155 broad street"),
            label = "Bradley County Courthouse",
            latitude = 35.1606,
            longitude = -84.8765,
            context = "155 N Ocoee St, Cleveland, TN",
        ),
        LocalLandmark(
            keywords = listOf("lee university", "lee u"),
            label = "Lee University",
            latitude = 35.1595,
            longitude = -84.8719,
            context = "1120 N Ocoee St, Cleveland, TN",
        ),
        LocalLandmark(
            keywords = listOf("tennova", "westside drive", "westside dr", "bradley medical"),
            label = "Tennova Healthcare Cleveland",
            latitude = 35.1943,
            longitude = -84.8811,
            context = "2800 Westside Dr NW, Cleveland, TN",
        ),
        LocalLandmark(
            keywords = listOf("ocoee st", "ocoee street", "north ocoee", "south ocoee"),
            label = "Ocoee Street",
            latitude = 35.1660,
            longitude = -84.8732,
            context = "Cleveland, TN (US-11 / Ocoee corridor)",
        ),
        LocalLandmark(
            keywords = listOf("keith street", "keith st"),
            label = "Keith Street",
            latitude = 35.1748,
            longitude = -84.8887,
            context = "Cleveland, TN (Keith St corridor)",
        ),
        LocalLandmark(
            keywords = listOf("paul huff", "paul huff parkway", "paul huff pkwy"),
            label = "Paul Huff Parkway",
            latitude = 35.2072,
            longitude = -84.8895,
            context = "Cleveland, TN (Exit 27 corridor)",
        ),
        LocalLandmark(
            keywords = listOf("exit 27"),
            label = "I-75 Exit 27",
            latitude = 35.2095,
            longitude = -84.8975,
            context = "I-75 at Paul Huff Pkwy, Cleveland, TN",
        ),
        LocalLandmark(
            keywords = listOf("exit 25", "25th street", "25th st"),
            label = "I-75 Exit 25",
            latitude = 35.1835,
            longitude = -84.9045,
            context = "I-75 at 25th St NW, Cleveland, TN",
        ),
        LocalLandmark(
            keywords = listOf("exit 20", "apd-40", "apd 40", "us-74"),
            label = "I-75 Exit 20 / APD-40",
            latitude = 35.1270,
            longitude = -84.9180,
            context = "I-75 at APD-40 / US-74, Cleveland, TN",
        ),
        LocalLandmark(
            keywords = listOf("georgetown", "georgetown road", "georgetown rd"),
            label = "Georgetown Rd",
            latitude = 35.1848,
            longitude = -84.9380,
            context = "Georgetown / NW Bradley County, TN",
        ),
        LocalLandmark(
            keywords = listOf("charleston"),
            label = "Charleston, TN",
            latitude = 35.2873,
            longitude = -84.7583,
            context = "North Bradley County, TN",
        ),
        LocalLandmark(
            keywords = listOf("mcdonald"),
            label = "McDonald, TN",
            latitude = 35.1187,
            longitude = -84.9772,
            context = "West Bradley County, TN",
        ),
    )

    private val streetSuffixes = "st|street|ave|avenue|rd|road|dr|drive|blvd|boulevard|ln|lane|pkwy|parkway|hwy|highway|ct|court|way"

    private val intersectionRegex = Regex(
        "\\b([A-Za-z0-9]{2,20}(?:\\s+[A-Za-z0-9]{2,18})?\\s+(?:$streetSuffixes))\\s+(?:and|&|at|/)\\s+([A-Za-z0-9]{2,20}(?:\\s+[A-Za-z0-9]{2,18})?\\s+(?:$streetSuffixes))\\b",
        RegexOption.IGNORE_CASE,
    )

    private val addressRegex = Regex(
        "\\b(\\d{2,5}\\s+(?:[NSEW]\\.?\\s+)?[A-Za-z][A-Za-z0-9]{1,18}(?:\\s+[A-Za-z0-9]{1,16})?\\s+(?:$streetSuffixes))\\b",
        RegexOption.IGNORE_CASE,
    )

    private val corridorRegex = Regex(
        "\\b(?:at|on|near|by|around)\\s+((?:[NSEW]\\.?\\s+)?[A-Za-z][A-Za-z0-9]{2,18}(?:\\s+[A-Za-z0-9]{2,16})?\\s+(?:$streetSuffixes))\\b",
        RegexOption.IGNORE_CASE,
    )

    private val highwayRegex = Regex(
        "\\b(I-75(?:\\s+(?:north|south|NB|SB|exit\\s+\\d{1,3}))?|US-?(?:11|64|74)|TN-?(?:60|74|312)|Highway\\s+\\d{1,3})\\b",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Attempts to extract and geocode a single high-confidence location from a normalized transcript.
     */
    suspend fun resolveFromTranscript(text: String): ResolvedLocation? = withContext(Dispatchers.IO) {
        val lower = text.lowercase(Locale.US)

        // 1. Check verified local Bradley County / Cleveland landmark index first (instant, offline)
        for (landmark in localLandmarks) {
            if (landmark.keywords.any { kw -> lower.contains(kw) }) {
                return@withContext ResolvedLocation(
                    queryLabel = landmark.label,
                    latitude = landmark.latitude,
                    longitude = landmark.longitude,
                    osmDisplayName = landmark.context,
                    source = "LOCAL",
                )
            }
        }

        // 2. Extract candidate street/intersection/address/highway from transcript text
        val candidate = extractCandidateQuery(text) ?: return@withContext null
        val cacheKey = candidate.lowercase(Locale.US).replace(Regex("\\s+"), " ").trim()

        // 3. Check persistent Room geocode cache before calling Nominatim
        cacheDao.get(cacheKey)?.let { cached ->
            return@withContext ResolvedLocation(
                queryLabel = cached.label,
                latitude = cached.latitude,
                longitude = cached.longitude,
                osmDisplayName = cached.osmDisplayName,
                source = "CACHE",
                isRoadFallback = false,
                possibleMatchedAddress = "",
            )
        }

        // 4. Rate-limited, bounded OSM Nominatim fallback (<= 1 req/sec, custom User-Agent).
        // If a numbered address cannot be resolved, try its street rather than dropping the pin.
        val exact = queryNominatimBounded(candidate, cacheKey)
        if (exact != null) return@withContext exact
        val road = roadCandidate(candidate) ?: return@withContext null
        if (road == candidate) return@withContext null
        return@withContext queryNominatimBounded(
            candidate = road,
            cacheKey = "$cacheKey:road",
            roadFallback = true,
        )
    }

    private fun roadCandidate(candidate: String): String? {
        val withoutHouseNumber = candidate.replace(Regex("^\\d{2,5}\\s+"), "").trim()
        return withoutHouseNumber.takeIf { it.isNotBlank() && it != candidate }
    }

    fun extractCandidateQuery(text: String): String? {
        intersectionRegex.find(text)?.let { m ->
            return "${m.groupValues[1].trim()} & ${m.groupValues[2].trim()}"
        }
        addressRegex.find(text)?.let { m ->
            return m.groupValues[1].trim()
        }
        corridorRegex.find(text)?.let { m ->
            return m.groupValues[1].trim()
        }
        highwayRegex.find(text)?.let { m ->
            return m.groupValues[1].trim()
        }
        return null
    }

    private suspend fun queryNominatimBounded(
        candidate: String,
        cacheKey: String,
        roadFallback: Boolean = false,
    ): ResolvedLocation? = nominatimMutex.withLock {
        cacheDao.get(cacheKey)?.let { cached ->
            return@withLock ResolvedLocation(
                queryLabel = cached.label,
                latitude = cached.latitude,
                longitude = cached.longitude,
                osmDisplayName = cached.osmDisplayName,
                source = if (roadFallback) "ROAD_FALLBACK" else "CACHE",
                isRoadFallback = roadFallback,
                possibleMatchedAddress = if (roadFallback) cached.osmDisplayName else "",
            )
        }
        val now = System.currentTimeMillis()
        val elapsed = now - lastNominatimRequestMs
        if (elapsed < 1_100L) {
            delay(1_100L - elapsed)
        }
        lastNominatimRequestMs = System.currentTimeMillis()

        val searchQuery = "$candidate, Cleveland, Bradley County, TN"
        val url = "https://nominatim.openstreetmap.org/search".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", searchQuery)
            ?.addQueryParameter("format", "jsonv2")
            ?.addQueryParameter("limit", "1")
            ?.addQueryParameter("viewbox", LocalAgenciesData.BRADLEY_VIEWBOX)
            ?.addQueryParameter("bounded", "1")
            ?.build() ?: return@withLock null

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "TrillNeighborhoodInformerAndroid/1.0 (ClevelandTNScanner)")
            .header("Accept", "application/json")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                if (arr.length() == 0) return@use null
                val first = arr.getJSONObject(0)
                val lat = first.optString("lat").toDoubleOrNull() ?: return@use null
                val lon = first.optString("lon").toDoubleOrNull() ?: return@use null
                val displayName = first.optString("display_name")

                cacheDao.upsert(
                    GeocodeCacheEntity(
                        normalizedQuery = cacheKey,
                        label = candidate,
                        latitude = lat,
                        longitude = lon,
                        osmDisplayName = displayName,
                        cachedAtMs = System.currentTimeMillis(),
                    ),
                )

                ResolvedLocation(
                    queryLabel = candidate,
                    latitude = lat,
                    longitude = lon,
                    osmDisplayName = displayName,
                    source = if (roadFallback) "ROAD_FALLBACK" else "NOMINATIM",
                    isRoadFallback = roadFallback,
                    possibleMatchedAddress = if (roadFallback) displayName else "",
                )
            }
        }.getOrNull()
    }
}
