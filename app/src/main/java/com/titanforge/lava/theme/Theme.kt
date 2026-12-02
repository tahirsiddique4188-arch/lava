package com.titanforge.lava.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF07080C)
val ObsidianSurface = Color(0xFF0E1118)
val ObsidianCardUser = Color(0xFF171C28)
val ObsidianCardAssistant = Color(0xFF111827)
val ObsidianBorder = Color(0xFF232A3B)

val MagmaCore = Color(0xFFFF4D2D)
val MagmaAmber = Color(0xFFFF9E2C)
val MagmaViolet = Color(0xFF8B5CF6)
val MagmaCyan = Color(0xFF22D3EE)
val TextPrimary = Color(0xFFF3F5FA)
val TextSecondary = Color(0xFF9AA3B8)
val StatusActive = Color(0xFF34D399)
val StatusMuted = Color(0xFFF87171)

private val LavaDarkColorScheme = darkColorScheme(
    primary = MagmaCore,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B1310),
    onPrimaryContainer = Color(0xFFFFDBD4),
    secondary = MagmaAmber,
    onSecondary = Color(0xFF1A0F00),
    secondaryContainer = Color(0xFF2A1D08),
    onSecondaryContainer = Color(0xFFFFE2BA),
    tertiary = MagmaCyan,
    onTertiary = Color(0xFF03232A),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCardUser,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = StatusMuted,
    onError = Color.White
)

private val LavaTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun LavaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LavaDarkColorScheme,
        typography = LavaTypography,
        content = content
    )
}
