package org.fasolauncher.app.core.theme

import android.util.AtomicFile
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.mutableStateMapOf
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.Contrast
import org.fasolauncher.app.core.designsystem.FasoTokens

/**
 * Thème créé par l'utilisateur : un nom, une couleur de fond, une couleur d'accent et un pack
 * d'icônes. Le reste de la palette est dérivé ([ThemeDerivation]) en garantissant la lisibilité.
 */
@Serializable
data class CustomTheme(
    val id: String,
    val name: String,
    val background: Int,
    val accent: Int,
    val iconPackId: String,
) {
    fun toSpec(): ThemeSpec {
        val palette = ThemeDerivation.derive(background, accent)
        return ThemeSpec(
            id = id,
            nameRes = R.string.theme_custom,
            descriptionRes = R.string.theme_custom_desc,
            category = ThemeCategory.CUSTOM,
            prefersDark = palette.isDark,
            dark = palette,
            light = palette,
            iconPackId = iconPackId,
            wallpaperId = "",
            swatches = listOf(palette.background, palette.accent, palette.onBackground),
            customName = name,
        )
    }

    companion object {
        const val ID_PREFIX = "custom_"
        const val MAX_NAME = 24
        const val MAX_THEMES = 12
    }
}

/** Dérivation d'une palette complète et lisible à partir de deux couleurs. */
object ThemeDerivation {
    private const val OPAQUE = 0xFF000000.toInt()
    private const val WHITE = FasoTokens.WHITE
    private const val BLACK = FasoTokens.BLACK

    fun opaque(argb: Int): Int = argb or OPAQUE

    /** Mélange linéaire de deux couleurs opaques (t = 0 → a, t = 1 → b). */
    fun blend(a: Int, b: Int, t: Double): Int {
        fun ch(shift: Int): Int {
            val x = (a shr shift) and 0xFF
            val y = (b shr shift) and 0xFF
            return (x + (y - x) * t).toInt().coerceIn(0, 255)
        }
        return OPAQUE or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private const val PURE_WHITE = 0xFFFFFFFF.toInt()
    private const val PURE_BLACK = 0xFF000000.toInt()

    /**
     * Texte qui contraste le mieux : noir ou blanc de la charte s'ils atteignent 4,5:1, sinon noir
     * ou blanc purs (l'un des deux atteint toujours au moins 4,58:1, quelle que soit la couleur).
     */
    fun bestText(background: Int): Int {
        val charte = if (Contrast.ratio(WHITE, background) >= Contrast.ratio(BLACK, background)) WHITE else BLACK
        if (Contrast.ratio(charte, background) >= Contrast.AA_NORMAL) return charte
        return if (Contrast.ratio(PURE_WHITE, background) >= Contrast.ratio(PURE_BLACK, background)) PURE_WHITE else PURE_BLACK
    }

    fun isDark(background: Int): Boolean = Contrast.relativeLuminance(bestText(opaque(background))) > 0.5

    fun accentContrast(background: Int, accent: Int): Double = Contrast.ratio(opaque(accent), opaque(background))

    fun isAccentReadable(background: Int, accent: Int): Boolean = accentContrast(background, accent) >= Contrast.AA_LARGE

    /**
     * Accent le plus proche du choix de l'utilisateur qui atteint 3:1 sur le fond : la couleur est
     * éclaircie (fond sombre) ou assombrie (fond clair) par petits pas, sans changer de teinte.
     */
    fun adjustAccent(background: Int, accent: Int): Int {
        val bg = opaque(background)
        var a = opaque(accent)
        if (isAccentReadable(bg, a)) return a
        val target = if (isDark(bg)) WHITE else BLACK
        for (step in 1..20) {
            a = blend(opaque(accent), target, step / 20.0)
            if (Contrast.ratio(a, bg) >= TARGET_ACCENT) return a
        }
        return target
    }

    private const val TARGET_ACCENT = 3.2

    fun derive(background: Int, accent: Int): PaletteSpec {
        val bg = opaque(background)
        val text = bestText(bg)
        val dark = Contrast.relativeLuminance(text) > 0.5
        // Surfaces éclaircies (thème sombre) ou assombries (thème clair) ; sur un fond de luminance
        // moyenne, elles vont dans l'autre sens pour ne pas réduire la lisibilité du texte.
        var surface = blend(bg, text, 0.06)
        var surfaceVariant = blend(bg, text, 0.12)
        if (Contrast.ratio(text, surfaceVariant) < Contrast.AA_NORMAL) {
            val away = if (dark) PURE_BLACK else PURE_WHITE
            surface = blend(bg, away, 0.06)
            surfaceVariant = blend(bg, away, 0.12)
        }
        // Texte secondaire : le plus discret possible tout en restant ≥ 4,5:1 sur toutes les surfaces.
        var muted = text
        for (i in 8 downTo 0) {
            val candidate = blend(text, bg, i * 0.05)
            if (listOf(bg, surface, surfaceVariant).all { Contrast.ratio(candidate, it) >= Contrast.AA_NORMAL }) {
                muted = candidate
                break
            }
        }
        val acc = adjustAccent(bg, accent)
        val onAccent = bestText(acc)
        val danger = listOf(if (dark) 0xFFFF8A80.toInt() else 0xFFA80C19.toInt(), if (dark) 0xFFFFB4AB.toInt() else 0xFF7A0010.toInt())
            .firstOrNull { Contrast.ratio(it, bg) >= Contrast.AA_LARGE } ?: text
        return PaletteSpec(
            isDark = dark,
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            onBackground = text,
            onSurfaceMuted = muted,
            accent = acc,
            onAccent = onAccent,
            secondary = acc,
            danger = danger,
            outline = (acc and 0x00FFFFFF) or 0x66000000,
        )
    }

    /** Nuancier proposé dans l'éditeur (couleurs de la charte et teintes voisines). */
    val BACKGROUNDS = listOf(
        FasoTokens.DEEP_GREEN, FasoTokens.BLACK, 0xFF2A0B0E.toInt(), 0xFF0B2A1C.toInt(), 0xFF101C3A.toInt(),
        0xFF3A2410.toInt(), 0xFF2B1A3A.toInt(), FasoTokens.IVORY, FasoTokens.WHITE, 0xFFF3E3C3.toInt(),
        0xFFE3F0E6.toInt(), 0xFFF6DADA.toInt(),
    )
    val ACCENTS = listOf(
        FasoTokens.GOLD, FasoTokens.PRESTIGE_GOLD, FasoTokens.GREEN, FasoTokens.RED, FasoTokens.DEEP_GREEN,
        0xFF5FD38D.toInt(), 0xFFFF8A80.toInt(), 0xFF7FB2FF.toInt(), 0xFFE07A2E.toInt(), 0xFFB98AE8.toInt(),
        FasoTokens.IVORY, FasoTokens.BLACK,
    )
}

/** Thèmes personnalisés chargés (observés par Compose). */
object CustomThemeRegistry {
    val themes: SnapshotStateMap<String, CustomTheme> = mutableStateMapOf()

