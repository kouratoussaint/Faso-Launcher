package org.fasolauncher.app.core.search

import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.core.model.AppKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {

    private fun app(label: String, pkg: String = "pkg." + label.hashCode()) =
        AppInfo(AppKey(pkg, "$pkg.Main", 0), label, TextNormalizer.normalize(label))

    private val apps = listOf(
        "Agenda", "Appareil photo", "Calculatrice", "Chrome", "Contacts", "Écran partagé",
        "Fichiers", "Galerie", "Google Maps", "Horloge", "Météo", "Messages", "Paramètres", "Téléphone", "Œuvres",
    ).map { app(it) }

    @Test
    fun `normalisation supprime casse et accents`() {
        assertEquals("meteo", TextNormalizer.normalize("MÉTÉO"))
        assertEquals("parametres", TextNormalizer.normalize("  Paramètres "))
        assertEquals("oeuvres", TextNormalizer.normalize("Œuvres"))
        assertEquals("a b", TextNormalizer.normalize("a    b"))
        assertEquals("", TextNormalizer.normalize(""))
    }

    @Test
    fun `recherche insensible aux accents et a la casse`() {
        assertEquals(listOf("Météo"), AppSearch.search(apps, "METEO").map { it.label })
        assertEquals(listOf("Téléphone"), AppSearch.search(apps, "tele").map { it.label })
        assertEquals(listOf("Écran partagé"), AppSearch.search(apps, "ecran").map { it.label })
        assertEquals(listOf("Œuvres"), AppSearch.search(apps, "oeu").map { it.label })
    }

    @Test
    fun `prefixe classe avant mot interne puis contenu`() {
        val result = AppSearch.search(apps, "pa").map { it.label }
        assertEquals(listOf("Paramètres", "Écran partagé", "Appareil photo"), result)
    }

    @Test
    fun `mot interne et initiales`() {
        assertEquals(listOf("Appareil photo"), AppSearch.search(apps, "photo").map { it.label })
        assertEquals("Google Maps", AppSearch.search(apps, "gm").first().label)
        assertEquals("Google Maps", AppSearch.search(apps, "maps").first().label)
    }

    @Test
    fun `requete vide renvoie tout et aucune correspondance renvoie vide`() {
        assertEquals(apps, AppSearch.search(apps, "   "))
        assertTrue(AppSearch.search(apps, "zzz").isEmpty())
    }

    @Test
    fun `ordre d'entree conserve a rang egal`() {
        val result = AppSearch.search(apps, "m").map { it.label }
        // Météo et Messages commencent par "m" (rang 1) : l'ordre d'entrée est conservé.
        assertTrue(result.indexOf("Météo") < result.indexOf("Messages"))
        // Google Maps : un mot commence par "m" (rang 2), après les préfixes.
        assertTrue(result.indexOf("Messages") < result.indexOf("Google Maps"))
    }

    @Test
    fun `300 applications sous 150 ms par requete`() {
        val many = (0 until 300).map { app("Application numéro $it ${'a' + (it % 26)}") }
        val queries = listOf("app", "numero 2", "z", "é", "application numero 299", "x y")
        AppSearch.search(many, "warmup")
        val start = System.nanoTime()
        repeat(20) { queries.forEach { q -> AppSearch.search(many, q) } }
        val perQueryMs = (System.nanoTime() - start) / 1e6 / (20 * queries.size)
        assertTrue("$perQueryMs ms par requête", perQueryMs < 150.0)
    }

    @Test
    fun `cle d'application serialisable`() {
        val key = AppKey("com.exemple", "com.exemple.Main", 10)
        assertEquals(key, AppKey.parse(key.flatten()))
        assertEquals(null, AppKey.parse("invalide"))
        assertEquals(null, AppKey.parse("a/b#x"))
    }
}
