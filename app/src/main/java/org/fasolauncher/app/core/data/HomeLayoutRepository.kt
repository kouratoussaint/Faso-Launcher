package org.fasolauncher.app.core.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DESKTOP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DOCK
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_FOLDER
import org.fasolauncher.app.core.backup.PlannedItem
import org.fasolauncher.app.core.backup.RestorePlan
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APPWIDGET
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_FOLDER
import org.fasolauncher.app.core.layout.CellRect
import org.fasolauncher.app.core.layout.GridLogic
import org.fasolauncher.app.core.layout.Placed
import org.fasolauncher.app.core.model.AppKey

/** Page de l'accueil avec ses éléments. */
data class HomePage(val id: Long, val position: Int, val items: List<HomeItemEntity>)

/** Disposition complète, observée par l'interface. */
data class HomeLayout(
    val pages: List<HomePage>,
    val dock: List<HomeItemEntity>,
    val folders: Map<Long, List<HomeItemEntity>>,
) {
    fun item(id: Long): HomeItemEntity? =
        pages.firstNotNullOfOrNull { p -> p.items.firstOrNull { it.id == id } }
            ?: dock.firstOrNull { it.id == id }
            ?: folders.values.firstNotNullOfOrNull { c -> c.firstOrNull { it.id == id } }

    companion object {
        val EMPTY = HomeLayout(emptyList(), emptyList(), emptyMap())
    }
}

/** Dimensions courantes de la grille et du dock. */
data class GridSpec(val columns: Int, val rows: Int, val dockSlots: Int)

/** Élément à placer lors de l'initialisation. */
sealed interface DefaultEntry {
    data class App(val key: AppKey, val label: String) : DefaultEntry
    data class Widget(val kind: String, val spanX: Int, val spanY: Int) : DefaultEntry
}

/** Résultat d'un dépôt d'élément sur un autre. */
enum class DropResult { MOVED, FOLDER_CREATED, ADDED_TO_FOLDER, REJECTED }

/**
 * Persistance transactionnelle de l'accueil : pages, grille, dock et dossiers.
 * Toutes les opérations valident les collisions (GridLogic) et s'exécutent en transaction Room :
 * un échec laisse la disposition intacte.
 */
class HomeLayoutRepository(private val db: FasoDatabase) {
    private val dao = db.layoutDao()

    val layout: Flow<HomeLayout> = combine(dao.observePages(), dao.observeItems()) { pages, items -> build(pages, items) }

    suspend fun snapshot(): HomeLayout = build(dao.pages(), dao.items())

    private fun build(pages: List<HomePageEntity>, items: List<HomeItemEntity>): HomeLayout {
        val byPage = items.filter { it.container == CONTAINER_DESKTOP }.groupBy { it.pageId }
        return HomeLayout(
            pages = pages.sortedBy { it.position }.map { HomePage(it.id, it.position, byPage[it.id].orEmpty()) },
            dock = items.filter { it.container == CONTAINER_DOCK }.sortedBy { it.cellX },
            folders = items.filter { it.container == CONTAINER_FOLDER && it.folderId != null }
                .groupBy { it.folderId!! }
                .mapValues { (_, v) -> v.sortedBy { it.cellX } },
        )
    }

    // ------------------------------------------------------------------ initialisation

    /** Crée la disposition initiale si la base est vide. Retourne vrai si elle a été créée. */
    suspend fun initializeIfEmpty(spec: GridSpec, desktop: List<DefaultEntry>, dock: List<DefaultEntry.App>): Boolean =
        db.withTransaction {
            if (dao.pageCount() > 0) return@withTransaction false
            val pageId = dao.insertPage(HomePageEntity(position = 0))
            val placed = ArrayList<Placed>()
            // Widgets en haut, applications sur les dernières lignes (le fond d'écran reste visible).
            val widgets = desktop.filterIsInstance<DefaultEntry.Widget>()
            val apps = desktop.filterIsInstance<DefaultEntry.App>()
            for (w in widgets) {
                val spot = GridLogic.findFreeSpot(placed, w.spanX.coerceAtMost(spec.columns), w.spanY, spec.columns, spec.rows) ?: continue
                val id = dao.insertItem(widgetEntity(w.kind, pageId, spot))
                placed += Placed(id, spot)
            }
            val appRows = ((apps.size + spec.columns - 1) / spec.columns).coerceAtMost(spec.rows)
            var index = 0
            for (row in spec.rows - appRows until spec.rows) {
                for (col in 0 until spec.columns) {
                    if (index >= apps.size) break
                    val rect = CellRect(col, row)
                    if (!GridLogic.canPlace(placed, rect, spec.columns, spec.rows)) continue
                    val app = apps[index++]
                    val id = dao.insertItem(appEntity(app.key, app.label, CONTAINER_DESKTOP, pageId, rect))
                    placed += Placed(id, rect)
                }
            }
            dock.distinctBy { it.key }.take(spec.dockSlots).forEachIndexed { slot, app ->
                dao.insertItem(appEntity(app.key, app.label, CONTAINER_DOCK, null, CellRect(slot, 0)))
            }
            true
        }

