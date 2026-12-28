package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTokensTest {
    private val palettes = listOf(LightColors, DarkColors)

    @Test fun onlyTwoThemes() {
        assertEquals(listOf("LIGHT", "DARK"), ThemeMode.values().map { it.name })
        assertEquals(LightColors, buildPalette(false))
        assertEquals(DarkColors, buildPalette(true))
    }

    @Test fun savedThemeIsKeptAndOldSystemValueMigrates() {
        for (phoneDark in listOf(false, true)) {
            assertEquals(ThemeMode.LIGHT, themeFrom("LIGHT", phoneDark))
            assertEquals(ThemeMode.DARK, themeFrom("DARK", phoneDark))
        }
        assertEquals(ThemeMode.LIGHT, themeFrom("SYSTEM", false))
        assertEquals(ThemeMode.DARK, themeFrom("SYSTEM", true))
        assertEquals(ThemeMode.DARK, themeFrom("", true))
    }

    @Test fun textIsReadable() {
        for (c in palettes) {
            for (bg in listOf(c.background, c.backgroundEnd, c.card, c.cardAlt, c.soft)) {
                for (fg in listOf(c.text, c.textMuted, c.accentStrong)) {
                    assertTrue("dark=${c.dark} $fg on $bg", contrast(fg, bg) >= 4.5f)
                }
                // لون الصورة المرجعية يُستعمل للعناصر الكبيرة: حدّ النص الكبير 3:1
                for (fg in listOf(c.accent, c.time)) assertTrue(contrast(fg, bg) >= 3f)
            }
            for (bg in listOf(c.accent, c.accentStrong, c.accentDeep)) {
                assertTrue(contrast(c.onAccent, bg) >= 4f)
            }
            for (bg in listOf(c.heroStart, c.heroEnd)) {
                assertTrue(contrast(c.onHero, bg) >= 3f)
                assertTrue(contrast(c.countdown, bg) >= 3f)
            }
            for (fg in listOf(c.success, c.warning, c.danger)) assertTrue(contrast(fg, c.card) >= 4.5f)
        }
    }

    @Test fun navTextReadableOverEveryGlass() {
        for (c in palettes) for (v in listOf(0f, 1f)) for (weak in listOf(false, true)) for (blur in listOf(false, true)) {
            val g = GlassConfig(opacity = v, frost = v, light = v, reflection = v, lensStrength = v)
            val (on, off) = navTextColors(g, c, weak, blur)
            val worst = glassWorst(g, c, weak, blur)
            assertTrue("${c.dark} $v $weak $blur", contrast(on, worst) >= 4.5f && contrast(off, worst) >= 4.5f)
        }
    }
}
