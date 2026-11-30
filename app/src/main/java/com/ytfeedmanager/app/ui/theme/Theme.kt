package com.ytfeedmanager.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PitchBlack = Color(0xFF000000)
val DarkCard = Color(0xFF161618)
val DarkCardElevated = Color(0xFF202024)
val AccentRed = Color(0xFFE53935)
val AccentRedDark = Color(0xFFB71C1C)
val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFFA0A0A8)
val BorderSubtle = Color(0xFF2C2C32)

private val DarkFeedColorScheme = darkColorScheme(
    primary = AccentRed,
    onPrimary = Color.White,
    primaryContainer = AccentRedDark,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF2A2A30),
    onSecondary = TextPrimary,
    background = PitchBlack,
    onBackground = TextPrimary,
    surface = PitchBlack,
    onSurface = TextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = Color(0xFFEF5350),
    onError = Color.Black
)

@Composable
fun YouTubeFeedManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkFeedColorScheme,
        content = content
    )
}
