package org.fasolauncher.app.core.catalog

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.fasolauncher.app.core.data.FavoriteDao
import org.fasolauncher.app.core.data.FavoriteQuoteEntity

/**
 * Entrée du catalogue documentaire (schéma de docs/ressources/catalog.json, version 1).
 * Une citation n'est publiée que si elle est vérifiée et entièrement sourcée.
 */
@Serializable
data class QuoteEntry(
    val id: String = "",
    val text: String = "",
    val creator: String = "",
    val title: String = "",
    val sourceUrl: String = "",
    val date: String = "",
    val context: String = "",
    val license: String = "",
    val rightsEvidence: String = "",
    val reviewState: String = "",
    val tags: List<String> = emptyList(),
    /** Données de démonstration (build de développement uniquement), toujours étiquetées. */
    val demo: Boolean = false,
)

@Serializable
data class CatalogFile(
    val schemaVersion: Int = 0,
    val quotes: List<QuoteEntry> = emptyList(),
    val wallpapers: List<kotlinx.serialization.json.JsonElement> = emptyList(),
    val collections: List<kotlinx.serialization.json.JsonElement> = emptyList(),
)

/** Résultat de validation : citations publiables et rejets motivés. */
data class CatalogValidation(val published: List<QuoteEntry>, val rejected: List<Pair<String, String>>)

/** Règles de publication (CLAUDE.md, docs/ressources) : aucune citation non vérifiée ou non sourcée. */
object CatalogValidator {
    const val SCHEMA_VERSION = 1
    val ALLOWED_STATES = setOf("draft", "verified", "rejected")
    private val DATE = Regex("""\d{4}(-\d{2}(-\d{2})?)?""")
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    fun parse(text: String): CatalogFile = json.decodeFromString(CatalogFile.serializer(), text)

    fun validate(file: CatalogFile): CatalogValidation {
        if (file.schemaVersion != SCHEMA_VERSION) {
            return CatalogValidation(emptyList(), file.quotes.map { it.id.ifBlank { "?" } to "schemaVersion ${file.schemaVersion} non prise en charge" })
        }
        val published = ArrayList<QuoteEntry>()
        val rejected = ArrayList<Pair<String, String>>()
        val seen = HashSet<String>()
        for (q in file.quotes) {
            val reason = reasonToReject(q, seen)
            if (reason == null) {
                published += q
                seen += q.id
            } else {
                rejected += q.id.ifBlank { "?" } to reason
            }
        }
        return CatalogValidation(published, rejected)
    }

    private fun reasonToReject(q: QuoteEntry, seen: Set<String>): String? {
        val missing = listOf(
            "id" to q.id, "text" to q.text, "creator" to q.creator, "title" to q.title, "sourceUrl" to q.sourceUrl,
            "date" to q.date, "context" to q.context, "license" to q.license, "rightsEvidence" to q.rightsEvidence,
        ).filter { it.second.isBlank() }.map { it.first }
        return when {
            missing.isNotEmpty() -> "champs manquants : ${missing.joinToString()}"
            q.id in seen -> "identifiant en double"
            q.reviewState !in ALLOWED_STATES -> "état de revue inconnu : ${q.reviewState}"
            q.reviewState != "verified" -> "non vérifiée (${q.reviewState})"
            !q.sourceUrl.startsWith("https://") -> "source non HTTPS"
            !DATE.matches(q.date) -> "date invalide (AAAA, AAAA-MM ou AAAA-MM-JJ)"
            else -> null
        }
    }
}

/**
 * Catalogue local en lecture seule (fichiers JSON du dossier assets/catalog), validé au chargement. Vide par défaut :
 * il ne s'alimente qu'avec des contenus vérifiés. Aucune diffusion ni notification automatique.
 */
class CatalogRepository(private val context: Context, private val favorites: FavoriteDao) {
    private val _quotes = MutableStateFlow<List<QuoteEntry>?>(null)
    val quotes: StateFlow<List<QuoteEntry>?> = _quotes.asStateFlow()

    val favoriteIds: Flow<List<String>> = favorites.observeIds()

    suspend fun load(): List<QuoteEntry> = withContext(Dispatchers.IO) {
        _quotes.value?.let { return@withContext it }
        val files = runCatching { context.assets.list("catalog")?.filter { it.endsWith(".json") } }.getOrNull().orEmpty().sorted()
        val all = files.flatMap { name ->
            runCatching {
                val text = context.assets.open("catalog/$name").bufferedReader().use { it.readText() }
                CatalogValidator.validate(CatalogValidator.parse(text)).published
            }.getOrDefault(emptyList())
        }.distinctBy { it.id }
        _quotes.value = all
        all
    }

    suspend fun toggleFavorite(id: String, favorite: Boolean) {
        if (favorite) favorites.add(FavoriteQuoteEntity(id, System.currentTimeMillis())) else favorites.remove(id)
    }

    fun quoteOfDay(list: List<QuoteEntry>, epochDay: Long): QuoteEntry? = QuoteOfDay.pick(list, epochDay)
}

/** Sélection déterministe d'une entrée par jour (aucun réseau, aucun profilage). */
object QuoteOfDay {
    fun <T> pick(list: List<T>, epochDay: Long): T? =
        if (list.isEmpty()) null else list[Math.floorMod(epochDay, list.size.toLong()).toInt()]
}