    fun all(): List<CustomTheme> = themes.values.sortedBy { it.name.lowercase() }
}

/** Contrôles appliqués à tout thème enregistré ou importé d'une sauvegarde. */
object CustomThemeValidator {
    private val ID = Regex("^custom_[a-z0-9]{4,32}$")

    fun sanitize(theme: CustomTheme, knownPack: (String) -> Boolean): CustomTheme? {
        if (!ID.matches(theme.id)) return null
        val name = theme.name.replace(Regex("[\\p{Cntrl}]"), "").trim().take(CustomTheme.MAX_NAME)
        if (name.isEmpty()) return null
        val bg = ThemeDerivation.opaque(theme.background)
        return theme.copy(
            name = name,
            background = bg,
            accent = ThemeDerivation.adjustAccent(bg, theme.accent),
            iconPackId = theme.iconPackId.takeIf(knownPack) ?: "original",
        )
    }

    fun sanitizeAll(list: List<CustomTheme>, knownPack: (String) -> Boolean): List<CustomTheme> =
        list.mapNotNull { sanitize(it, knownPack) }.distinctBy { it.id }.take(CustomTheme.MAX_THEMES)
}

/**
 * Stockage local des thèmes personnalisés : un petit fichier JSON écrit de façon atomique.
 * Il est lu de façon synchrone au démarrage (quelques centaines d'octets) pour que le thème actif
 * s'affiche dès la première image, sans passage par le thème par défaut.
 */
class CustomThemeRepository(private val file: File) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(CustomTheme.serializer())

    fun loadBlocking() {
        val list = runCatching {
            if (!file.exists() || file.length() > MAX_BYTES) emptyList()
            else json.decodeFromString(serializer, AtomicFile(file).readFully().decodeToString())
        }.getOrDefault(emptyList())
        CustomThemeRegistry.themes.clear()
        list.forEach { CustomThemeRegistry.themes[it.id] = it }
    }

    /** Enregistre (création ou modification). Faux si la limite de thèmes est atteinte. */
    suspend fun save(theme: CustomTheme): Boolean = mutex.withLock {
        if (theme.id !in CustomThemeRegistry.themes && CustomThemeRegistry.themes.size >= CustomTheme.MAX_THEMES) return@withLock false
        persist(CustomThemeRegistry.themes.values.filter { it.id != theme.id } + theme)
        CustomThemeRegistry.themes[theme.id] = theme
        true
    }

    suspend fun delete(id: String) = mutex.withLock {
        persist(CustomThemeRegistry.themes.values.filter { it.id != id })
        CustomThemeRegistry.themes.remove(id)
    }

    /**
     * Ajoute les thèmes d'une sauvegarde à ceux déjà présents (ceux de la sauvegarde l'emportent à
     * identifiant égal) ; les thèmes existants ne sont jamais effacés par une restauration.
     */
    suspend fun merge(list: List<CustomTheme>) = mutex.withLock {
        val incoming = list.associateBy { it.id }
        val merged = (list + CustomThemeRegistry.themes.values.filter { it.id !in incoming }).take(CustomTheme.MAX_THEMES)
        persist(merged)
        CustomThemeRegistry.themes.clear()
        merged.forEach { CustomThemeRegistry.themes[it.id] = it }
    }

    private suspend fun persist(list: List<CustomTheme>) = withContext(Dispatchers.IO) {
        val atomic = AtomicFile(file)
        val out = atomic.startWrite()
        try {
            out.write(json.encodeToString(serializer, list).encodeToByteArray())
            atomic.finishWrite(out)
        } catch (e: IOException) {
            atomic.failWrite(out)
            throw e
        }
    }

    companion object {
        private const val MAX_BYTES = 64 * 1024L

        fun newId(): String = CustomTheme.ID_PREFIX + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
    }
}
