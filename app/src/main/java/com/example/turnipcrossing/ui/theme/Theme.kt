package com.example.turnipcrossing.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.example.turnipcrossing.R
import com.example.turnipcrossing.data.SettingsStore

data class AccentChoice(val id: String, val labelRes: Int, val color: Color)

val AccentChoices = listOf(
    AccentChoice("leaf", R.string.accent_leaf, Color(0xFF2F7D4A)),
    AccentChoice("turnip", R.string.accent_turnip, Color(0xFF7B5EA7)),
    AccentChoice("orange", R.string.accent_orange, Color(0xFFE07A2F)),
    AccentChoice("sea", R.string.accent_sea, Color(0xFF1F6F8B)),
    AccentChoice("rose", R.string.accent_rose, Color(0xFFC44B6A)),
    AccentChoice("earth", R.string.accent_earth, Color(0xFF8A5A3B)),
)

fun accentColor(id: String, customArgb: Int = SettingsStore.DEFAULT_ACCENT_ARGB): Color = when (id) {
    SettingsStore.ACCENT_CUSTOM -> Color(customArgb)
    else -> AccentChoices.firstOrNull { it.id == id }?.color ?: AccentChoices.first().color
}

fun dynamicAccentAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private val Gold = Color(0xFFB8860B)
private val LightInk = Color(0xFF1C1F1A)
private val DarkInk = Color(0xFFE6EBE4)
private val LightSurface = Color(0xFFFFFFFF)
private val DarkSurface = Color(0xFF1C211C)

private fun Color.mix(other: Color, amount: Float): Color = Color(
    red = red + (other.red - red) * amount,
    green = green + (other.green - green) * amount,
    blue = blue + (other.blue - blue) * amount,
)

private fun onAccent(accent: Color): Color =
    if (accent.luminance() > 0.55f) LightInk else Color.White

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = onAccent(accent),
    primaryContainer = accent.mix(Color.White, 0.82f),
    onPrimaryContainer = LightInk,
    secondary = accent,
    onSecondary = onAccent(accent),
    secondaryContainer = accent.mix(Color.White, 0.78f),
    onSecondaryContainer = LightInk,
    tertiary = Gold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8B8),
    onTertiaryContainer = Color(0xFF3D2E04),
    background = Color(0xFFF4F6F3),
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = accent.mix(Color.White, 0.88f),
    onSurfaceVariant = Color(0xFF3E463C),
    surfaceTint = accent,
    inversePrimary = accent.mix(Color.White, 0.45f),
    outline = Color(0xFF73796F),
    outlineVariant = accent.mix(Color.White, 0.72f),
    surfaceBright = LightSurface,
    surfaceDim = Color(0xFFE4E8E2),
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF7F8F6),
    surfaceContainer = accent.mix(Color.White, 0.92f),
    surfaceContainerHigh = accent.mix(Color.White, 0.88f),
    surfaceContainerHighest = accent.mix(Color.White, 0.82f),
)

private fun darkScheme(accent: Color): androidx.compose.material3.ColorScheme {
    val bright = accent.mix(Color.White, 0.35f)
    return darkColorScheme(
        primary = bright,
        onPrimary = Color(0xFF10210F),
        primaryContainer = accent.mix(DarkSurface, 0.45f),
        onPrimaryContainer = DarkInk,
        secondary = bright,
        onSecondary = Color(0xFF10210F),
        secondaryContainer = accent.mix(DarkSurface, 0.55f),
        onSecondaryContainer = DarkInk,
        tertiary = Color(0xFFE6C36A),
        onTertiary = Color(0xFF2A2106),
        tertiaryContainer = Color(0xFF4A3B12),
        onTertiaryContainer = Color(0xFFFFE8B8),
        background = Color(0xFF121512),
        onBackground = DarkInk,
        surface = DarkSurface,
        onSurface = DarkInk,
        surfaceVariant = accent.mix(DarkSurface, 0.72f),
        onSurfaceVariant = Color(0xFFC5CDC2),
        surfaceTint = bright,
        inversePrimary = accent,
        outline = Color(0xFF8C9488),
        outlineVariant = accent.mix(DarkSurface, 0.6f),
        surfaceBright = Color(0xFF2A312A),
        surfaceDim = Color(0xFF121512),
        surfaceContainerLowest = Color(0xFF0E110E),
        surfaceContainerLow = Color(0xFF171B17),
        surfaceContainer = accent.mix(DarkSurface, 0.82f),
        surfaceContainerHigh = accent.mix(DarkSurface, 0.74f),
        surfaceContainerHighest = accent.mix(DarkSurface, 0.66f),
    )
}

@Composable
fun TurnipCrossingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentId: String = AccentChoices.first().id,
    customArgb: Int = SettingsStore.DEFAULT_ACCENT_ARGB,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dynamic = accentId == SettingsStore.ACCENT_DYNAMIC && dynamicAccentAvailable()
    val accent = accentColor(accentId, customArgb)
    val scheme = when {
        dynamic && darkTheme -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        darkTheme -> darkScheme(accent)
        else -> lightScheme(accent)
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        content = content,
    )
}
