package com.zirakusa.stone.nativeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

object StonePalette {
    var Background by mutableStateOf(Color(0xFF2B2620))
    var Surface by mutableStateOf(Color(0xFF362F27))
    /** Accent ("dorado" by default); follows Personalizado > color de acento. */
    var Yellow by mutableStateOf(Color(0xFFC5A65C))
    /** Text and icon colours chosen in Personalizado. */
    var Text by mutableStateOf(Color.White)
    var IconTint by mutableStateOf(Color.White)
    /** Selection, buttons and active controls: a muted gold, not blue. */
    val Interactive = Color(0xFFC5A65C)
    var Chip by mutableStateOf(Color(0xFF3A332A))
    var Border by mutableStateOf(Color(0xFF4A4136))
    val Secondary = Color(0xFFA0A0A5)
    val Muted = Color(0xFF8B8B92)
    val Hint = Color(0xFF6B6B72)
    val EmptyIcon = Color(0xFF2A2A35)
    val Purple = Color(0xFF3A2674)
    val Cover = Color(0xFF1C1A24)
    val PlayingCover = Color(0xFF4A4236)
    val SongSubtitle = Color(0xFFAEA7B8)
    var MiniBackground by mutableStateOf(Color(0xF23A3120))
    var MiniBorder by mutableStateOf(Color(0x6BC5A65C))
    var MiniSubtitle by mutableStateOf(Color(0xFFD9C49A))
    /** Accent used by the background glow; follows the theme. */
    var Glow by mutableStateOf(Color(0xFFC1A88B))
    /** Whether the app backdrop draws grain and glow. AMOLED keeps pure black pixels. */
    var Textured = true
}

/** Visual themes. Keys are persisted; keep them stable. */
enum class StoneThemeSpec(val key: String, val background: Color, val surface: Color, val chip: Color,
    val border: Color, val glow: Color, val textured: Boolean) {
    DARK("dark", Color(0xFF2B2620), Color(0xFF362F27), Color(0xFF3A332A), Color(0xFF4A4136), Color(0xFFC1A88B), true),
    GRAY("gray", Color(0xFF302C27), Color(0xFF3B3630), Color(0xFF3F3931), Color(0xFF51493F), Color(0xFFD3C4AE), true),
    MIDNIGHT("midnight", Color(0xFF221D18), Color(0xFF2E271F), Color(0xFF2F281F), Color(0xFF433A2E), Color(0xFFC1A88B), true),
    AMOLED("amoled", Color(0xFF100D0A), Color(0xFF1A1612), Color(0xFF1A1612), Color(0xFF2A241D), Color(0xFFC5A65C), false),
    COFFEE("coffee", Color(0xFF2A211A), Color(0xFF372D24), Color(0xFF33291F), Color(0xFF4F4034), Color(0xFFC89B6D), true),
    GOLDEN("golden", Color(0xFF2D2619), Color(0xFF3A3120), Color(0xFF362D1C), Color(0xFF554729), Color(0xFFC5A65C), true),
    OCEAN("ocean", Color(0xFF2A2823), Color(0xFF37342D), Color(0xFF33302A), Color(0xFF4D4A40), Color(0xFFA8B0A0), true),
    FOREST("forest", Color(0xFF26261F), Color(0xFF33332A), Color(0xFF2E2E26), Color(0xFF4A4A3D), Color(0xFFA9B08F), true),
    WINE("wine", Color(0xFF2C221F), Color(0xFF3A2E2A), Color(0xFF352A26), Color(0xFF54433E), Color(0xFFC49A8A), true),
    VIOLET("violet", Color(0xFF2A2528), Color(0xFF372F34), Color(0xFF332B30), Color(0xFF4F444B), Color(0xFFB9A3AE), true),
    SLATE("slate", Color(0xFF2A2A2C), Color(0xFF36363A), Color(0xFF313135), Color(0xFF4B4B51), Color(0xFFB8B2A8), true);

    companion object {
        val keys = entries.map { it.key }.toSet()
        fun from(key: String) = entries.firstOrNull { it.key == key } ?: DARK
    }
}

@Composable fun StoneTheme(mode: String = "dark", content: @Composable () -> Unit) {
    val spec = StoneThemeSpec.from(mode)
    val accent = StoneLook.accentColor
    StonePalette.Background = spec.background
    StonePalette.Surface = spec.surface
    StonePalette.Chip = spec.chip
    StonePalette.Border = spec.border
    StonePalette.Glow = spec.glow
    StonePalette.Textured = spec.textured
    StonePalette.Yellow = accent
    StonePalette.Text = StoneLook.textInk.resolve(accent)
    StonePalette.IconTint = StoneLook.iconInk.resolve(accent)
    // Mini player colours are derived from the accent so they follow every colour choice.
    StonePalette.MiniBackground = accent.copy(alpha = .22f).compositeOver(spec.background).copy(alpha = .95f)
    StonePalette.MiniBorder = accent.copy(alpha = .42f)
    StonePalette.MiniSubtitle = accent.copy(alpha = .9f)
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * StoneLook.fontScale)) {
        MaterialTheme(colorScheme = darkColorScheme(
            primary = accent, onPrimary = Color(0xFF0A0A0E),
            background = spec.background, surface = spec.surface,
            surfaceContainerLow = spec.chip, surfaceContainer = spec.surface,
            surfaceContainerHigh = spec.surface, outline = spec.border, outlineVariant = spec.border,
            onBackground = StonePalette.Text, onSurface = StonePalette.Text,
            onSurfaceVariant = Color(0xFFA0A0A5), error = Color(0xFFFF4C4C),
        ), typography = stoneTypography(StoneLook.fontStyle == "italic"), content = content)
    }
}

/** Material type scale; "Cursiva" slants every style (Text inherits it unless it sets its own). */
private fun stoneTypography(italic: Boolean): androidx.compose.material3.Typography {
    val base = androidx.compose.material3.Typography()
    if (!italic) return base
    fun androidx.compose.ui.text.TextStyle.slanted() = copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
    return base.copy(displayLarge = base.displayLarge.slanted(), displayMedium = base.displayMedium.slanted(),
        displaySmall = base.displaySmall.slanted(), headlineLarge = base.headlineLarge.slanted(),
        headlineMedium = base.headlineMedium.slanted(), headlineSmall = base.headlineSmall.slanted(),
        titleLarge = base.titleLarge.slanted(), titleMedium = base.titleMedium.slanted(), titleSmall = base.titleSmall.slanted(),
        bodyLarge = base.bodyLarge.slanted(), bodyMedium = base.bodyMedium.slanted(), bodySmall = base.bodySmall.slanted(),
        labelLarge = base.labelLarge.slanted(), labelMedium = base.labelMedium.slanted(), labelSmall = base.labelSmall.slanted())
}