    // ------------------------------------------------------------------ ajout

    /**
     * Ajoute une application sur la page préférée, sinon la première page avec de la place,
     * sinon sur une nouvelle page. Retourne l'identifiant de la page utilisée.
     */
    suspend fun addApp(key: AppKey, label: String, spec: GridSpec, preferredPageId: Long?): Long = db.withTransaction {
        val (pageId, spot) = findSpotAnywhere(1, 1, spec, preferredPageId)
        dao.insertItem(appEntity(key, label, CONTAINER_DESKTOP, pageId, spot))
        pageId
    }

    /** Ajoute un widget (interne ou Android). Retourne l'identifiant de l'élément, ou null si trop grand. */
    suspend fun addWidget(
        kind: String,
        spanX: Int,
        spanY: Int,
        spec: GridSpec,
        preferredPageId: Long?,
        appWidgetId: Int? = null,
    ): Long? = db.withTransaction {
        val sx = spanX.coerceIn(1, spec.columns)
        val sy = spanY.coerceIn(1, spec.rows)
        val (pageId, spot) = findSpotAnywhere(sx, sy, spec, preferredPageId)
        val entity = widgetEntity(kind, pageId, spot).let {
            if (appWidgetId != null) it.copy(type = TYPE_APPWIDGET, widgetId = appWidgetId) else it
        }
        dao.insertItem(entity)
    }

    /** Page du bureau où se trouve un élément (null s'il est dans le dock ou un dossier). */
    suspend fun pageOf(itemId: Long): Long? = dao.item(itemId)?.takeIf { it.container == CONTAINER_DESKTOP }?.pageId

    private suspend fun findSpotAnywhere(sx: Int, sy: Int, spec: GridSpec, preferredPageId: Long?): Pair<Long, CellRect> {
        val pages = dao.pages().sortedBy { it.position }
        val ordered = pages.sortedBy { if (it.id == preferredPageId) -1 else it.position }
        for (page in ordered) {
            val spot = GridLogic.findFreeSpot(placedOn(page.id), sx, sy, spec.columns, spec.rows)
            if (spot != null) return page.id to spot
        }
        val newId = dao.insertPage(HomePageEntity(position = (pages.maxOfOrNull { it.position } ?: -1) + 1))
        return newId to CellRect(0, 0, sx, sy)
    }

    private suspend fun placedOn(pageId: Long) = dao.desktopItems(pageId).map { Placed(it.id, CellRect(it.cellX, it.cellY, it.spanX, it.spanY)) }

    // ------------------------------------------------------------------ déplacements

    /** Déplace un élément vers une cellule libre du bureau. Refusé en cas de collision ou débordement. */
    suspend fun moveToDesktop(id: Long, pageId: Long, x: Int, y: Int, spec: GridSpec): Boolean = db.withTransaction {
        val item = dao.item(id) ?: return@withTransaction false
        val rect = CellRect(x, y, item.spanX, item.spanY)
        if (!GridLogic.canPlace(placedOn(pageId), rect, spec.columns, spec.rows, ignoreId = id)) return@withTransaction false
        val source = item
        dao.updateItem(item.copy(container = CONTAINER_DESKTOP, pageId = pageId, folderId = null, cellX = x, cellY = y))
        afterLeaving(source, spec)
        true
    }

    /** Déplace une application ou un dossier vers un emplacement libre du dock. */
    suspend fun moveToDock(id: Long, slot: Int, spec: GridSpec): Boolean = db.withTransaction {
        val item = dao.item(id) ?: return@withTransaction false
        if (item.type != TYPE_APP && item.type != TYPE_FOLDER) return@withTransaction false
        if (slot !in 0 until spec.dockSlots) return@withTransaction false
        if (dao.dockItems().any { it.cellX == slot && it.id != id }) return@withTransaction false
        dao.updateItem(item.copy(container = CONTAINER_DOCK, pageId = null, folderId = null, cellX = slot, cellY = 0, spanX = 1, spanY = 1))
        afterLeaving(item, spec)
        true
    }

