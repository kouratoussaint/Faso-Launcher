package org.fasolauncher.app.core.search

import java.text.Normalizer
import java.util.Locale
import org.fasolauncher.app.core.model.AppInfo

/** Normalisation de texte pour une recherche insensible à la casse et aux accents. */
object TextNormalizer {
    private val combiningMarks = Regex("\\p{Mn}+")
    private val spaces = Regex("\\s+")

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val lower = input.lowercase(Locale.ROOT)
            .replace("œ", "oe")
            .replace("æ", "ae")
            .replace("ß", "ss")
        val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD)
        return combiningMarks.replace(decomposed, "")
            .replace('’', '\'')
            .replace(spaces, " ")
            .trim()
    }
}

/**
 * Recherche locale d'applications par nom. Classement :
 * 0 = libellé identique, 1 = commence par la requête, 2 = un mot commence par la requête,
 * 3 = initiales des mots, 4 = contient la requête. Ordre alphabétique à rang égal.
 */
object AppSearch {
    fun search(apps: List<AppInfo>, query: String): List<AppInfo> {
        val q = TextNormalizer.normalize(query)
        if (q.isEmpty()) return apps
        val ranked = ArrayList<Pair<Int, AppInfo>>(apps.size)
        for (app in apps) {
            val rank = rank(app.searchKey, q)
            if (rank >= 0) ranked += rank to app
        }
        // Tri stable : l'ordre d'entrée (alphabétique) est conservé à rang égal.
        ranked.sortBy { it.first }
        return ranked.map { it.second }
    }

    /** Rang de correspondance, ou -1 si aucune. `label` et `q` sont déjà normalisés. */
    fun rank(label: String, q: String): Int {
        if (label == q) return 0
        if (label.startsWith(q)) return 1
        val words = label.split(' ', '-', '.', '_', '\'').filter { it.isNotEmpty() }
        if (words.any { it.startsWith(q) }) return 2
        if (q.length >= 2 && !q.contains(' ')) {
            val initials = words.joinToString("") { it.take(1) }
            if (initials.startsWith(q)) return 3
        }
        if (label.contains(q)) return 4
        return -1
    }
}
