package com.misbaha.app

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTokensTest {
    @Test fun allCombinationsAreReadable() {
        assertEquals(11, Accents.size)
        assertEquals(6, Gradients.size)
        for (a in Accents.indices) for (g in Gradients.indices) for ((dark, amoled) in listOf(false to false, true to false, true to true)) {
            val c = buildPalette(DesignConfig(a, g, amoled), dark)
            val id = "accent=$a gradient=$g dark=$dark amoled=$amoled"
            for (bg in listOf(c.background, c.backgroundEnd, c.card, c.soft)) {
                assertTrue(id, contrast(c.text, bg) >= 4.5f)
                assertTrue(id, contrast(c.textMuted, bg) >= 4.5f)
            }
            assertTrue(id, contrast(c.accent, c.soft) >= 4.5f)
            assertTrue(id, contrast(c.onAccent, c.accent) >= 4.5f)
            assertTrue(id, contrast(Color.White, c.heroStart) >= 4.5f)
        }
    }
}
