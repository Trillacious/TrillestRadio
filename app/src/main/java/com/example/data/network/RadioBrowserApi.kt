package com.example.data.network

import com.example.data.model.RadioBrowserStationDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface RadioBrowserApi {

    @GET("json/stations/search")
    suspend fun searchByTag(
        @Query("tag") tag: String,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 35,
    ): List<RadioBrowserStationDto>

    @GET("json/stations/search")
    suspend fun searchByName(
        @Query("name") name: String,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 40,
    ): List<RadioBrowserStationDto>

    @GET("json/url/{stationUuid}")
    suspend fun registerClick(
        @Path("stationUuid") stationUuid: String,
    ): Map<String, Any?>

    companion object {
        val MIRROR_BASE_URLS = listOf(
            "https://de1.api.radio-browser.info/",
            "https://nl1.api.radio-browser.info/",
            "https://fi1.api.radio-browser.info/",
        )
    }
}
