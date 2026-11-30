package com.ytfeedmanager.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedDao {

    @Query("SELECT * FROM feed_items ORDER BY addedAtMillis DESC")
    fun observeAllFeedItems(): Flow<List<FeedItemEntity>>

    @Query("SELECT * FROM feed_items WHERE isShort = 1 ORDER BY addedAtMillis DESC")
    fun observeShortsFeedItems(): Flow<List<FeedItemEntity>>

    @Query("SELECT * FROM feed_items")
    suspend fun getAllFeedItemsOnce(): List<FeedItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedItem(item: FeedItemEntity): Long

    @Update
    suspend fun updateFeedItem(item: FeedItemEntity)

    @Delete
    suspend fun deleteFeedItem(item: FeedItemEntity)

    @Query("DELETE FROM feed_items")
    suspend fun deleteAllFeedItems()

    @Query("SELECT * FROM local_videos ORDER BY addedAtMillis DESC")
    fun observeAllLocalVideos(): Flow<List<LocalVideoEntity>>

    @Query("SELECT * FROM local_videos WHERE isShort = 1 ORDER BY addedAtMillis DESC")
    fun observeShortsLocalVideos(): Flow<List<LocalVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalVideo(video: LocalVideoEntity): Long

    @Update
    suspend fun updateLocalVideo(video: LocalVideoEntity)

    @Delete
    suspend fun deleteLocalVideos(videos: List<LocalVideoEntity>)

    @Query("DELETE FROM local_videos WHERE folderName = :folderName")
    suspend fun deleteLocalVideosByFolder(folderName: String)

    @Query("DELETE FROM local_videos")
    suspend fun deleteAllLocalVideos()
}
