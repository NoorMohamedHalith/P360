package com.professor360.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ThemeController(
    val isDark: Boolean,
    val toggle: () -> Unit
)

val LocalThemeController = staticCompositionLocalOf<ThemeController?> { null }

private val P360LightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = NavyPrimaryDark,
    secondary = TealSecondary,
    onSecondary = SurfaceWhite,
    secondaryContainer = TealSoft,
    onSecondaryContainer = TealSecondary,
    background = BackgroundNeutral,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = ErrorRose,
    onError = SurfaceWhite,
    errorContainer = ErrorRoseSoft,
    onErrorContainer = ErrorRose
)

// Aligned with D:\bundle\mydbxui-kit dark tokens (--mdb-surface #18211C, --mdb-surface-2 #25302A, --mdb-ink #F2F5F3)
private val P360DarkColors = darkColorScheme(
    primary = Color(0xFFA3E2BF),
    onPrimary = Color(0xFF0E1411),
    primaryContainer = Color(0xFF1F3A2C),
    onPrimaryContainer = Color(0xFF8FD6AE),
    secondary = Color(0xFF7CC79D),
    onSecondary = Color(0xFF0E1411),
    secondaryContainer = Color(0xFF25302A),
    onSecondaryContainer = Color(0xFFA3E2BF),
    background = Color(0xFF111815),
    onBackground = Color(0xFFF2F5F3),
    surface = Color(0xFF18211C),
    onSurface = Color(0xFFF2F5F3),
    surfaceVariant = Color(0xFF25302A),
    onSurfaceVariant = Color(0xFF9AA49E),
    outline = Color(0x1FFFFFFF),
    error = Color(0xFFF58284),
    onError = Color(0xFF2B0A0B),
    errorContainer = Color(0xFF3A1F20),
    onErrorContainer = Color(0xFFF58C8E)
)

@Composable
fun Professor360Theme(
    darkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalThemeController provides ThemeController(darkTheme, onToggleTheme)) {
        MaterialTheme(
            colorScheme = if (darkTheme) P360DarkColors else P360LightColors,
            typography = P360Typography,
            content = content
        )
    }
}
