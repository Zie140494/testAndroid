package ru.pricelens.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF101B18)
val InkSoft = Color(0xFF182722)
val Accent = Color(0xFFC8F36D)
val Panel = Color(0xFFF3F5EF)
val TextStrong = Color(0xFF18231F)
val TextMuted = Color(0xFF77827A)
val Line = Color(0xFFE3E8DF)
val White = Color(0xFFFFFFFF)
val Warning = Color(0xFFE6A64A)

private val PriceLensColors = lightColorScheme(
    primary = Accent,
    onPrimary = Ink,
    secondary = InkSoft,
    onSecondary = White,
    background = Panel,
    onBackground = TextStrong,
    surface = White,
    onSurface = TextStrong,
    surfaceVariant = Color(0xFFE9EDE6),
    onSurfaceVariant = TextMuted,
    error = Color(0xFFB33A32),
    onError = White,
)

@Composable
fun PriceLensTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PriceLensColors,
        content = content,
    )
}
