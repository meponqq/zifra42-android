package ru.zifra42.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.ZifraPalette

class ZifraColorsTest {
    private fun luminance(color: Color): Double {
        fun channel(v: Float): Double {
            val c = v.toDouble()
            return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    @Test
    fun `text and controls meet contrast targets in every palette and mode`() {
        val failures = mutableListOf<String>()
        for (palette in ZifraPalette.entries) {
            for (mode in listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.AMOLED)) {
                val colors = ZifraColors.tokens(palette, mode, false)
                fun check(label: String, foreground: Color, background: Color, minimum: Double) {
                    val ratio = contrast(foreground, background)
                    if (ratio + 0.001 < minimum) {
                        failures += "$palette/$mode $label=" + String.format("%.2f", ratio) + " (< $minimum)"
                    }
                }
                check("primary/background", colors.textPrimary, colors.background, 4.5)
                check("primary/surface", colors.textPrimary, colors.surface, 4.5)
                check("secondary/background", colors.textSecondary, colors.background, 4.5)
                check("secondary/surface", colors.textSecondary, colors.surface, 4.5)
                check("secondary/elevated", colors.textSecondary, colors.surfaceElevated, 4.5)
                check("secondary/selected", colors.textSecondary, colors.surfaceSelected, 4.5)
                check("accent/onAccent", colors.accent, colors.onAccent, 4.5)
                val highlight = lerp(colors.surface, colors.scheduleAccent, if (colors.isLight) 0.06f else 0.07f)
                val badge = colors.scheduleAccent.copy(alpha = 0.12f).compositeOver(highlight)
                check("schedule/badge", colors.scheduleAccent, badge, 4.5)
                check("secondary/highlight", colors.textSecondary, highlight, 4.5)
                val worstPhoto = if (colors.isLight) Color.Black else Color.White
                val dimmedBg = colors.background.copy(alpha = 0.70f).compositeOver(worstPhoto)
                val cardOverPhoto = colors.surface.copy(alpha = if (colors.isLight) 0.90f else 0.88f).compositeOver(dimmedBg)
                check("primary/customBgCard", colors.textPrimary, cardOverPhoto, 4.5)
                check("secondary/customBgCard", colors.textSecondary, cardOverPhoto, 4.5)
                check("accent/background", colors.accent, colors.background, 3.0)
                check("accent/surface", colors.accent, colors.surface, 3.0)
                check("success/surface", colors.success, colors.surface, 4.5)
                check("warning/surface", colors.warning, colors.surface, 4.5)
                check("error/surface", colors.error, colors.surface, 4.5)
                check("onError/error", colors.onError, colors.error, 4.5)
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `default graphite matches specification`() {
        val colors = ZifraColors.tokens(ZifraPalette.GRAPHITE, ThemeMode.DARK, false)
        assertTrue(colors.background == Color(0xFF09090B))
        assertTrue(colors.surface == Color(0xFF131317))
        assertTrue(colors.surfaceElevated == Color(0xFF1B1B21))
        assertTrue(colors.accent == Color(0xFFF4F4F5))
        assertTrue(colors.error == Color(0xFFFDA4AF))
    }

    @Test
    fun `stone and sage palettes match specification`() {
        val stone = ZifraColors.tokens(ZifraPalette.STONE, ThemeMode.DARK, false)
        assertTrue(stone.background == Color(0xFF0C0B0A))
        assertTrue(stone.accent == Color(0xFFE6D8C5))
        val sage = ZifraColors.tokens(ZifraPalette.EMERALD, ThemeMode.DARK, false)
        assertTrue(sage.background == Color(0xFF0A0D0B))
        assertTrue(sage.accent == Color(0xFF86CFA9))
    }

    @Test
    fun `amoled is always pure black and system follows flag`() {
        for (palette in ZifraPalette.entries) {
            assertTrue(
                ZifraColors.tokens(palette, ThemeMode.AMOLED, systemDark = false).background == Color.Black,
            )
            assertTrue(
                ZifraColors.tokens(palette, ThemeMode.AMOLED, systemDark = true).background == Color.Black,
            )
        }
        val graphite = ZifraColors.tokens(ZifraPalette.GRAPHITE, ThemeMode.DARK, false)
        assertEquals(graphite, ZifraColors.tokens(ZifraPalette.GRAPHITE, ThemeMode.SYSTEM, true))
    }

    @Test
    fun `custom accent harmonizes extreme colors for readability`() {
        val baseDark = ZifraColors.tokens(ZifraPalette.GRAPHITE, ThemeMode.DARK, false)
        val baseLight = ZifraColors.tokens(ZifraPalette.GRAPHITE, ThemeMode.LIGHT, false)
        for (hex in listOf("#000000", "#FFFFFF", "#FF00FF", "#00FF88", "#E07A5F", "#2E59B8")) {
            val dark = ZifraColors.applyCustomAccent(baseDark, hex)
            val light = ZifraColors.applyCustomAccent(baseLight, hex)
            assertTrue("dark $hex accent/surface", contrast(dark.accent, dark.surface) >= 3.0)
            assertTrue("dark $hex onAccent/accent", contrast(dark.onAccent, dark.accent) >= 4.5)
            assertTrue("light $hex accent/surface", contrast(light.accent, light.surface) >= 3.0)
            assertTrue("light $hex onAccent/accent", contrast(light.onAccent, light.accent) >= 4.5)
        }
    }

}
