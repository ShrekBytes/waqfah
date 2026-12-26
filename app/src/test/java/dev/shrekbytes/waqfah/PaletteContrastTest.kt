package dev.shrekbytes.waqfah

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.shrekbytes.waqfah.ui.theme.AccentColor
import dev.shrekbytes.waqfah.ui.theme.AppTheme
import dev.shrekbytes.waqfah.ui.theme.resolveColors
import org.junit.Assert.assertEquals
import org.junit.Test

// Holds every theme and accent to WCAG AA for normal text (4.5:1), over the
// pairs the interface draws as text — DESIGN.md's Readable Rule.
class PaletteContrastTest {

    @Test
    fun textReadsAtFourPointFiveToOne_inEveryThemeAndAccent() {
        val failures = mutableListOf<String>()
        for (theme in AppTheme.entries - AppTheme.SYSTEM) for (accent in AccentColor.entries) {
            val c = resolveColors(theme, isSystemDark = false, accentColor = accent)
            val pairs = mapOf(
                "ink on background" to (c.ink to c.background),
                "inkMuted on background" to (c.inkMuted to c.background),
                "accent on background" to (c.accent to c.background),
                "danger on background" to (c.danger to c.background),
                "ink on accentSoft" to (c.ink to c.accentSoft),
                "accent on accentSoft" to (c.accent to c.accentSoft),
                "accentInk on accent" to (c.accentInk to c.accent),
            )
            for ((name, pair) in pairs) {
                val ratio = contrast(pair.first, pair.second)
                if (ratio < 4.5f) failures += "$theme/$accent: $name is %.2f".format(ratio)
            }
        }
        assertEquals(emptyList<String>(), failures)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
