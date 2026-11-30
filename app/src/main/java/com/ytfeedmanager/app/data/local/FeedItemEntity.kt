package com.ytfeedmanager.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feed_items")
data class FeedItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val category: String = "General",
    val isShort: Boolean = false,
    val isShortAmbiguous: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis()
)
