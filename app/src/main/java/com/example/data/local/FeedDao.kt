package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedDao {

    @Query(
        "SELECT * FROM scanner_feeds ORDER BY " +
            "CASE sourceType WHEN 'LOCAL_DIRECTORY' THEN 0 WHEN 'SELF_HOSTED' THEN 1 ELSE 2 END ASC, " +
            "isHls DESC, isFavorite DESC, isCustom DESC, clickCount DESC, votes DESC",
    )
    fun observeAllFeeds(): Flow<List<FeedEntity>>

    @Query("SELECT * FROM scanner_feeds WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavorites(): Flow<List<FeedEntity>>

    @Query("SELECT * FROM scanner_feeds WHERE isCustom = 1 ORDER BY cachedAt DESC")
    fun observeCustomFeeds(): Flow<List<FeedEntity>>

    @Query("SELECT * FROM scanner_feeds WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentFeeds(): Flow<List<FeedEntity>>

    @Query("SELECT * FROM scanner_feeds WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FeedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(feed: FeedEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(feeds: List<FeedEntity>)

    @Query("UPDATE scanner_feeds SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("UPDATE scanner_feeds SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun markPlayed(id: String, timestamp: Long)

    @Query("UPDATE scanner_feeds SET streamUrl = :streamUrl, isHls = :isHls, codec = :codec, isOnline = :isOnline WHERE id = :id")
    suspend fun updateStreamUrl(id: String, streamUrl: String, isHls: Boolean, codec: String, isOnline: Boolean)

    @Query("DELETE FROM scanner_feeds WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM scanner_feeds WHERE sourceType = 'SELF_HOSTED' AND isFavorite = 0")
    suspend fun clearSelfHostedFeeds()

    @Query("DELETE FROM scanner_feeds WHERE isFavorite = 0 AND isCustom = 0 AND sourceType != 'LOCAL_DIRECTORY' AND lastPlayedAt = 0")
    suspend fun clearNonSavedCache()
}
