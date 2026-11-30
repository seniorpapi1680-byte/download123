package com.ytfeedmanager.app.data.storage

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class CopiedVideoResult(
    val displayName: String,
    val folderName: String,
    val mediaUri: Uri,
    val relativePath: String,
    val sizeBytes: Long,
    val durationMs: Long
)

/**
 * Gestiona archivos de video locales dentro de:
 * Movies/YouTube Feed/Videos/
 * Movies/YouTube Feed/Shorts/
 * utilizando Storage Access Framework (URIs seleccionados) y MediaStore.
 */
class LocalVideoManager(private val context: Context) {

    companion object {
        const val ROOT_FOLDER = "YouTube Feed"
        const val FOLDER_VIDEOS = "Videos"
        const val FOLDER_SHORTS = "Shorts"
        val BASE_REL_PATH = "${Environment.DIRECTORY_MOVIES}/$ROOT_FOLDER"
    }

    fun targetRelativePath(isShort: Boolean): String {
        val sub = if (isShort) FOLDER_SHORTS else FOLDER_VIDEOS
        return "$BASE_REL_PATH/$sub/"
    }

    suspend fun copyVideoUriToManagedFolder(
        sourceUri: Uri,
        isShort: Boolean
    ): CopiedVideoResult? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val folderName = if (isShort) FOLDER_SHORTS else FOLDER_VIDEOS
        val relPath = targetRelativePath(isShort)

        val originalName = queryDisplayName(resolver, sourceUri)
            ?: "video_${System.currentTimeMillis()}.mp4"
        val sanitizedName = sanitizeFileName(originalName)

        val mimeType = resolver.getType(sourceUri)?.takeIf { it.startsWith("video/") }
            ?: guessMimeType(sanitizedName)

        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, sanitizedName)
            put(MediaStore.Video.Media.MIME_TYPE, mimeType)
            put(MediaStore.Video.Media.RELATIVE_PATH, relPath)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val collectionUri = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val destUri = resolver.insert(collectionUri, contentValues) ?: return@withContext null

        var totalBytes = 0L
        try {
            resolver.openInputStream(sourceUri)?.use { input ->
                resolver.openOutputStream(destUri, "w")?.use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            } ?: run {
                resolver.delete(destUri, null, null)
                return@withContext null
            }

            val publishedValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(destUri, publishedValues, null, null)

            val durationMs = extractDurationMs(context, destUri)
            val actualSize = querySizeBytes(resolver, destUri).takeIf { it > 0 } ?: totalBytes

            CopiedVideoResult(
                displayName = sanitizedName,
                folderName = folderName,
                mediaUri = destUri,
                relativePath = relPath,
                sizeBytes = actualSize,
                durationMs = durationMs
            )
        } catch (_: Exception) {
            resolver.delete(destUri, null, null)
            null
        }
    }

    suspend fun deleteManagedFile(mediaUriString: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val uri = Uri.parse(mediaUriString)
            if (!isManagedUri(uri)) return@withContext false
            context.contentResolver.delete(uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Borra únicamente los archivos dentro de Movies/YouTube Feed/ (o su subcarpeta).
     * Nunca elimina archivos ajenos a la aplicación.
     */
    suspend fun deleteManagedFilesInFolder(folderName: String?): Int = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collectionUri = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val targetPath = if (folderName != null) "$BASE_REL_PATH/$folderName/" else "$BASE_REL_PATH/"

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.RELATIVE_PATH
        )

        var deletedCount = 0
        resolver.query(collectionUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val rel = cursor.getString(pathCol) ?: continue
                val normalizedRel = if (rel.endsWith("/")) rel else "$rel/"
                val matchesScope = if (folderName != null) {
                    normalizedRel == targetPath
                } else {
                    normalizedRel.startsWith("$BASE_REL_PATH/") || normalizedRel == BASE_REL_PATH
                }
                if (matchesScope) {
                    val id = cursor.getLong(idCol)
                    val itemUri = ContentUris.withAppendedId(collectionUri, id)
                    deletedCount += resolver.delete(itemUri, null, null)
                }
            }
        }
        deletedCount
    }

    private fun isManagedUri(uri: Uri): Boolean {
        val path = uri.path ?: return false
        return path.contains(ROOT_FOLDER) || uri.authority == MediaStore.AUTHORITY
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        if (uri.scheme == "content") {
            resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.let { File(it).name }
    }

    private fun querySizeBytes(resolver: ContentResolver, uri: Uri): Long {
        if (uri.scheme == "content") {
            resolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    if (idx >= 0) return c.getLong(idx)
                }
            }
        }
        return 0L
    }

    private fun extractDurationMs(ctx: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(ctx, uri)
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durStr?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._\- ]"), "_").trim()
        return if (cleaned.isBlank()) "video_${System.currentTimeMillis()}.mp4" else cleaned
    }

    private fun guessMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".mkv") -> "video/x-matroska"
            lower.endsWith(".webm") -> "video/webm"
            lower.endsWith(".3gp") -> "video/3gpp"
            lower.endsWith(".mov") -> "video/quicktime"
            else -> "video/mp4"
        }
    }
}
