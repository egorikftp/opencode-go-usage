package com.egoriku.opencodegostatus.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OpenCodeGoTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

// Fixed brand scheme: warm terracotta with honey accents on cream surfaces.
// Wallpaper-based dynamic color is intentionally skipped so the app keeps one
// cohesive identity across devices.
private val LightColors = lightColorScheme(
    primary = Color(0xFFA43E1F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF3B0900),
    inversePrimary = Color(0xFFFFB59C),
    secondary = Color(0xFF77574B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5DED4),
    onSecondaryContainer = Color(0xFF2C160E),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEA6),
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A17),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A17),
    surfaceVariant = Color(0xFFF2DFD7),
    onSurfaceVariant = Color(0xFF51443E),
    surfaceTint = Color(0xFFA43E1F),
    inverseSurface = Color(0xFF382E2A),
    inverseOnSurface = Color(0xFFFFEDE6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF85736C),
    outlineVariant = Color(0xFFD8C2BA),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F5),
    surfaceDim = Color(0xFFE5D7D1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF4EF),
    surfaceContainer = Color(0xFFFDEDE7),
    surfaceContainerHigh = Color(0xFFF8E8E2),
    surfaceContainerHighest = Color(0xFFF2E2DC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB59C),
    onPrimary = Color(0xFF5E1B00),
    primaryContainer = Color(0xFF9B3818),
    onPrimaryContainer = Color(0xFFFFDBCF),
    inversePrimary = Color(0xFFA43E1F),
    secondary = Color(0xFFE7BDB0),
    onSecondary = Color(0xFF442A21),
    secondaryContainer = Color(0xFF5D4037),
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = Color(0xFFF3BD48),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5B4300),
    onTertiaryContainer = Color(0xFFFFDEA6),
    background = Color(0xFF1A120F),
    onBackground = Color(0xFFF3DED7),
    surface = Color(0xFF1E1512),
    onSurface = Color(0xFFF3DED7),
    surfaceVariant = Color(0xFF51443E),
    onSurfaceVariant = Color(0xFFD8C2BA),
    surfaceTint = Color(0xFFFFB59C),
    inverseSurface = Color(0xFFF3DED7),
    inverseOnSurface = Color(0xFF382E2A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFFA08D86),
    outlineVariant = Color(0xFF51443E),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF423733),
    surfaceDim = Color(0xFF1A120F),
    surfaceContainerLowest = Color(0xFF140D0A),
    surfaceContainerLow = Color(0xFF221A17),
    surfaceContainer = Color(0xFF261D1A),
    surfaceContainerHigh = Color(0xFF312723),
    surfaceContainerHighest = Color(0xFF3C312D),
)
