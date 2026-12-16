package com.example.turnipcrossing.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.turnipcrossing.R

data class AccentChoice(val id: String, val labelRes: Int, val color: Color)

val AccentChoices = listOf(
    AccentChoice("leaf", R.string.accent_leaf, Color(0xFF2F7D4A)),
    AccentChoice("turnip", R.string.accent_turnip, Color(0xFF7B5EA7)),
    AccentChoice("orange", R.string.accent_orange, Color(0xFFE07A2F)),
    AccentChoice("sea", R.string.accent_sea, Color(0xFF1F6F8B)),
    AccentChoice("rose", R.string.accent_rose, Color(0xFFC44B6A)),
    AccentChoice("earth", R.string.accent_earth, Color(0xFF8A5A3B)),
)

fun accentColor(id: String): Color =
    AccentChoices.firstOrNull { it.id == id }?.color ?: AccentChoices.first().color

private val Gold = Color(0xFFB8860B)

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) Color(0xFF1C1F1A) else Color.White,
    primaryContainer = accent.copy(alpha = 0.18f),
    onPrimaryContainer = Color(0xFF1C1F1A),
    secondary = accent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7EDE4),
    tertiary = Gold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8B8),
    onTertiaryContainer = Color(0xFF3D2E04),
    background = Color(0xFFF4F6F3),
    onBackground = Color(0xFF1C1F1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1F1A),
    surfaceVariant = Color(0xFFE4E8E2),
    onSurfaceVariant = Color(0xFF3E463C),
    outline = Color(0xFF73796F),
)

private fun darkScheme(accent: Color) = darkColorScheme(
    primary = accent.copy(
        red = (accent.red * 0.65f + 0.35f).coerceIn(0f, 1f),
        green = (accent.green * 0.65f + 0.35f).coerceIn(0f, 1f),
        blue = (accent.blue * 0.65f + 0.35f).coerceIn(0f, 1f),
    ),
    onPrimary = Color(0xFF10210F),
    primaryContainer = accent.copy(alpha = 0.35f),
    onPrimaryContainer = Color(0xFFF3F7F1),
    secondary = accent,
    secondaryContainer = Color(0xFF2A332C),
    tertiary = Color(0xFFE6C36A),
    onTertiary = Color(0xFF2A2106),
    tertiaryContainer = Color(0xFF4A3B12),
    onTertiaryContainer = Color(0xFFFFE8B8),
    background = Color(0xFF121512),
    onBackground = Color(0xFFE6EBE4),
    surface = Color(0xFF1C211C),
    onSurface = Color(0xFFE6EBE4),
    surfaceVariant = Color(0xFF2A312A),
    onSurfaceVariant = Color(0xFFC5CDC2),
    outline = Color(0xFF8C9488),
)

@Composable
fun TurnipCrossingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: Color = AccentChoices.first().color,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme(accent) else lightScheme(accent),
        typography = Typography,
        content = content,
    )
}
