package com.boardinghousefinder.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Same palette as the website (web/src/assets/styles.css). */
object Bhf {
    val Blue = Color(0xFF1F5FBF)
    val BlueDark = Color(0xFF174A96)
    val BlueSoft = Color(0xFFE8EDF7)
    val Ink = Color(0xFF1D2433)
    val Muted = Color(0xFF637089)
    val Line = Color(0xFFDDE3EE)
    val Bg = Color(0xFFF4F6FB)
    val Green = Color(0xFF1C8A4B)
    val Red = Color(0xFFC0392B)
    val Amber = Color(0xFFB7791F)
    val AmberSoft = Color(0xFFFFF8E6)
    val AmberLine = Color(0xFFE0B84C)
}

private val Scheme = lightColorScheme(
    primary = Bhf.Blue,
    onPrimary = Color.White,
    primaryContainer = Bhf.BlueSoft,
    onPrimaryContainer = Bhf.Ink,
    secondary = Bhf.BlueDark,
    onSecondary = Color.White,
    background = Bhf.Bg,
    onBackground = Bhf.Ink,
    surface = Color.White,
    onSurface = Bhf.Ink,
    surfaceVariant = Bhf.BlueSoft,
    onSurfaceVariant = Bhf.Muted,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    outline = Color(0xFFC4CDE0),
    outlineVariant = Bhf.Line,
    error = Bhf.Red,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
)

@Composable
fun BoardingHouseFinderTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, shapes = AppShapes, content = content)
}
