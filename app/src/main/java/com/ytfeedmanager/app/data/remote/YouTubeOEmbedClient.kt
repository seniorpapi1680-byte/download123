package com.ytfeedmanager.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OEmbedMetadata(
    val title: String?,
    val thumbnailUrl: String?
)

/**
 * Consulta únicamente el endpoint público oficial oEmbed de YouTube para obtener
 * título y miniatura cuando el usuario comparte un enlace o pulsa Actualizar.
 * No realiza scraping ni extrae flujos de video.
 */
object YouTubeOEmbedClient {

    suspend fun fetchMetadata(videoUrl: String): OEmbedMetadata? = withContext(Dispatchers.IO) {
        return@withContext try {
            val encodedUrl = URLEncoder.encode(videoUrl.trim(), "UTF-8")
            val endpoint = "https://www.youtube.com/oembed?url=$encodedUrl&format=json"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "YouTubeFeedManager-Android/1.0")
            }

            try {
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val title = json.optString("title").takeIf { it.isNotBlank() }
                    val thumb = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
                    OEmbedMetadata(title = title, thumbnailUrl = thumb)
                } else {
                    null
                }
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }
}
