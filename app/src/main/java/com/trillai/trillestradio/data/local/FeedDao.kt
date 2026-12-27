package com.trillai.trillestradio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedDao {

    @Query(
        "SELECT * FROM scanner_feeds ORDER BY " +
            "CASE sourceType WHEN 'BROADCASTIFY' THEN 0 WHEN 'LOCAL_DIRECTORY' THEN 0 ELSE 1 END ASC, " +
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

    @Query("SELECT COUNT(*) FROM scanner_feeds")
    suspend fun count(): Int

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

    @Query("DELETE FROM scanner_feeds WHERE isCustom = 0 AND id != :clevelandId")
    suspend fun deleteOtherDirectoryFeeds(clevelandId: String)

    @Query("DELETE FROM scanner_feeds WHERE isCustom = 1 AND isHls = 0")
    suspend fun deleteNonHlsCustomFeeds()

    /** Removes legacy directory/self-hosted rows and any custom row that is not HLS. */
    @Query(
        "DELETE FROM scanner_feeds WHERE id != :clevelandId AND (" +
            "isCustom = 0 OR isHls = 0 OR sourceType IN ('SELF_HOSTED', 'RADIO_BROWSER') OR " +
            "(isCustom = 1 AND sourceType NOT IN ('CUSTOM', 'MANUAL_HLS')) OR " +
            "(streamUrl NOT LIKE '%m3u8%' AND streamUrl NOT LIKE '%/hls/%' AND streamUrl NOT LIKE '%format=hls%'))",
    )
    suspend fun purgeUnsupportedFeeds(clevelandId: String)

    @Query("UPDATE scanner_feeds SET name = :name WHERE id = :id")
    suspend fun updateName(id: String, name: String)
}