    /**
     * Dépose [draggedId] sur [targetId] : application sur application = création d'un dossier
     * à l'emplacement de la cible ; application sur dossier = ajout au dossier.
     */
    suspend fun dropOnItem(draggedId: Long, targetId: Long, spec: GridSpec, folderTitle: String): DropResult = db.withTransaction {
        if (draggedId == targetId) return@withTransaction DropResult.REJECTED
        val dragged = dao.item(draggedId) ?: return@withTransaction DropResult.REJECTED
        val target = dao.item(targetId) ?: return@withTransaction DropResult.REJECTED
        if (dragged.type != TYPE_APP) return@withTransaction DropResult.REJECTED
        when (target.type) {
            TYPE_FOLDER -> {
                val rank = dao.folderChildren(target.id).size
                dao.updateItem(dragged.copy(container = CONTAINER_FOLDER, folderId = target.id, pageId = null, cellX = rank, cellY = 0))
                afterLeaving(dragged, spec)
                DropResult.ADDED_TO_FOLDER
            }
            TYPE_APP -> {
                if (target.container == CONTAINER_FOLDER) return@withTransaction DropResult.REJECTED
                val folderId = dao.insertItem(
                    HomeItemEntity(
                        container = target.container,
                        type = TYPE_FOLDER,
                        pageId = target.pageId,
                        title = folderTitle,
                        cellX = target.cellX,
                        cellY = target.cellY,
                    ),
                )
                dao.updateItem(target.copy(container = CONTAINER_FOLDER, folderId = folderId, pageId = null, cellX = 0, cellY = 0))
                dao.updateItem(dragged.copy(container = CONTAINER_FOLDER, folderId = folderId, pageId = null, cellX = 1, cellY = 0))
                afterLeaving(dragged, spec)
                DropResult.FOLDER_CREATED
            }
            else -> DropResult.REJECTED
        }
    }

    /** Sort une application d'un dossier vers le bureau (page préférée ou première place libre). */
    suspend fun removeFromFolder(childId: Long, spec: GridSpec, preferredPageId: Long?): Boolean = db.withTransaction {
        val child = dao.item(childId) ?: return@withTransaction false
        if (child.container != CONTAINER_FOLDER) return@withTransaction false
        val (pageId, spot) = findSpotAnywhere(1, 1, spec, preferredPageId)
        dao.updateItem(child.copy(container = CONTAINER_DESKTOP, folderId = null, pageId = pageId, cellX = spot.x, cellY = spot.y, spanX = 1, spanY = 1))
        afterLeaving(child, spec)
        true
    }

    suspend fun renameFolder(folderId: Long, title: String) = db.withTransaction {
        val folder = dao.item(folderId) ?: return@withTransaction
        if (folder.type != TYPE_FOLDER) return@withTransaction
        dao.updateItem(folder.copy(title = title.trim().take(MAX_FOLDER_TITLE).ifEmpty { folder.title }))
    }

    /** Redimensionne un widget si la nouvelle taille tient sans collision. */
    suspend fun resizeWidget(id: Long, spanX: Int, spanY: Int, spec: GridSpec): Boolean = db.withTransaction {
        val item = dao.item(id) ?: return@withTransaction false
        if (item.container != CONTAINER_DESKTOP || item.pageId == null) return@withTransaction false
        val rect = CellRect(item.cellX, item.cellY, spanX, spanY)
        if (!GridLogic.canPlace(placedOn(item.pageId), rect, spec.columns, spec.rows, ignoreId = id)) return@withTransaction false
        dao.updateItem(item.copy(spanX = spanX, spanY = spanY))
        true
    }

    // ------------------------------------------------------------------ suppressions

    /**
     * Retire un élément de l'accueil (jamais une désinstallation). Retourne les identifiants
     * AppWidget à libérer auprès d'AppWidgetHost.
     */
    suspend fun removeItem(id: Long, spec: GridSpec): List<Int> = db.withTransaction {
        val item = dao.item(id) ?: return@withTransaction emptyList()
        val widgetIds = ArrayList<Int>()
        if (item.type == TYPE_FOLDER) dao.deleteFolderChildren(item.id)
        if (item.type == TYPE_APPWIDGET) item.widgetId?.let { widgetIds += it }
        dao.deleteItem(item.id)
        afterLeaving(item, spec)
        widgetIds
    }

    /** Nettoyage après désinstallation d'un paquet : raccourcis supprimés, dossiers réparés. */
    suspend fun removePackage(packageName: String, userSerial: Long, spec: GridSpec): Int = db.withTransaction {
        val items = dao.appsOfPackage(packageName, userSerial)
        for (item in items) {
            dao.deleteItem(item.id)
            afterLeaving(item, spec)
        }
        items.size
    }

