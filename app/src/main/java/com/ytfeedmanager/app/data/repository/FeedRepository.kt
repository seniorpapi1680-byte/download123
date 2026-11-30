package com.ytfeedmanager.app.data.repository

import android.net.Uri
import com.ytfeedmanager.app.data.local.FeedDao
import com.ytfeedmanager.app.data.local.FeedItemEntity
import com.ytfeedmanager.app.data.local.LocalVideoEntity
import com.ytfeedmanager.app.data.remote.YouTubeOEmbedClient
import com.ytfeedmanager.app.data.storage.LocalVideoManager
import com.ytfeedmanager.app.util.YouTubeLinkParser
import kotlinx.coroutines.flow.Flow

class FeedRepository(
    private val dao: FeedDao,
    private val localVideoManager: LocalVideoManager
) {
    val allFeedItems: Flow<List<FeedItemEntity>> = dao.observeAllFeedItems()
    val shortsFeedItems: Flow<List<FeedItemEntity>> = dao.observeShortsFeedItems()
    val allLocalVideos: Flow<List<LocalVideoEntity>> = dao.observeAllLocalVideos()
    val shortsLocalVideos: Flow<List<LocalVideoEntity>> = dao.observeShortsLocalVideos()

    suspend fun addSharedLink(
        rawUrl: String,
        category: String = "General"
    ): FeedItemEntity {
        val parsed = YouTubeLinkParser.parse(rawUrl)
        val oEmbed = YouTubeOEmbedClient.fetchMetadata(parsed.normalizedUrl)

        val entity = FeedItemEntity(
            url = parsed.normalizedUrl,
            title = oEmbed?.title ?: parsed.suggestedTitle,
            thumbnailUrl = oEmbed?.thumbnailUrl,
            category = category,
            isShort = parsed.isShort,
            isShortAmbiguous = parsed.isAmbiguous,
            addedAtMillis = System.currentTimeMillis()
        )
        val id = dao.insertFeedItem(entity)
        return entity.copy(id = id)
    }

    suspend fun updateFeedItemClassification(
        item: FeedItemEntity,
        isShort: Boolean,
        category: String
    ) {
        dao.updateFeedItem(
            item.copy(
                isShort = isShort,
                isShortAmbiguous = false,
                category = category
            )
        )
    }

    suspend fun deleteFeedItem(item: FeedItemEntity) {
        dao.deleteFeedItem(item)
    }

    suspend fun refreshAllLinkMetadata(): Int {
        val currentItems = dao.getAllFeedItemsOnce()
        var updatedCount = 0
        for (item in currentItems) {
            val meta = YouTubeOEmbedClient.fetchMetadata(item.url)
            if (meta != null && (meta.title != null || meta.thumbnailUrl != null)) {
                dao.updateFeedItem(
                    item.copy(
                        title = meta.title ?: item.title,
                        thumbnailUrl = meta.thumbnailUrl ?: item.thumbnailUrl
                    )
                )
                updatedCount++
            }
        }
        return updatedCount
    }

    suspend fun importLocalVideos(
        uris: List<Uri>,
        isShort: Boolean,
        category: String
    ): Int {
        var importedCount = 0
        for (uri in uris) {
            val copied = localVideoManager.copyVideoUriToManagedFolder(uri, isShort = isShort)
            if (copied != null) {
                dao.insertLocalVideo(
                    LocalVideoEntity(
                        displayName = copied.displayName,
                        folderName = copied.folderName,
                        mediaUri = copied.mediaUri.toString(),
                        relativePath = copied.relativePath,
                        sizeBytes = copied.sizeBytes,
                        durationMs = copied.durationMs,
                        category = category,
                        isShort = isShort,
                        addedAtMillis = System.currentTimeMillis()
                    )
                )
                importedCount++
            }
        }
        return importedCount
    }

    suspend fun deleteSelectedLocalVideos(videos: List<LocalVideoEntity>) {
        for (video in videos) {
            localVideoManager.deleteManagedFile(video.mediaUri)
        }
        dao.deleteLocalVideos(videos)
    }

    suspend fun deleteLocalVideosByFolder(folderName: String) {
        localVideoManager.deleteManagedFilesInFolder(folderName)
        dao.deleteLocalVideosByFolder(folderName)
    }

    suspend fun deleteAllManagedData() {
        localVideoManager.deleteManagedFilesInFolder(null)
        dao.deleteAllLocalVideos()
        dao.deleteAllFeedItems()
    }
}
