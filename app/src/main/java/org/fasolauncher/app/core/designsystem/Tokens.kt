package org.fasolauncher.app.core.designsystem

/**
 * Jetons du design system (docs/specifications/06_tokens.json), exprimés en valeurs ARGB pures
 * pour être testables sans dépendance Android.
 */
object FasoTokens {
    const val RED = 0xFFD91022.toInt()
    const val GREEN = 0xFF008C39.toInt()
    const val GOLD = 0xFFFFC400.toInt()
    const val DEEP_GREEN = 0xFF062C20.toInt()
    const val BLACK = 0xFF101411.toInt()
    const val IVORY = 0xFFF8F5ED.toInt()
    const val PRESTIGE_GOLD = 0xFFD4A437.toInt()
    const val NEUTRAL = 0xFF727D76.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()

    val spacingDp = intArrayOf(4, 8, 12, 16, 24, 32)
    val radiusDp = intArrayOf(12, 16, 24)
    const val MIN_TOUCH_DP = 48
    const val MOTION_SHORT_MS = 150
    const val MOTION_STANDARD_MS = 250
}

/** Calcul du contraste WCAG 2.x entre deux couleurs opaques ARGB. */
object Contrast {
    /** Seuil AA pour le texte normal. */
    const val AA_NORMAL = 4.5

    /** Seuil AA pour le texte large (≥ 18 pt, ou 14 pt gras) et les composants graphiques. */
    const val AA_LARGE = 3.0

    fun relativeLuminance(argb: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.04045) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        val r = channel((argb shr 16) and 0xFF)
        val g = channel((argb shr 8) and 0xFF)
        val b = channel(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun ratio(foreground: Int, background: Int): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
