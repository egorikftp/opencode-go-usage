package com.egoriku.opencodegostatus.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OpenCodeGoTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    // Material You on Android 12+; the brand scheme below stays as a fallback.
    val colors: ColorScheme = remember(dark) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dark -> DarkColors
            else -> LightColors
        }
    }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

// Complete fallback schemes so dynamic color is optional and every M3 role stays on-brand.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7EBDD),
    onPrimaryContainer = Color(0xFF0F2A1D),
    inversePrimary = Color(0xFF9BD4B2),
    secondary = Color(0xFF4F6354),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7EBDD),
    onSecondaryContainer = Color(0xFF0F2A1D),
    tertiary = Color(0xFF5D6359),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE2E8DC),
    onTertiaryContainer = Color(0xFF1A1F18),
    background = Color(0xFFF7F8F4),
    onBackground = Color(0xFF1B1D19),
    surface = Color(0xFFF7F8F4),
    onSurface = Color(0xFF1B1D19),
    surfaceVariant = Color(0xFFE7EBE2),
    onSurfaceVariant = Color(0xFF5D6359),
    surfaceTint = Color(0xFF2F6B4F),
    inverseSurface = Color(0xFF2F342B),
    inverseOnSurface = Color(0xFFF1F3EC),
    error = Color(0xFFB04848),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF4DEDE),
    onErrorContainer = Color(0xFF3A2525),
    outline = Color(0xFF7F8678),
    outlineVariant = Color(0xFFC7CEC1),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7F8F4),
    surfaceDim = Color(0xFFDDE1D6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F3EC),
    surfaceContainer = Color(0xFFEDF0E8),
    surfaceContainerHigh = Color(0xFFE7EBE2),
    surfaceContainerHighest = Color(0xFFE1E5DC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF74C69A),
    onPrimary = Color(0xFF0F1A13),
    primaryContainer = Color(0xFF25402F),
    onPrimaryContainer = Color(0xFFD7EBDD),
    inversePrimary = Color(0xFF2F6B4F),
    secondary = Color(0xFFA6C6AE),
    onSecondary = Color(0xFF0F2A1D),
    secondaryContainer = Color(0xFF2F4636),
    onSecondaryContainer = Color(0xFFD7EBDD),
    tertiary = Color(0xFFB9C4AF),
    onTertiary = Color(0xFF2A3327),
    tertiaryContainer = Color(0xFF3E4A3A),
    onTertiaryContainer = Color(0xFFD7EBDD),
    background = Color(0xFF111310),
    onBackground = Color(0xFFF1F3EC),
    surface = Color(0xFF171915),
    onSurface = Color(0xFFF1F3EC),
    surfaceVariant = Color(0xFF252921),
    onSurfaceVariant = Color(0xFFA6AD9E),
    surfaceTint = Color(0xFF74C69A),
    inverseSurface = Color(0xFFE7EBE2),
    inverseOnSurface = Color(0xFF2F342B),
    error = Color(0xFFE07878),
    onError = Color(0xFF3A1515),
    errorContainer = Color(0xFF5C2B2B),
    onErrorContainer = Color(0xFFF4DEDE),
    outline = Color(0xFF7B8374),
    outlineVariant = Color(0xFF434A3F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2F342B),
    surfaceDim = Color(0xFF111310),
    surfaceContainerLowest = Color(0xFF0C0E0B),
    surfaceContainerLow = Color(0xFF171915),
    surfaceContainer = Color(0xFF1C1F1A),
    surfaceContainerHigh = Color(0xFF252921),
    surfaceContainerHighest = Color(0xFF2F342B),
)
