package org.fasolauncher.app.core.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizingTest {
    @Test
    fun `dimensions minimales vers cellules`() {
        // Cellules de 90 × 110 dp (grille 4×5 sur un écran de 360 dp).
        assertEquals(1, WidgetSizing.cells(40f, 90f, 4))
        assertEquals(2, WidgetSizing.cells(110f, 90f, 4))
        assertEquals(2, WidgetSizing.cells(180f, 90f, 4))   // exactement 2 cellules
        assertEquals(2, WidgetSizing.cells(184f, 90f, 4))   // marge tolérée (5 %)
        assertEquals(3, WidgetSizing.cells(200f, 90f, 4))
        assertEquals(4, WidgetSizing.cells(900f, 90f, 4))   // borné à la grille
        assertEquals(1, WidgetSizing.cells(50f, 0f, 4))
    }

    @Test
    fun `plage de redimensionnement selon le fournisseur`() {
        assertEquals(1..4, WidgetSizing.resizeRange(current = 2, minCells = 1, max = 4, allowed = true))
        assertEquals(2..2, WidgetSizing.resizeRange(current = 2, minCells = 1, max = 4, allowed = false))
        assertEquals(4..4, WidgetSizing.resizeRange(current = 3, minCells = 6, max = 4, allowed = true))
    }
}
