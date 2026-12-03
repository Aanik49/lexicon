package com.lexicon.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palette: warm paper / deep ink, Oxford navy primary, terracotta accent.
private val Light = lightColorScheme(
    primary = Color(0xFF1E3A5F), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6F2), onPrimaryContainer = Color(0xFF10233B),
    secondary = Color(0xFFC85A32), onSecondary = Color.White,
    background = Color(0xFFF7F5F0), surface = Color(0xFFF7F5F0),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEFECE5), surfaceContainerHigh = Color(0xFFE9E5DC),
    onSurface = Color(0xFF1A1C1E), onSurfaceVariant = Color(0xFF5C6470),
    outline = Color(0xFF8A8F98), outlineVariant = Color(0xFFE2DDD3)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8AB4F8), onPrimary = Color(0xFF0B2545),
    primaryContainer = Color(0xFF213B5E), onPrimaryContainer = Color(0xFFDCE6F2),
    secondary = Color(0xFFE58A65), onSecondary = Color(0xFF3A1507),
    background = Color(0xFF111317), surface = Color(0xFF111317),
    surfaceContainerLowest = Color(0xFF0D0F12), surfaceContainerLow = Color(0xFF1B1F26),
    surfaceContainer = Color(0xFF252A34), surfaceContainerHigh = Color(0xFF2C323D),
    onSurface = Color(0xFFEAECEF), onSurfaceVariant = Color(0xFF9AA3B0),
    outline = Color(0xFF6B7380), outlineVariant = Color(0xFF2E3440)
)

private val Serif = FontFamily.Serif
private val Type = Typography(
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.5.sp)
)

/** mode: 0 system, 1 light, 2 dark */
@Composable
fun LexiconTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, content = content)
}
