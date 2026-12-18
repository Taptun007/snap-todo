package com.example.todofromimage.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class Palette(
    val id: String,
    val name: String,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val onBg: Color,
    val onAccent: Color = Color(0xFF0F1A2B)
)

object Palettes {
    val midnight = Palette(
        id = "midnight",
        name = "Midnight Mint",
        bg = Color(0xFF0F1A2B),
        surface = Color(0xFF182640),
        surfaceAlt = Color(0xFF1F3150),
        primary = Color(0xFFC8F58A),
        secondary = Color(0xFF6FE3F2),
        tertiary = Color(0xFFF0C3DC),
        onBg = Color(0xFFEAF1FF)
    )

    val ember = Palette(
        id = "ember",
        name = "Ember",
        bg = Color(0xFF191310),
        surface = Color(0xFF2A201A),
        surfaceAlt = Color(0xFF352822),
        primary = Color(0xFFFFC26F),
        secondary = Color(0xFFFF8F6B),
        tertiary = Color(0xFFC9A9FF),
        onBg = Color(0xFFFFF3E6)
    )

    val ocean = Palette(
        id = "ocean",
        name = "Deep Ocean",
        bg = Color(0xFF071A2B),
        surface = Color(0xFF0F2A42),
        surfaceAlt = Color(0xFF163753),
        primary = Color(0xFF7FD4FF),
        secondary = Color(0xFF9BE8C0),
        tertiary = Color(0xFFFFD98E),
        onBg = Color(0xFFE6F4FF)
    )

    val rose = Palette(
        id = "rose",
        name = "Rose Noir",
        bg = Color(0xFF1A1115),
        surface = Color(0xFF2A1B22),
        surfaceAlt = Color(0xFF37232C),
        primary = Color(0xFFFF9EB5),
        secondary = Color(0xFFFFC9A3),
        tertiary = Color(0xFFB9A7FF),
        onBg = Color(0xFFFFEDF2)
    )

    val paper = Palette(
        id = "paper",
        name = "Paper Light",
        bg = Color(0xFFF5F2E9),
        surface = Color(0xFFFFFFFF),
        surfaceAlt = Color(0xFFEAE5D8),
        primary = Color(0xFF1F7A5C),
        secondary = Color(0xFF2C6EA8),
        tertiary = Color(0xFFB4553F),
        onBg = Color(0xFF1E2226),
        onAccent = Color(0xFFFFFFFF)
    )

    val all = listOf(midnight, ember, ocean, rose, paper)

    fun byId(id: String?): Palette = all.firstOrNull { it.id == id } ?: midnight
}

@Composable
fun AppTheme(palette: Palette, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = palette.bg,
            surface = palette.surface,
            surfaceVariant = palette.surfaceAlt,
            primary = palette.primary,
            secondary = palette.secondary,
            tertiary = palette.tertiary,
            onBackground = palette.onBg,
            onSurface = palette.onBg,
            onPrimary = palette.onAccent,
            onSecondary = palette.onAccent,
            onTertiary = palette.onAccent
        ),
        content = content
    )
}