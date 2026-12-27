package com.trillai.trillestradio.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.trillai.trillestradio.data.model.FeedCategory
import com.trillai.trillestradio.data.model.FeedSourceType
import com.trillai.trillestradio.data.model.ScannerFeed

@Entity(tableName = "scanner_feeds")
data class FeedEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val category: String,
    val isHls: Boolean,
    val sourceType: String,
    val country: String,
    val countryCode: String,
    val state: String,
    val tags: String,
    val codec: String,
    val bitrateKbps: Int,
    val clickCount: Int,
    val votes: Int,
    val isOnline: Boolean,
    val isFavorite: Boolean,
    val isCustom: Boolean,
    val homepageUrl: String,
    val latitude: Double?,
    val longitude: Double?,
    val lastPlayedAt: Long,
    val cachedAt: Long,
) {
    fun toDomain(): ScannerFeed = ScannerFeed(
        id = id,
        name = name,
        streamUrl = streamUrl,
        category = FeedCategory.fromKey(category),
        isHls = isHls,
        sourceType = FeedSourceType.fromKey(sourceType),
        country = country,
        countryCode = countryCode,
        state = state,
        tags = tags,
        codec = codec,
        bitrateKbps = bitrateKbps,
        clickCount = clickCount,
        votes = votes,
        isOnline = isOnline,
        isFavorite = isFavorite,
        isCustom = isCustom,
        homepageUrl = homepageUrl,
        latitude = latitude,
        longitude = longitude,
        lastPlayedAt = lastPlayedAt,
    )

    companion object {
        fun fromDomain(feed: ScannerFeed, cachedAt: Long = System.currentTimeMillis()): FeedEntity =
            FeedEntity(
                id = feed.id,
                name = feed.name,
                streamUrl = feed.streamUrl,
                category = feed.category.name,
                isHls = feed.isHls,
                sourceType = feed.sourceType.name,
                country = feed.country,
                countryCode = feed.countryCode,
                state = feed.state,
                tags = feed.tags,
                codec = feed.codec,
                bitrateKbps = feed.bitrateKbps,
                clickCount = feed.clickCount,
                votes = feed.votes,
                isOnline = feed.isOnline,
                isFavorite = feed.isFavorite,
                isCustom = feed.isCustom,
                homepageUrl = feed.homepageUrl,
                latitude = feed.latitude,
                longitude = feed.longitude,
                lastPlayedAt = feed.lastPlayedAt,
                cachedAt = cachedAt,
            )
    }
}