    /**
     * Supprime les raccourcis d'applications désinstallées pendant que le launcher ne tournait pas.
     * [isInstalled] renvoie null si l'état est inconnu (profil verrouillé) : l'élément est conservé.
     */
    suspend fun pruneUninstalled(spec: GridSpec, isInstalled: (AppKey) -> Boolean?): Int {
        val candidates = dao.items().filter { it.type == TYPE_APP }.mapNotNull { item -> item.appKey?.let { item to it } }
        val toRemove = candidates.filter { (_, key) -> isInstalled(key) == false }.map { it.first.id }
        if (toRemove.isEmpty()) return 0
        db.withTransaction {
            for (id in toRemove) {
                val item = dao.item(id) ?: continue
                dao.deleteItem(id)
                afterLeaving(item, spec)
            }
        }
        return toRemove.size
    }

    /**
     * Après le départ d'un élément de son conteneur (déjà déplacé ou supprimé) : un dossier réduit
     * à une application est remplacé par celle-ci à la même place, un dossier vide est supprimé,
     * les rangs restants sont recompactés. Les pages vides sont conservées (suppression manuelle).
     */
    @Suppress("UNUSED_PARAMETER")
    private suspend fun afterLeaving(source: HomeItemEntity, spec: GridSpec) {
        if (source.container == CONTAINER_FOLDER && source.folderId != null) {
            val folder = dao.item(source.folderId) ?: return
            val children = dao.folderChildren(folder.id)
            when (children.size) {
                0 -> dao.deleteItem(folder.id)
                1 -> {
                    val last = children.single()
                    dao.updateItem(last.copy(container = folder.container, pageId = folder.pageId, folderId = null, cellX = folder.cellX, cellY = folder.cellY))
                    dao.deleteItem(folder.id)
                }
                else -> dao.updateItems(children.mapIndexed { i, c -> c.copy(cellX = i) })
            }
        }
    }

    // ------------------------------------------------------------------ pages

    suspend fun addPage(): Long = db.withTransaction {
        val max = dao.pages().maxOfOrNull { it.position } ?: -1
        dao.insertPage(HomePageEntity(position = max + 1))
    }

    /** Supprime une page vide ; la dernière page restante est toujours conservée. */
    suspend fun deletePageIfEmpty(pageId: Long): Boolean = db.withTransaction {
        val pages = dao.pages()
        if (pages.size <= 1 || dao.desktopItems(pageId).isNotEmpty()) return@withTransaction false
        dao.deletePage(pageId)
        dao.updatePages(dao.pages().sortedBy { it.position }.mapIndexed { i, p -> p.copy(position = i) })
        true
    }

    /** Déplace une page à la position [to] ; les autres pages sont renumérotées. */
    suspend fun movePage(pageId: Long, to: Int): Boolean = db.withTransaction {
        val pages = dao.pages().sortedBy { it.position }.toMutableList()
        val from = pages.indexOfFirst { it.id == pageId }
        if (from < 0) return@withTransaction false
        val target = to.coerceIn(0, pages.lastIndex)
        if (target == from) return@withTransaction false
        pages.add(target, pages.removeAt(from))
        dao.updatePages(pages.mapIndexed { i, p -> p.copy(position = i) })
        true
    }

    /**
     * Supprime une page ET son contenu : les applications sont retirées de l'accueil (jamais
     * désinstallées), les dossiers et widgets supprimés. Refusé s'il ne reste qu'une page.
     * Retourne les identifiants de widgets Android à libérer, ou null si refusé.
     */
    suspend fun deletePageWithItems(pageId: Long, spec: GridSpec): List<Int>? = db.withTransaction {
        val pages = dao.pages()
        if (pages.size <= 1 || pages.none { it.id == pageId }) return@withTransaction null
        val freed = dao.desktopItems(pageId).flatMap { removeItem(it.id, spec) }
        dao.deletePage(pageId)
        dao.updatePages(dao.pages().sortedBy { it.position }.mapIndexed { i, p -> p.copy(position = i) })
        freed
    }

    // ------------------------------------------------------------------ réglages de grille

