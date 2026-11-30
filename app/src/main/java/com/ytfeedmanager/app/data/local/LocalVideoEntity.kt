package com.ytfeedmanager.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_videos")
data class LocalVideoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val displayName: String,
    val folderName: String, // "Videos" o "Shorts" dentro de Movies/YouTube Feed/
    val mediaUri: String,
    val relativePath: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val category: String = "General",
    val isShort: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis()
)
