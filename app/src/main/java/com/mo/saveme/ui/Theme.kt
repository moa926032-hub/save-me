package com.mo.saveme.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val Red = Color(0xFFFF4D4F)
val RedDark = Color(0xFF8C1C1C)
val Green = Color(0xFF35D07F)
val Amber = Color(0xFFFFC53D)

private val SaveMeColors = darkColorScheme(
    primary = Red,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A1012),
    onPrimaryContainer = Color(0xFFFFD9DA),
    secondary = Green,
    onSecondary = Color(0xFF062015),
    secondaryContainer = Color(0xFF102A1E),
    onSecondaryContainer = Color(0xFFBDF3D8),
    tertiary = Amber,
    background = Color(0xFF0C0C10),
    onBackground = Color(0xFFF4F4F7),
    surface = Color(0xFF15151B),
    onSurface = Color(0xFFEDEDF2),
    surfaceVariant = Color(0xFF21212A),
    onSurfaceVariant = Color(0xFFB6B6C4),
    outline = Color(0xFF3A3A46),
    error = Color(0xFFFF6B6B)
)

@Composable
fun SaveMeTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (isSystemInDarkTheme()) SaveMeColors else SaveMeColors,
            typography = Typography(),
            content = content
        )
    }
}
