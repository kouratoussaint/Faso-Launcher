package org.fasolauncher.app.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    @Test
    fun `noir sur blanc vaut 21`() {
        assertEquals(21.0, Contrast.ratio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
    }

    @Test
    fun `ratio symetrique`() {
        val a = Contrast.ratio(FasoTokens.GOLD, FasoTokens.DEEP_GREEN)
        val b = Contrast.ratio(FasoTokens.DEEP_GREEN, FasoTokens.GOLD)
        assertEquals(a, b, 1e-9)
    }

    /** Paires texte/fond imposées par le design system : niveau AA texte normal (4,5:1). */
    @Test
    fun `paires de la charte respectent WCAG AA`() {
        val pairs = mapOf(
            "or sur vert profond" to (FasoTokens.GOLD to FasoTokens.DEEP_GREEN),
            "texte sombre sur or" to (FasoTokens.BLACK to FasoTokens.GOLD),
            "vert profond sur or" to (FasoTokens.DEEP_GREEN to FasoTokens.GOLD),
            "blanc sur vert profond" to (FasoTokens.WHITE to FasoTokens.DEEP_GREEN),
            "ivoire sur vert profond" to (FasoTokens.IVORY to FasoTokens.DEEP_GREEN),
            "noir sur ivoire" to (FasoTokens.BLACK to FasoTokens.IVORY),
            "vert profond sur ivoire" to (FasoTokens.DEEP_GREEN to FasoTokens.IVORY),
            "or prestige sur noir" to (FasoTokens.PRESTIGE_GOLD to FasoTokens.BLACK),
            "blanc sur rouge" to (FasoTokens.WHITE to FasoTokens.RED),
        )
        pairs.forEach { (name, pair) ->
            val ratio = Contrast.ratio(pair.first, pair.second)
            assertTrue("$name : $ratio < 4.5", ratio >= Contrast.AA_NORMAL)
        }
    }
}
