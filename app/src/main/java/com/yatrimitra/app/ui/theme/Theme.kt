package com.yatrimitra.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Yatri-Mitra Dark Color Scheme
 *
 * Designed for a premium, high-contrast dark mode experience.
 */
private val YatriDarkColorScheme = darkColorScheme(
    primary = YatriGreen,
    onPrimary = OnPrimary,
    primaryContainer = YatriGreenDark,
    onPrimaryContainer = YatriGreenLight,

    secondary = YatriTeal,
    onSecondary = OnSecondary,
    secondaryContainer = YatriTealDark,
    onSecondaryContainer = YatriTealLight,

    background = SurfaceDark,
    onBackground = OnSurface,

    surface = SurfaceDark,
    onSurface = OnSurface,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = OnSurface,

    error = ErrorRed,
    onError = OnError
)

/**
 * Yatri-Mitra Light Color Scheme (optional, for future use)
 */
private val YatriLightColorScheme = lightColorScheme(
    primary = YatriGreen,
    onPrimary = OnPrimary,
    primaryContainer = YatriGreenLight,
    onPrimaryContainer = YatriGreenDark,

    secondary = YatriTeal,
    onSecondary = OnSecondary,
    secondaryContainer = YatriTealLight,
    onSecondaryContainer = YatriTealDark,

    background = OnPrimary,
    onBackground = SurfaceDark,

    surface = OnPrimary,
    onSurface = SurfaceDark,

    error = ErrorRed,
    onError = OnError
)

/**
 * Root theme composable for the entire app.
 *
 * @param darkTheme Whether to use dark color scheme (default: follows system)
 * @param dynamicColor Whether to use Material You dynamic colors on Android 12+
 * @param content The composable content tree
 */
@Composable
fun YatriMitraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,  // Off by default to keep brand colors
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> YatriDarkColorScheme
        else -> YatriLightColorScheme
    }

    // Tint the system bars to match the theme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = YatriTypography,
        content = content
    )
}
