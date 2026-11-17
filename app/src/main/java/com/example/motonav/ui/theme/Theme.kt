package com.example.motonav.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val MotoLightColorScheme = lightColorScheme(
    primary = MotoOrange,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = MotoSurfaceVariant,
    onPrimaryContainer = TextPrimary,
    secondary = MotoOrangeLight,
    onSecondary = Color(0xFFFFFFFF),
    background = MotoDarkBackground,
    onBackground = TextPrimary,
    surface = MotoCardBackground,
    onSurface = TextPrimary,
    surfaceVariant = MotoSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed,
    onError = Color(0xFFFFFFFF)
)

@Composable
fun MotonavTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = MotoDarkBackground.toArgb()
            window.navigationBarColor = MotoCardBackground.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = MotoLightColorScheme,
        typography = Typography,
        content = content
    )
}
