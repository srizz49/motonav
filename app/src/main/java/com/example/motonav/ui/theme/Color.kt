package com.example.motonav.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// CENTRALIZED MOTONAV COLOR PALETTE
// DOMINANT: Dark Grey (60-75% of app surface)
// SECONDARY: Dark Blue (20-30% for cards, navigation, buttons, highlights)
// ACCENTS/TEXT: 5-10% light grey/white for readability, subtle blue accents
// =========================================================================

// 1. Dominant Dark Grey Backgrounds (60-75%)
val MotoDarkGrey = Color(0xFF121418)           // Primary background canvas
val MotoDarkGreySurface = Color(0xFF181B22)    // Secondary dark grey surface
val MotoDarkGreyElevated = Color(0xFF1E222A)   // Subtle elevation dark grey

// 2. Secondary Dark Blue Surfaces & Elements (20-30%)
val MotoDarkBlue = Color(0xFF131F33)           // Cards, bottom nav, panels
val MotoDarkBlueSurface = Color(0xFF1A2B47)    // Elevated cards, containers, selected states
val MotoDarkBlueHighlight = Color(0xFF22385C)  // Button surfaces, active chips, headers
val MotoDarkBlueDeep = Color(0xFF0D1524)       // Deep contrast dark blue

// 3. Subtle Blue Accent & Action Highlights
val MotoBlueAccent = Color(0xFF3B82F6)         // Refined Royal Blue accent
val MotoBlueLight = Color(0xFF60A5FA)          // Light blue highlight
val MotoBlueDark = Color(0xFF2563EB)           // Pressed / deep accent

// 4. Clean High-Contrast Typography (White / Light Grey)
val MotoTextPrimary = Color(0xFFF1F5F9)        // Slate 100 - Crisp readable off-white
val MotoTextSecondary = Color(0xFF94A3B8)      // Slate 400 - Clear secondary slate
val MotoTextDisabled = Color(0xFF64748B)       // Slate 500 - Muted label text

// 5. Borders & Dividers
val MotoBorder = Color(0xFF1E3250)             // Subtle dark blue-grey outline
val MotoBorderFocused = Color(0xFF3B82F6)      // Focused input outline

// 6. Semantic Status Colors
val ScenicGreen = Color(0xFF10B981)            // Emerald Green / Safe / Success
val CautionYellow = Color(0xFFF59E0B)          // Amber Warning
val ErrorRed = Color(0xFFEF4444)               // Crimson Hazard / Error
val FastestBlue = MotoBlueAccent

// =========================================================================
// BACKWARD-COMPATIBLE THEME RESOURCE ALIASES
// All screens referring to these canonical names automatically adopt the
// Dark Grey (dominant) + Dark Blue (secondary) design system.
// =========================================================================
val MotoDarkBackground = MotoDarkGrey
val MotoCardBackground = MotoDarkBlue
val MotoSurfaceVariant = MotoDarkBlueSurface
val MotoOrange = MotoBlueAccent
val MotoOrangeLight = MotoBlueLight
val MotoOrangeDark = MotoBlueDark

val TextPrimary = MotoTextPrimary
val TextSecondary = MotoTextSecondary
val TextDisabled = MotoTextDisabled

val BorderColor = MotoBorder
val CardBorderColor = MotoBorder
