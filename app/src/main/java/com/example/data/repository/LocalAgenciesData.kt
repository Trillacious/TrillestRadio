package com.example.data.repository

import com.example.data.model.FeedCategory
import com.example.data.model.FeedSourceType
import com.example.data.model.ScannerFeed

/**
 * Built-in local public safety directory entries with verified real-world coordinates.
 * Stream URLs stay empty until supplied/edited by the user (no fabricated/unauthorized URLs).
 */
object LocalAgenciesData {

    const val CLEVELAND_PD_ID = "local_cleveland_city_pd_tn"
    const val BRADLEY_SHERIFF_ID = "local_bradley_county_so_tn"

    const val BRADLEY_CENTER_LAT = 35.1595
    const val BRADLEY_CENTER_LON = -84.8765

    // Bounding box (left, top, right, bottom) for OSM Nominatim bias around Bradley County, TN
    const val BRADLEY_VIEWBOX = "-85.08,35.34,-84.62,34.98"

    fun seededAgencies(): List<ScannerFeed> = listOf(
        ScannerFeed(
            id = CLEVELAND_PD_ID,
            name = "Cleveland City Police",
            streamUrl = "",
            category = FeedCategory.POLICE,
            isHls = false,
            sourceType = FeedSourceType.LOCAL_DIRECTORY,
            country = "US",
            countryCode = "US",
            state = "Cleveland, TN (100 Church St NE)",
            tags = "local,bradley county,cleveland,police,dispatch,tennessee",
            codec = "SET URL",
            bitrateKbps = 0,
            isOnline = true,
            isFavorite = true,
            isCustom = false,
            homepageUrl = "https://www.clevelandtn.gov",
            latitude = 35.15949,
            longitude = -84.87428,
        ),
        ScannerFeed(
            id = BRADLEY_SHERIFF_ID,
            name = "Bradley County Sheriff's Office",
            streamUrl = "",
            category = FeedCategory.POLICE,
            isHls = false,
            sourceType = FeedSourceType.LOCAL_DIRECTORY,
            country = "US",
            countryCode = "US",
            state = "Cleveland, TN (2290 Blythe Ave SE)",
            tags = "local,bradley county,sheriff,police,dispatch,tennessee",
            codec = "SET URL",
            bitrateKbps = 0,
            isOnline = true,
            isFavorite = true,
            isCustom = false,
            homepageUrl = "https://www.bradleysheriff.com",
            latitude = 35.13334,
            longitude = -84.88323,
        ),
    )
}
