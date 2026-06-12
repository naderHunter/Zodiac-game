package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

object ThemePalettes {
    // 0: Midnight Dracula (Crimson & Slate)
    val DraculaPalette = darkColorScheme(
        primary = Color(0xFFE50914),       // Blood Crimson Red
        onPrimary = Color.White,
        primaryContainer = Color(0xFF3F0B0E),
        onPrimaryContainer = Color(0xFFFFDAD7),
        secondary = Color(0xFFFFFBFF),
        secondaryContainer = Color(0xFF1E1E1E),
        background = Color(0xFF0F0B0C),    // Dark Obsidian
        surface = Color(0xFF181213),       // Sleek Dark Gray Card
        onBackground = Color(0xFFE2E2E2),
        onSurface = Color(0xFFF2ECEF),
        outline = Color(0xFFE50914)
    )

    // 1: Nebula Emerald (Space Teal & Green)
    val NebulaEmeraldPalette = darkColorScheme(
        primary = Color(0xFF00E676),       // Cyber green
        onPrimary = Color(0xFF00391E),
        primaryContainer = Color(0xFF00532E),
        onPrimaryContainer = Color(0xFF9AFFB0),
        secondary = Color(0xFFE0F7FA),
        secondaryContainer = Color(0xFF0E2521),
        background = Color(0xFF051311),    // Cosmic Space dark teal
        surface = Color(0xFF0B211E),       // Elegant deep slate green
        onBackground = Color(0xFFE0ECE9),
        onSurface = Color(0xFFEDFFF5),
        outline = Color(0xFF00E676)
    )

    // 2: Royal Amethyst (Mystic Purple / Violet)
    val RoyalAmethystPalette = darkColorScheme(
        primary = Color(0xFFB04CFF),       // Mystic Violet
        onPrimary = Color(0xFF260058),
        primaryContainer = Color(0xFF450095),
        onPrimaryContainer = Color(0xFFF3E7FF),
        secondary = Color(0xFFFAFAFF),
        secondaryContainer = Color(0xFF191721),
        background = Color(0xFF0B0912),    // Mystical Deep Violet
        surface = Color(0xFF141221),       // Purple-shaded Card
        onBackground = Color(0xFFECE6F2),
        onSurface = Color(0xFFF6EEFF),
        outline = Color(0xFFB04CFF)
    )

    fun getColorScheme(themeId: Int): ColorScheme {
        return when (themeId) {
            1 -> NebulaEmeraldPalette
            2 -> RoyalAmethystPalette
            else -> DraculaPalette
        }
    }
}
