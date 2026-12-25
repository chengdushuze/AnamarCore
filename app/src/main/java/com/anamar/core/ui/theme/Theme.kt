package com.anamar.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgObsidian = Color(0xFF090C11)
val SurfaceCard = Color(0xFF121721)
val SurfaceElevated = Color(0xFF18202E)
val BorderSubtle = Color(0xFF232E42)
val CyanNeon = Color(0xFF00E5FF)
val PurpleNeon = Color(0xFFA855F7)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val GreenReady = Color(0xFF22C55E)
val AmberWarn = Color(0xFFF59E0B)

private val AnamarColorScheme = darkColorScheme(
    primary = CyanNeon,
    onPrimary = Color(0xFF041016),
    secondary = PurpleNeon,
    onSecondary = Color.White,
    background = BgObsidian,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

@Composable
fun AnamarCoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AnamarColorScheme,
        content = content
    )
}
