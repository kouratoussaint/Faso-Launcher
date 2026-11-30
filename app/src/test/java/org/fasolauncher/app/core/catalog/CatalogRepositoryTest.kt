package org.fasolauncher.app.core.catalog

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.data.FasoDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Chargement réel des assets (variante debug : catalogue vide + données de démonstration étiquetées). */
@RunWith(AndroidJUnit4::class)
class CatalogRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, FasoDatabase::class.java).allowMainThreadQueries().build()

    @After
    fun tearDown() = db.close()

    @Test
    fun `brouillon exclu et demonstration etiquetee`() = runBlocking {
        val repo = CatalogRepository(context, db.favoriteDao())
        val quotes = repo.load()
        // Debug : 8 citations validées (production) + 2 entrées de démonstration étiquetées ; brouillon exclu.
        assertEquals(10, quotes.size)
        assertTrue(quotes.none { it.id == "demo-brouillon" })
        assertEquals(listOf("demo-1", "demo-2"), quotes.filter { it.demo }.map { it.id })
        assertTrue(quotes.all { it.reviewState == "verified" })
    }

    @Test
    fun `favoris locaux`() = runBlocking {
        val repo = CatalogRepository(context, db.favoriteDao())
        repo.toggleFavorite("demo-2", true)
        repo.toggleFavorite("demo-1", true)
        repo.toggleFavorite("demo-1", false)
        assertEquals(listOf("demo-2"), repo.favoriteIds.first())
    }
}
