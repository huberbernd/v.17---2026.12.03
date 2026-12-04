package de.waehrungsrechner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

data class BgStyle(
    val name: String,
    val bg: Color,
    val rowDark: Color,
    val rowActive: Color,
    val key: Color,
    val divider: Color,
)

object ThemeOptions {
    val accents: List<Pair<String, Color>> = listOf(
        "Grün" to Color(0xFF79BF45),
        "Blau" to Color(0xFF4A90E2),
        "Türkis" to Color(0xFF26B5A8),
        "Orange" to Color(0xFFF29B38),
        "Rot" to Color(0xFFE5534B),
        "Lila" to Color(0xFF9B6BDF),
        "Pink" to Color(0xFFE86AA6),
        "Gold" to Color(0xFFD4B03A),
    )

    val backgrounds: List<BgStyle> = listOf(
        BgStyle("Dunkelgrau", Color(0xFF1C1C1E), Color(0xFF1E1F21), Color(0xFF2A2B2E), Color(0xFF26272A), Color(0xFF3A3B3E)),
        BgStyle("Schwarz", Color(0xFF000000), Color(0xFF0B0B0B), Color(0xFF1C1C1C), Color(0xFF121212), Color(0xFF2A2A2A)),
        BgStyle("Nachtblau", Color(0xFF0F1724), Color(0xFF141E2E), Color(0xFF1F2B40), Color(0xFF18233A), Color(0xFF2C3A52)),
        BgStyle("Waldgrün", Color(0xFF121A14), Color(0xFF172019), Color(0xFF223024), Color(0xFF1B261D), Color(0xFF2F3F32)),
        BgStyle("Aubergine", Color(0xFF1A1420), Color(0xFF201927), Color(0xFF2E2438), Color(0xFF261E2F), Color(0xFF3B3046)),
        BgStyle("Mokka", Color(0xFF1E1916), Color(0xFF241E1A), Color(0xFF332A24), Color(0xFF2A231E), Color(0xFF443830)),
    )
}

/**
 * Aktuelle App-Farben. Die Werte hängen von Compose-State ab,
 * dadurch wird bei einer Änderung in den Einstellungen sofort alles neu gezeichnet.
 * (GreenLight/GreenDark = Akzentfarbe hell/dunkel)
 */
object AppColors {
    var accentIndex by mutableIntStateOf(0)
    var bgIndex by mutableIntStateOf(0)

    // Eigene Hex-Farben (null = Vorgabe aus den Paletten)
    var customAccent by mutableStateOf<Color?>(null)
    var customBg by mutableStateOf<Color?>(null)
    var customRow by mutableStateOf<Color?>(null)
    var customKey by mutableStateOf<Color?>(null)

    private val style: BgStyle
        get() = ThemeOptions.backgrounds.getOrElse(bgIndex) { ThemeOptions.backgrounds[0] }

    val GreenLight: Color
        get() = customAccent ?: ThemeOptions.accents.getOrElse(accentIndex) { ThemeOptions.accents[0] }.second
    val GreenDark: Color get() = lerp(GreenLight, Color.Black, 0.55f)
    val OpBg: Color get() = lerp(KeyBg, GreenLight, 0.15f)

    val Bg: Color get() = customBg ?: style.bg
    val RowDark: Color get() = customRow ?: style.rowDark
    val RowActive: Color get() = customRow?.let { shift(it, 0.08f) } ?: style.rowActive
    val KeyBg: Color get() = customKey ?: style.key
    val KeyDivider: Color get() = customKey?.let { shift(it, 0.14f) } ?: style.divider

    // Textfarben passen sich automatisch an helle/dunkle Hintergründe an
    val OnBg: Color get() = onColor(Bg)
    val OnRow: Color get() = onColor(RowDark)
    val OnAccent: Color get() = onColor(GreenLight)
    val KeyText: Color get() = if (KeyBg.luminance() > 0.5f) Color(0xFF3A3A3A) else Color(0xFFB8B8B8)
    val TextGray: Color get() = if (Bg.luminance() > 0.5f) Color(0xFF5E5E63) else Color(0xFF9A9A9E)
    val Up = Color(0xFF7FD36B)
    val Down = Color(0xFFFF6B6B)

    private fun onColor(c: Color) = if (c.luminance() > 0.5f) Color(0xFF111111) else Color.White

    /** Etwas heller (dunkle Farben) bzw. dunkler (helle Farben) */
    private fun shift(c: Color, f: Float) =
        if (c.luminance() > 0.5f) lerp(c, Color.Black, f) else lerp(c, Color.White, f)

    /** "#RRGGBB" oder "#AARRGGBB" → Color, sonst null */
    fun parseHex(text: String): Color? {
        val h = text.trim().removePrefix("#")
        val v = h.toLongOrNull(16) ?: return null
        return when (h.length) {
            6 -> Color(0xFF000000 or v)
            8 -> Color(v)
            else -> null
        }
    }

    fun applyCustom(accent: String, bg: String, row: String, key: String) {
        customAccent = parseHex(accent)
        customBg = parseHex(bg)
        customRow = parseHex(row)
        customKey = parseHex(key)
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AppColors.GreenLight,
            onPrimary = Color.Black,
            secondary = AppColors.GreenDark,
            background = AppColors.Bg,
            surface = AppColors.RowActive,
            surfaceContainer = AppColors.RowActive,
            surfaceContainerHigh = AppColors.RowActive,
            onSurface = AppColors.OnRow,
            onBackground = AppColors.OnBg,
        ),
        content = content
    )
}
