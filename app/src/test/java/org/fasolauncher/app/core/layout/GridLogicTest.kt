package org.fasolauncher.app.core.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridLogicTest {

    private fun p(id: Long, x: Int, y: Int, sx: Int = 1, sy: Int = 1) = Placed(id, CellRect(x, y, sx, sy))

    @Test
    fun `chevauchement et debordement refuses`() {
        val items = listOf(p(1, 0, 0, 4, 2), p(2, 1, 3))
        assertFalse(GridLogic.canPlace(items, CellRect(2, 1), 4, 5))      // dans le widget 4×2
        assertFalse(GridLogic.canPlace(items, CellRect(1, 3), 4, 5))      // occupé
        assertFalse(GridLogic.canPlace(items, CellRect(3, 4, 2, 1), 4, 5)) // déborde à droite
        assertFalse(GridLogic.canPlace(items, CellRect(0, 4, 1, 2), 4, 5)) // déborde en bas
        assertTrue(GridLogic.canPlace(items, CellRect(0, 2), 4, 5))
        // Un élément peut être replacé sur sa propre position.
        assertTrue(GridLogic.canPlace(items, CellRect(1, 3), 4, 5, ignoreId = 2))
    }

    @Test
    fun `premier emplacement libre en ordre de lecture`() {
        val items = listOf(p(1, 0, 0, 4, 2), p(2, 0, 2), p(3, 1, 2))
        assertEquals(CellRect(2, 2), GridLogic.findFreeSpot(items, 1, 1, 4, 5))
        assertEquals(CellRect(2, 2, 2, 2), GridLogic.findFreeSpot(items, 2, 2, 4, 5))
        assertNull(GridLogic.findFreeSpot(items, 5, 1, 4, 5))
    }

    @Test
    fun `grille pleine sans emplacement`() {
        val full = (0 until 4).flatMap { x -> (0 until 5).map { y -> p((x * 10 + y).toLong(), x, y) } }
        assertNull(GridLogic.findFreeSpot(full, 1, 1, 4, 5))
    }

    @Test
    fun `emplacement le plus proche de la cible`() {
        val items = listOf(p(1, 2, 2))
        // La cible (2,2) est occupée : le résultat est à distance 1 ; ordre de lecture => (2,1).
        assertEquals(CellRect(2, 1), GridLogic.findNearestFreeSpot(items, 2, 2, 1, 1, 4, 5))
        val nearest = GridLogic.findNearestFreeSpot(items, 2, 2, 1, 1, 4, 5)!!
        assertEquals(1, kotlin.math.abs(nearest.x - 2) + kotlin.math.abs(nearest.y - 2))
    }

    @Test
    fun `element sous une cellule`() {
        val items = listOf(p(1, 0, 0, 4, 2), p(2, 3, 4))
        assertEquals(1L, GridLogic.itemAt(items, 3, 1)?.id)
        assertEquals(2L, GridLogic.itemAt(items, 3, 4)?.id)
        assertNull(GridLogic.itemAt(items, 0, 2))
    }

    @Test
    fun `reagencement apres reduction de la grille sans chevauchement`() {
        // Grille 5×6 réduite à 4×5 : les éléments en colonne 4 ou ligne 5 doivent être replacés.
        val items = listOf(p(1, 0, 0, 5, 2), p(2, 4, 2), p(3, 0, 5), p(4, 1, 2))
        val result = GridLogic.reflow(items, 4, 5)
        val all = result.kept + result.overflow.flatten()
        assertEquals(items.map { it.id }.toSet(), all.map { it.id }.toSet())
        // Widget 5 colonnes réduit à 4.
        assertEquals(4, all.first { it.id == 1L }.rect.spanX)
        (listOf(result.kept) + result.overflow).forEach { page ->
            page.forEach { a ->
                assertTrue(a.rect.fitsIn(4, 5))
                page.filter { it.id != a.id }.forEach { b -> assertFalse("${a.id} chevauche ${b.id}", a.rect.overlaps(b.rect)) }
            }
        }
        // L'élément déjà valide ne bouge pas.
        assertEquals(CellRect(1, 2), all.first { it.id == 4L }.rect)
    }

    @Test
    fun `debordement vers une nouvelle page si la page est pleine`() {
        val full = (0 until 4).flatMap { x -> (0 until 4).map { y -> p((x * 10 + y).toLong(), x, y) } }
        val extra = listOf(p(100, 0, 4), p(101, 1, 4)) // ligne 4 supprimée
        val result = GridLogic.reflow(full + extra, 4, 4)
        assertEquals(16, result.kept.size)
        assertEquals(1, result.overflow.size)
        assertEquals(setOf(100L, 101L), result.overflow.single().map { it.id }.toSet())
    }

    @Test
    fun `cellule sous un point`() {
        assertEquals(0 to 0, GridLogic.cellAt(1f, 1f, 400f, 500f, 4, 5))
        assertEquals(3 to 4, GridLogic.cellAt(399f, 499f, 400f, 500f, 4, 5))
        assertEquals(1 to 2, GridLogic.cellAt(150f, 250f, 400f, 500f, 4, 5))
        assertNull(GridLogic.cellAt(-1f, 10f, 400f, 500f, 4, 5))
        assertNull(GridLogic.cellAt(10f, 500f, 400f, 500f, 4, 5))
    }
}
