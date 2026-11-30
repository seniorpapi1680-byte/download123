package com.ytfeedmanager.app.util

data class ParsedYouTubeLink(
    val normalizedUrl: String,
    val isShort: Boolean,
    val isAmbiguous: Boolean,
    val suggestedTitle: String
)

object YouTubeLinkParser {

    private val urlRegex = Regex("(https?://[\w\-._~:/?#\[\]@!$&'()*+,;=%]+)", RegexOption.IGNORE_CASE)

    fun extractUrlFromSharedText(sharedText: String?): String? {
        if (sharedText.isNullOrBlank()) return null
        val match = urlRegex.find(sharedText) ?: return null
        return match.value.trim().trimEnd('.', ',', ';', ')', ']')
    }

    /**
     * Reconoce enlaces con formato youtube.com/shorts/ (y variantes con www/m/youtu.be).
     * Marca isAmbiguous = true cuando la URL no permite confirmar de forma inequívoca si es Short.
     */
    fun parse(rawUrl: String): ParsedYouTubeLink {
        val cleanUrl = rawUrl.trim()
        val lower = cleanUrl.lowercase()

        val isExplicitShort = lower.contains("youtube.com/shorts/") ||
            lower.contains("m.youtube.com/shorts/") ||
            lower.contains("youtu.be/") && lower.contains("shorts")

        val isKnownWatchFormat = lower.contains("youtube.com/watch") ||
            lower.contains("m.youtube.com/watch") ||
            lower.contains("youtu.be/")

        val isAmbiguous = !isExplicitShort && !isKnownWatchFormat
        val isShort = isExplicitShort

        val fallbackTitle = if (isShort) {
            "Short de YouTube"
        } else {
            "Video de YouTube"
        }

        return ParsedYouTubeLink(
            normalizedUrl = cleanUrl,
            isShort = isShort,
            isAmbiguous = isAmbiguous,
            suggestedTitle = fallbackTitle
        )
    }
}
