package com.lexicon.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Light = lightColorScheme(
    primary = Color(0xFF3F3D9E), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E1FF), onPrimaryContainer = Color(0xFF14125C),
    background = Color(0xFFF7F6FB), surface = Color(0xFFF7F6FB),
    surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFEFEDF6),
    surfaceContainerHigh = Color(0xFFE8E6F1), onSurface = Color(0xFF1B1B1F),
    onSurfaceVariant = Color(0xFF5E5C6B), outlineVariant = Color(0xFFDAD8E4)
)
private val Dark = darkColorScheme(
    primary = Color(0xFFC1C0FF), onPrimary = Color(0xFF26238A),
    primaryContainer = Color(0xFF3A3880), onPrimaryContainer = Color(0xFFE3E1FF),
    background = Color(0xFF111116), surface = Color(0xFF111116),
    surfaceContainerLow = Color(0xFF1A1A21), surfaceContainer = Color(0xFF1F1F27),
    surfaceContainerHigh = Color(0xFF292933), onSurface = Color(0xFFE5E1E9),
    onSurfaceVariant = Color(0xFFB0AEBC), outlineVariant = Color(0xFF3A3944)
)

private val Serif = FontFamily.Serif
private val Type = Typography(
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.4.sp)
)

/** mode: 0 system, 1 light, 2 dark */
@Composable
fun LexiconTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, content = content)
}
