package com.trillai.trillestradio.data.repository

import com.trillai.trillestradio.BuildConfig
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.data.model.FeedSourceType
import com.trillai.trillestradio.data.model.ScannerFeed

/** The single built-in feed, plus Cleveland map reference coordinates. */
object LocalAgenciesData {

    const val CLEVELAND_PD_ID = "cleveland_tn_broadcastify_9119"
    val CLEVELAND_FEED_URL = BuildConfig.CLEVELAND_FEED_URL

    const val BRADLEY_CENTER_LAT = 35.1595
    const val BRADLEY_CENTER_LON = -84.8765

    // Bounding box (left, top, right, bottom) for OSM Nominatim bias around Bradley County, TN.
    const val BRADLEY_VIEWBOX = "-85.08,35.34,-84.62,34.98"

    fun clevelandFeed(): ScannerFeed = ScannerFeed(
        id = CLEVELAND_PD_ID,
        name = "Cleveland, TN · Broadcastify 9119",
        streamUrl = CLEVELAND_FEED_URL,
        category = FeedCategory.POLICE,
        isHls = true,
        sourceType = FeedSourceType.BROADCASTIFY,
        country = "US",
        countryCode = "US",
        state = "Cleveland, TN",
        tags = "cleveland,tn,bradley county,broadcastify,hls,scanner",
        codec = "HLS",
        bitrateKbps = 0,
        isOnline = true,
        isFavorite = true,
        isCustom = false,
        homepageUrl = "https://www.clevelandtn.gov",
        latitude = 35.15949,
        longitude = -84.87428,
    )

    fun seededAgencies(): List<ScannerFeed> = listOf(clevelandFeed())
}