    /** Réagence toutes les pages et le dock pour une nouvelle taille de grille (aucune perte d'élément). */
    suspend fun reflow(spec: GridSpec) = db.withTransaction {
        val pages = dao.pages().sortedBy { it.position }
        var nextPosition = (pages.maxOfOrNull { it.position } ?: -1) + 1
        for (page in pages) {
            val items = dao.desktopItems(page.id)
            val result = GridLogic.reflow(items.map { Placed(it.id, CellRect(it.cellX, it.cellY, it.spanX, it.spanY)) }, spec.columns, spec.rows)
            val byId = items.associateBy { it.id }
            val updates = result.kept.mapNotNull { pl ->
                val e = byId[pl.id] ?: return@mapNotNull null
                if (e.cellX == pl.rect.x && e.cellY == pl.rect.y && e.spanX == pl.rect.spanX && e.spanY == pl.rect.spanY) null
                else e.copy(cellX = pl.rect.x, cellY = pl.rect.y, spanX = pl.rect.spanX, spanY = pl.rect.spanY)
            }
            if (updates.isNotEmpty()) dao.updateItems(updates)
            for (overflowPage in result.overflow) {
                val newPage = dao.insertPage(HomePageEntity(position = nextPosition++))
                dao.updateItems(
                    overflowPage.mapNotNull { pl ->
                        byId[pl.id]?.copy(pageId = newPage, cellX = pl.rect.x, cellY = pl.rect.y, spanX = pl.rect.spanX, spanY = pl.rect.spanY)
                    },
                )
            }
        }
        // Dock réduit : les éléments hors emplacements partent sur le bureau.
        val dock = dao.dockItems()
        for (item in dock.filter { it.cellX >= spec.dockSlots }) {
            val (pageId, spot) = findSpotAnywhere(1, 1, spec, null)
            dao.updateItem(item.copy(container = CONTAINER_DESKTOP, pageId = pageId, cellX = spot.x, cellY = spot.y))
        }
    }

    /** Efface toute la disposition (réinitialisation confirmée par l'utilisateur). Retourne les widgets à libérer. */
    suspend fun clearAll(): List<Int> = db.withTransaction {
        val ids = dao.allWidgetIds()
        dao.clearItems()
        dao.clearPages()
        ids
    }

    suspend fun allWidgetIds(): List<Int> = dao.allWidgetIds()

    /**
     * Remplace toute la disposition par celle d'une sauvegarde, en une seule transaction.
     * Retourne les identifiants de widgets Android de l'ancienne disposition, à libérer.
     */
    suspend fun restore(plan: RestorePlan): List<Int> = db.withTransaction {
        val oldWidgetIds = dao.allWidgetIds()
        dao.clearItems()
        dao.clearPages()
        plan.pages.forEachIndexed { index, items ->
            val pageId = dao.insertPage(HomePageEntity(position = index))
            items.forEach { insertPlanned(it, CONTAINER_DESKTOP, pageId) }
        }
        plan.dock.forEach { insertPlanned(it, CONTAINER_DOCK, null) }
        oldWidgetIds
    }

    private suspend fun insertPlanned(item: PlannedItem, container: Int, pageId: Long?) {
        val rect = if (container == CONTAINER_DOCK) CellRect(item.rect.x, 0) else item.rect
        when (item) {
            is PlannedItem.App -> dao.insertItem(appEntity(item.key, item.label, container, pageId, rect))
            is PlannedItem.Widget -> if (pageId != null) dao.insertItem(widgetEntity(item.kind, pageId, rect))
            is PlannedItem.Folder -> {
                val folderId = dao.insertItem(
                    HomeItemEntity(container = container, type = TYPE_FOLDER, pageId = pageId, title = item.title, cellX = rect.x, cellY = rect.y),
                )
                item.children.forEachIndexed { rank, child ->
                    dao.insertItem(
                        appEntity(child.key, child.label, CONTAINER_FOLDER, null, CellRect(rank, 0)).copy(folderId = folderId),
                    )
                }
            }
        }
    }

    private fun appEntity(key: AppKey, label: String, container: Int, pageId: Long?, rect: CellRect) = HomeItemEntity(
        container = container,
        type = TYPE_APP,
        pageId = pageId,
        component = HomeItemEntity.componentOf(key),
        userSerial = key.userSerial,
        title = label,
        cellX = rect.x,
        cellY = rect.y,
    )

    private fun widgetEntity(kind: String, pageId: Long, rect: CellRect) = HomeItemEntity(
        container = CONTAINER_DESKTOP,
        type = HomeItemEntity.TYPE_WIDGET_INTERNAL,
        pageId = pageId,
        widgetKind = kind,
        cellX = rect.x,
        cellY = rect.y,
        spanX = rect.spanX,
        spanY = rect.spanY,
    )

    companion object {
        const val MAX_FOLDER_TITLE = 40
    }
}
