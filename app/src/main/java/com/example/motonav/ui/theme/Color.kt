package com.example.motonav.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// CENTRALIZED MOTONAV MONOCHROME GLOW COLOR SYSTEM
// - Dark Mode: Deep Dark Grey canvas + Charcoal Grey cards + Glowing Light Grey accents
// - Light Mode: Crisp Light Grey canvas + Bright Grey cards + Deep Dark Grey & Light Grey Glow
// =========================================================================

object MotoThemeState {
    var isDarkMode by mutableStateOf(true)
}

val MotoGlowHalo: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFFE5E7EB) else Color(0xFF9CA3AF)

// 1. Primary Canvas & Surface Palette
val MotoDarkGrey: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF121316) else Color(0xFFE5E7EB)

val MotoDarkGreySurface: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF1B1D22) else Color(0xFFF3F4F6)

val MotoDarkGreyElevated: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF252830) else Color(0xFFFFFFFF)

// 2. Secondary Card / Panel Surfaces (Dark Grey in Dark Mode, Light Grey in Light Mode)
val MotoDarkBlue: Color
    get() = MotoDarkGreySurface

val MotoDarkBlueSurface: Color
    get() = MotoDarkGreyElevated

val MotoDarkBlueHighlight: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF30343E) else Color(0xFFDDE1E7)

val MotoDarkBlueDeep: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF16181D) else Color(0xFFDCDFE5)

// 3. Glowing Light Grey Accents (Dark Mode) / Crisp Dark Grey Accents (Light Mode)
val MotoLightGreyGlow: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFFD1D5DB) else Color(0xFF272A30)

val MotoLightGreyBright: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFFF3F4F6) else Color(0xFF3F444E)

val MotoOnAccent: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF121316) else Color(0xFFF9FAFB)

val MotoBlueAccent: Color
    get() = MotoLightGreyGlow

val MotoBlueLight: Color
    get() = MotoLightGreyBright

val MotoBlueDark: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF9CA3AF) else Color(0xFF181A1F)

// 4. Typography
val MotoTextPrimary: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFFF3F4F6) else Color(0xFF121316)

val MotoTextSecondary: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF9CA3AF) else Color(0xFF4B5563)

val MotoTextDisabled: Color
    get() = Color(0xFF6B7280)

// 5. Borders & Glowing Outlines
val MotoBorder: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFF343842) else Color(0xFFD1D5DB)

val MotoBorderGlow: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFFD1D5DB).copy(alpha = 0.55f) else Color(0xFF9CA3AF)

val MotoBorderFocused: Color
    get() = MotoLightGreyGlow

// 6. Semantic Status Colors
val ScenicGreen: Color
    get() = if (MotoThemeState.isDarkMode) Color(0xFFE5E7EB) else Color(0xFF374151)

val CautionYellow = Color(0xFFD1D5DB)
val ErrorRed = Color(0xFFEF4444)
val FastestBlue: Color
    get() = MotoLightGreyGlow

// =========================================================================
// BACKWARD-COMPATIBLE THEME RESOURCE ALIASES
// =========================================================================
val MotoDarkBackground: Color get() = MotoDarkGrey
val MotoCardBackground: Color get() = MotoDarkBlue
val MotoSurfaceVariant: Color get() = MotoDarkBlueSurface
val MotoOrange: Color get() = MotoLightGreyGlow
val MotoOrangeLight: Color get() = MotoLightGreyBright
val MotoOrangeDark: Color get() = MotoBlueDark

val TextPrimary: Color get() = MotoTextPrimary
val TextSecondary: Color get() = MotoTextSecondary
val TextDisabled: Color get() = MotoTextDisabled

val BorderColor: Color get() = MotoBorder
val CardBorderColor: Color get() = MotoBorderGlow

fun Modifier.motoLightGlow(
    shape: Shape,
    elevation: Dp = 12.dp
): Modifier = this.shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = MotoGlowHalo,
    spotColor = MotoGlowHalo
)
