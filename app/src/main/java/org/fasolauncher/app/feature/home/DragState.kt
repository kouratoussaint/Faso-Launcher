package org.fasolauncher.app.feature.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerId
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.layout.CellRect
import org.fasolauncher.app.core.layout.GridLogic
import org.fasolauncher.app.core.layout.Placed

/** Cible de dépôt pendant un glisser-déposer. */
sealed interface DropTarget {
    /** Cellule libre ; [pageId] null = nouvelle page à créer. */
    data class Cell(val pageId: Long?, val x: Int, val y: Int) : DropTarget
    data class DockSlot(val slot: Int) : DropTarget
    data class OnItem(val targetId: Long) : DropTarget
    data object Remove : DropTarget
    data object Uninstall : DropTarget
}

/**
 * État du glisser-déposer de l'accueil. Le suivi du doigt est fait au niveau racine (et non par
 * l'élément), pour que le geste survive au changement de page.
 */
@Stable
class DragState {
    /** Élément saisi par un appui long (le glisser commence après dépassement du seuil). */
    var armed by mutableStateOf<HomeItemEntity?>(null)
        private set
    var pointerId: PointerId? = null
        private set
    var start: Offset = Offset.Zero
        private set

    var dragging by mutableStateOf(false)
        private set
    var pointer by mutableStateOf(Offset.Zero)
    /** Décalage du doigt dans l'élément saisi (pour dessiner le fantôme sous le doigt). */
    var grabOffset by mutableStateOf(Offset.Zero)
        private set
    var hover by mutableStateOf<DropTarget?>(null)

    /** Géométrie mesurée (coordonnées racine). */
    var gridBounds by mutableStateOf(Rect.Zero)
    var dockBounds by mutableStateOf(Rect.Zero)
    var removeZone by mutableStateOf(Rect.Zero)
    var uninstallZone by mutableStateOf(Rect.Zero)
    val dockSlots = mutableStateMapOf<Int, Rect>()

    fun arm(item: HomeItemEntity, id: PointerId, rootPosition: Offset, itemTopLeft: Offset) {
        armed = item
        pointerId = id
        start = rootPosition
        pointer = rootPosition
        grabOffset = rootPosition - itemTopLeft
        dragging = false
        hover = null
    }

    fun beginDrag() {
        if (armed != null) dragging = true
    }

    fun reset() {
        armed = null
        pointerId = null
        dragging = false
        hover = null
    }

    /**
     * Calcule la cible sous le doigt.
     * [pageId] : page visible (null pour la page supplémentaire créée pendant le glisser).
     */
    fun computeTarget(
        layout: HomeLayout,
        pageId: Long?,
        columns: Int,
        rows: Int,
        allowUninstall: Boolean,
    ): DropTarget? {
        val item = armed ?: return null
        val p = pointer
        if (removeZone.contains(p)) return DropTarget.Remove
        if (allowUninstall && uninstallZone.contains(p)) return DropTarget.Uninstall

        if (dockBounds.contains(p) && item.type != HomeItemEntity.TYPE_WIDGET_INTERNAL && item.type != HomeItemEntity.TYPE_APPWIDGET) {
            val slot = dockSlots.entries.firstOrNull { it.value.contains(p) }?.key
                ?: dockSlots.entries.minByOrNull { kotlin.math.abs(it.value.center.x - p.x) }?.key
                ?: return null
            val occupant = layout.dock.firstOrNull { it.cellX == slot }
            return when {
                occupant == null || occupant.id == item.id -> DropTarget.DockSlot(slot)
                item.type == HomeItemEntity.TYPE_APP &&
                    (occupant.type == HomeItemEntity.TYPE_APP || occupant.type == HomeItemEntity.TYPE_FOLDER) -> DropTarget.OnItem(occupant.id)
                else -> null
            }
        }

        if (gridBounds.contains(p)) {
            // Position du coin haut-gauche de l'élément déplacé (et non du doigt) pour les grands éléments.
            val topLeft = p - grabOffset + Offset(gridBounds.width / columns / 2f, gridBounds.height / rows / 2f)
            val local = p - gridBounds.topLeft
            val cell = GridLogic.cellAt(local.x, local.y, gridBounds.width, gridBounds.height, columns, rows) ?: return null
            val pageItems = if (pageId == null) emptyList() else layout.pages.firstOrNull { it.id == pageId }?.items.orEmpty()
            val placed = pageItems.map { Placed(it.id, CellRect(it.cellX, it.cellY, it.spanX, it.spanY)) }
            val under = GridLogic.itemAt(placed, cell.first, cell.second)?.let { pl -> pageItems.first { it.id == pl.id } }
            if (under != null && under.id != item.id && item.type == HomeItemEntity.TYPE_APP &&
                (under.type == HomeItemEntity.TYPE_APP || under.type == HomeItemEntity.TYPE_FOLDER)
            ) {
                return DropTarget.OnItem(under.id)
            }
            val sx = item.spanX.coerceAtMost(columns)
            val sy = item.spanY.coerceAtMost(rows)
            val anchor = if (sx > 1 || sy > 1) {
                val tl = topLeft - gridBounds.topLeft
                GridLogic.cellAt(
                    tl.x.coerceIn(0f, gridBounds.width - 1), tl.y.coerceIn(0f, gridBounds.height - 1),
                    gridBounds.width, gridBounds.height, columns, rows,
                ) ?: cell
            } else {
                cell
            }
            val x = anchor.first.coerceAtMost(columns - sx)
            val y = anchor.second.coerceAtMost(rows - sy)
            return if (GridLogic.canPlace(placed, CellRect(x, y, sx, sy), columns, rows, ignoreId = item.id)) {
                DropTarget.Cell(pageId, x, y)
            } else {
                null
            }
        }
        return null
    }
}
