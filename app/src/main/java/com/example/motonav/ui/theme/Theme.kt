package com.example.motonav.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * MotoNav Premium Dark Grey & Dark Blue Theme
 * - Dominant canvas (60-75%): MotoDarkGrey (#121418)
 * - Secondary surfaces (20-30%): MotoDarkBlue (#131F33, #1A2B47)
 * - Typography: High-contrast Slate/White (#F1F5F9, #94A3B8)
 * - Accents: MotoBlueAccent (#3B82F6)
 */
private val MotoDarkColorScheme = darkColorScheme(
    primary = MotoBlueAccent,
    onPrimary = Color.White,
    primaryContainer = MotoDarkBlueSurface,
    onPrimaryContainer = MotoTextPrimary,
    secondary = MotoBlueLight,
    onSecondary = Color.White,
    secondaryContainer = MotoDarkBlueHighlight,
    onSecondaryContainer = MotoTextPrimary,
    tertiary = MotoDarkBlue,
    onTertiary = MotoTextPrimary,
    background = MotoDarkGrey,
    onBackground = MotoTextPrimary,
    surface = MotoDarkBlue,
    onSurface = MotoTextPrimary,
    surfaceVariant = MotoDarkBlueSurface,
    onSurfaceVariant = MotoTextSecondary,
    outline = MotoBorder,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun MotonavTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = MotoDarkGrey.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = MotoDarkGrey.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = MotoDarkColorScheme,
        typography = Typography,
        content = content
    )
}
