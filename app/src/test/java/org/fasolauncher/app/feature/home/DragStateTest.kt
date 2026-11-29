package org.fasolauncher.app.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerId
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DESKTOP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DOCK
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_FOLDER
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_WIDGET_INTERNAL
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.data.HomePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Résolution de la cible de dépôt (grille 4×5 de 400×500 px, dock 4 emplacements). */
class DragStateTest {
    private fun app(id: Long, x: Int, y: Int, container: Int = CONTAINER_DESKTOP) =
        HomeItemEntity(id = id, container = container, type = TYPE_APP, pageId = if (container == CONTAINER_DESKTOP) 1 else null, component = "p$id/c", cellX = x, cellY = y)

    private val widget = HomeItemEntity(id = 10, container = CONTAINER_DESKTOP, type = TYPE_WIDGET_INTERNAL, pageId = 1, widgetKind = "clock", cellX = 0, cellY = 0, spanX = 4, spanY = 2)
    private val a = app(1, 0, 3)
    private val b = app(2, 1, 3)
    private val folder = HomeItemEntity(id = 3, container = CONTAINER_DESKTOP, type = TYPE_FOLDER, pageId = 1, title = "D", cellX = 2, cellY = 3)
    private val dockApp = app(4, 0, 0, CONTAINER_DOCK)
    private val layout = HomeLayout(listOf(HomePage(1, 0, listOf(widget, a, b, folder))), listOf(dockApp), emptyMap())

    private fun state(item: HomeItemEntity, grab: Offset = Offset(50f, 50f)) = DragState().apply {
        gridBounds = Rect(0f, 0f, 400f, 500f)
        dockBounds = Rect(0f, 520f, 400f, 600f)
        dockSlots[0] = Rect(0f, 520f, 100f, 600f)
        dockSlots[1] = Rect(100f, 520f, 200f, 600f)
        dockSlots[2] = Rect(200f, 520f, 300f, 600f)
        dockSlots[3] = Rect(300f, 520f, 400f, 600f)
        removeZone = Rect(0f, -80f, 200f, -10f)
        uninstallZone = Rect(200f, -80f, 400f, -10f)
        arm(item, PointerId(1), Offset(item.cellX * 100f + grab.x, item.cellY * 100f + grab.y), Offset(item.cellX * 100f, item.cellY * 100f))
        beginDrag()
    }

    private fun DragState.at(x: Float, y: Float, uninstall: Boolean = true): DropTarget? {
        pointer = Offset(x, y)
        return computeTarget(layout, 1, 4, 5, uninstall)
    }

    @Test
    fun `cellule libre, cellule du widget refusee`() {
        val s = state(a)
        assertEquals(DropTarget.Cell(1, 3, 4), s.at(350f, 450f))
        assertNull(s.at(150f, 150f)) // dans le widget 4×2
        assertEquals(DropTarget.Cell(1, 0, 3), s.at(50f, 350f)) // sa propre cellule
    }

    @Test
    fun `application sur application ou dossier`() {
        val s = state(a)
        assertEquals(DropTarget.OnItem(2), s.at(150f, 350f))
        assertEquals(DropTarget.OnItem(3), s.at(250f, 350f))
    }

    @Test
    fun `dossier deplace sur une application ne cree pas de dossier`() {
        val s = state(folder)
        assertNull(s.at(150f, 350f))
    }

    @Test
    fun `dock emplacement libre ou application occupee`() {
        val s = state(a)
        assertEquals(DropTarget.OnItem(4), s.at(50f, 560f))
        assertEquals(DropTarget.DockSlot(2), s.at(250f, 560f))
    }

    @Test
    fun `widget interdit dans le dock et ancre dans la grille`() {
        val s = state(widget, grab = Offset(350f, 150f))
        assertNull(s.at(250f, 560f))
        // Saisi en (350,150) : doigt en (350,250) => coin haut-gauche visé en ligne 1 ; 4×2 tient (lignes 1-2).
        assertEquals(DropTarget.Cell(1, 0, 1), s.at(350f, 250f))
        // Doigt en (390,450) => lignes 3-4, occupées par des applications : refusé.
        assertNull(s.at(390f, 450f))
    }

    @Test
    fun `zones retirer et desinstaller`() {
        val s = state(a)
        assertEquals(DropTarget.Remove, s.at(100f, -40f))
        assertEquals(DropTarget.Uninstall, s.at(300f, -40f))
        assertNull(s.at(300f, -40f, uninstall = false))
    }
}
