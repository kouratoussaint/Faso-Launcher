package org.fasolauncher.app.core.catalog

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogValidatorTest {

    private fun quote(id: String, state: String = "verified", url: String = "https://archives.example/doc", date: String = "1984", context: String = "Discours public") =
        """{"id":"$id","text":"Texte","creator":"Auteur","title":"Titre de la source","sourceUrl":"$url","date":"$date","context":"$context","license":"CC BY 4.0","rightsEvidence":"Licence publiée par l'éditeur","reviewState":"$state"}"""

    private fun file(vararg quotes: String, version: Int = 1) = """{"schemaVersion":$version,"quotes":[${quotes.joinToString(",")}]}"""

    @Test
    fun `seules les citations verifiees et completes sont publiees`() {
        val v = CatalogValidator.validate(
            CatalogValidator.parse(
                file(
                    quote("ok"),
                    quote("brouillon", state = "draft"),
                    quote("rejetee", state = "rejected"),
                    quote("inconnu", state = "approved"),
                    quote("http", url = "http://archives.example/doc"),
                    quote("date", date = "29/11/2026"),
                    quote("sans-contexte", context = ""),
                    quote("ok"), // doublon
                ),
            ),
        )
        assertEquals(listOf("ok"), v.published.map { it.id })
        val reasons = v.rejected.toMap()
        assertTrue(reasons.getValue("brouillon").contains("non vérifiée"))
        assertTrue(reasons.getValue("inconnu").contains("état de revue inconnu"))
        assertTrue(reasons.getValue("http").contains("HTTPS"))
        assertTrue(reasons.getValue("date").contains("date"))
        assertTrue(reasons.getValue("sans-contexte").contains("context"))
        assertEquals(7, v.rejected.size)
    }

    @Test
    fun `champs obligatoires du manifeste`() {
        val v = CatalogValidator.validate(CatalogValidator.parse(file("""{"id":"x","text":"t","reviewState":"verified"}""")))
        assertTrue(v.published.isEmpty())
        val reason = v.rejected.single().second
        listOf("creator", "title", "sourceUrl", "date", "context", "license", "rightsEvidence").forEach { assertTrue(it, reason.contains(it)) }
    }

    @Test
    fun `version de schema inconnue rejetee`() {
        val v = CatalogValidator.validate(CatalogValidator.parse(file(quote("a"), version = 2)))
        assertTrue(v.published.isEmpty())
    }

    @Test(expected = Exception::class)
    fun `json malforme rejete`() {
        CatalogValidator.parse("""{"schemaVersion":1,"quotes":[{"id":""")
    }

    /**
     * Catalogue de production : uniquement les 8 citations validées par le propriétaire le
     * 30/11/2026, toutes sourcées (HTTPS), datées, courtes et sans donnée de démonstration.
     */
    @Test
    fun `catalogue de production valide par le proprietaire`() {
        val candidates = listOf(File("src/main/assets/catalog/catalog.json"), File("app/src/main/assets/catalog/catalog.json"))
        val f = candidates.first { it.exists() }
        val v = CatalogValidator.validate(CatalogValidator.parse(f.readText()))
        assertTrue("Aucun rejet : ${v.rejected}", v.rejected.isEmpty())
        assertEquals(8, v.published.size)
        v.published.forEach { q ->
            assertTrue(q.id, q.creator.contains("Ibrahim Traoré"))
            assertTrue(q.id, q.rightsEvidence.contains("validée par le propriétaire"))
            assertTrue(q.id, q.text.split(" ").size < 15)
            assertTrue(q.id, !q.demo)
        }
    }

    @Test
    fun `citation du jour deterministe`() {
        assertEquals("b", QuoteOfDay.pick(listOf("a", "b", "c"), 4))
        assertEquals("b", QuoteOfDay.pick(listOf("a", "b", "c"), 4)) // même jour, même entrée
        assertEquals("c", QuoteOfDay.pick(listOf("a", "b", "c"), -1)) // dates avant 1970
        assertEquals(null, QuoteOfDay.pick(emptyList<String>(), 4))
    }
}
