package org.fasolauncher.app.core.layout

/** Rectangle en cellules sur une page de la grille d'accueil. */
data class CellRect(val x: Int, val y: Int, val spanX: Int = 1, val spanY: Int = 1) {
    init {
        require(spanX >= 1 && spanY >= 1) { "Les dimensions doivent être positives" }
    }

    val right get() = x + spanX
    val bottom get() = y + spanY

    fun overlaps(o: CellRect): Boolean = x < o.right && o.x < right && y < o.bottom && o.y < bottom

    fun fitsIn(columns: Int, rows: Int): Boolean = x >= 0 && y >= 0 && right <= columns && bottom <= rows

    fun contains(cx: Int, cy: Int): Boolean = cx in x until right && cy in y until bottom
}

/** Élément positionné sur une page (identifiant + rectangle). */
data class Placed(val id: Long, val rect: CellRect)

/**
 * Règles de placement de la grille d'accueil : aucune superposition, aucun débordement.
 * Logique pure (sans Android), testée unitairement.
 */
object GridLogic {

    /** Vrai si [rect] tient dans la grille et ne chevauche aucun élément (sauf [ignoreId]). */
    fun canPlace(items: List<Placed>, rect: CellRect, columns: Int, rows: Int, ignoreId: Long? = null): Boolean {
        if (!rect.fitsIn(columns, rows)) return false
        return items.none { it.id != ignoreId && it.rect.overlaps(rect) }
    }

    /** Premier emplacement libre (lecture ligne par ligne) pour un élément de taille spanX×spanY. */
    fun findFreeSpot(items: List<Placed>, spanX: Int, spanY: Int, columns: Int, rows: Int, ignoreId: Long? = null): CellRect? {
        if (spanX > columns || spanY > rows) return null
        for (y in 0..rows - spanY) {
            for (x in 0..columns - spanX) {
                val candidate = CellRect(x, y, spanX, spanY)
                if (canPlace(items, candidate, columns, rows, ignoreId)) return candidate
            }
        }
        return null
    }

    /** Emplacement libre le plus proche d'une cellule cible (distance de Manhattan). */
    fun findNearestFreeSpot(
        items: List<Placed>,
        targetX: Int,
        targetY: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        rows: Int,
        ignoreId: Long? = null,
    ): CellRect? {
        if (spanX > columns || spanY > rows) return null
        var best: CellRect? = null
        var bestDistance = Int.MAX_VALUE
        for (y in 0..rows - spanY) {
            for (x in 0..columns - spanX) {
                val candidate = CellRect(x, y, spanX, spanY)
                if (!canPlace(items, candidate, columns, rows, ignoreId)) continue
                val d = kotlin.math.abs(x - targetX) + kotlin.math.abs(y - targetY)
                if (d < bestDistance) {
                    bestDistance = d
                    best = candidate
                }
            }
        }
        return best
    }

    /** Élément occupant une cellule donnée. */
    fun itemAt(items: List<Placed>, cx: Int, cy: Int): Placed? = items.firstOrNull { it.rect.contains(cx, cy) }

    /** Résultat d'un réagencement : nouvelles positions par page (index 0 = page d'origine). */
    data class ReflowResult(val kept: List<Placed>, val overflow: List<List<Placed>>)

    /**
     * Réagence une page après réduction de la grille : les éléments qui tiennent restent en place,
     * les autres sont replacés dans les emplacements libres, puis sur des pages supplémentaires.
     * Les éléments plus grands que la grille sont réduits à sa taille.
     */
    fun reflow(items: List<Placed>, columns: Int, rows: Int): ReflowResult {
        val kept = ArrayList<Placed>()
        val toPlace = ArrayList<Placed>()
        // Ordre de lecture pour un résultat déterministe.
        for (item in items.sortedWith(compareBy({ it.rect.y }, { it.rect.x }))) {
            if (item.rect.fitsIn(columns, rows) && canPlace(kept, item.rect, columns, rows)) kept += item else toPlace += item
        }
        val overflow = ArrayList<MutableList<Placed>>()
        for (item in toPlace) {
            val sx = item.rect.spanX.coerceAtMost(columns)
            val sy = item.rect.spanY.coerceAtMost(rows)
            val spot = findFreeSpot(kept, sx, sy, columns, rows)
            if (spot != null) {
                kept += item.copy(rect = spot)
                continue
            }
            var placed = false
            for (page in overflow) {
                val s = findFreeSpot(page, sx, sy, columns, rows)
                if (s != null) {
                    page += item.copy(rect = s)
                    placed = true
                    break
                }
            }
            if (!placed) overflow += mutableListOf(item.copy(rect = CellRect(0, 0, sx, sy)))
        }
        return ReflowResult(kept, overflow)
    }

    /** Cellule correspondant à une position en pixels dans la grille (ou null hors grille). */
    fun cellAt(px: Float, py: Float, width: Float, height: Float, columns: Int, rows: Int): Pair<Int, Int>? {
        if (px < 0 || py < 0 || px >= width || py >= height || width <= 0 || height <= 0) return null
        val cx = (px / (width / columns)).toInt().coerceIn(0, columns - 1)
        val cy = (py / (height / rows)).toInt().coerceIn(0, rows - 1)
        return cx to cy
    }
}
