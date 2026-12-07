package com.example.motonav.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun MotonavTheme(
    isDarkTheme: Boolean = MotoThemeState.isDarkMode,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isDarkTheme) {
        darkColorScheme(
            primary = MotoLightGreyGlow,
            onPrimary = MotoOnAccent,
            primaryContainer = MotoDarkGreyElevated,
            onPrimaryContainer = MotoTextPrimary,
            secondary = MotoLightGreyBright,
            onSecondary = MotoOnAccent,
            secondaryContainer = MotoDarkBlueHighlight,
            onSecondaryContainer = MotoTextPrimary,
            tertiary = MotoDarkGreySurface,
            onTertiary = MotoTextPrimary,
            background = MotoDarkGrey,
            onBackground = MotoTextPrimary,
            surface = MotoDarkGreySurface,
            onSurface = MotoTextPrimary,
            surfaceVariant = MotoDarkGreyElevated,
            onSurfaceVariant = MotoTextSecondary,
            outline = MotoBorder,
            error = ErrorRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = MotoLightGreyGlow,
            onPrimary = MotoOnAccent,
            primaryContainer = MotoDarkGreyElevated,
            onPrimaryContainer = MotoTextPrimary,
            secondary = MotoLightGreyBright,
            onSecondary = MotoOnAccent,
            secondaryContainer = MotoDarkBlueHighlight,
            onSecondaryContainer = MotoTextPrimary,
            tertiary = MotoDarkGreySurface,
            onTertiary = MotoTextPrimary,
            background = MotoDarkGrey,
            onBackground = MotoTextPrimary,
            surface = MotoDarkGreySurface,
            onSurface = MotoTextPrimary,
            surfaceVariant = MotoDarkGreyElevated,
            onSurfaceVariant = MotoTextSecondary,
            outline = MotoBorder,
            error = ErrorRed,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = MotoDarkGrey.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = MotoDarkGrey.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
