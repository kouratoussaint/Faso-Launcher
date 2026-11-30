package org.fasolauncher.app.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DESKTOP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DOCK
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_FOLDER
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_FOLDER
import org.fasolauncher.app.core.layout.CellRect
import org.fasolauncher.app.core.model.AppKey
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeLayoutRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: FasoDatabase
    private lateinit var repo: HomeLayoutRepository
    private val spec = GridSpec(columns = 4, rows = 5, dockSlots = 4)

    private fun key(n: Int, pkg: String = "com.exemple.app$n") = AppKey(pkg, "$pkg.Main", 0)
    private fun app(n: Int) = DefaultEntry.App(key(n), "App $n")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, FasoDatabase::class.java).allowMainThreadQueries().build()
        repo = HomeLayoutRepository(db)
    }

    @After
    fun tearDown() = db.close()

    private fun assertNoOverlap(layout: HomeLayout) {
        layout.pages.forEach { page ->
            val rects = page.items.map { it.id to CellRect(it.cellX, it.cellY, it.spanX, it.spanY) }
            rects.forEach { (id, r) ->
                assertTrue("$id hors grille", r.fitsIn(spec.columns, spec.rows))
                rects.filter { it.first != id }.forEach { (other, o) -> assertFalse("$id chevauche $other", r.overlaps(o)) }
            }
        }
    }

    @Test
    fun `initialisation unique avec widget, applications et dock`() = runBlocking {
        val created = repo.initializeIfEmpty(
            spec,
            desktop = listOf(DefaultEntry.Widget("clock", 4, 2), app(1), app(2), app(3), app(4), app(5)),
            dock = listOf(app(10), app(11), app(12), app(13), app(14)),
        )
        assertTrue(created)
        assertFalse(repo.initializeIfEmpty(spec, listOf(app(99)), emptyList()))
        val layout = repo.snapshot()
        assertEquals(1, layout.pages.size)
        val page = layout.pages.single()
        assertEquals(6, page.items.size)
        val widget = page.items.single { it.type == HomeItemEntity.TYPE_WIDGET_INTERNAL }
        assertEquals(CellRect(0, 0, 4, 2), CellRect(widget.cellX, widget.cellY, widget.spanX, widget.spanY))
        // Applications sur les deux dernières lignes.
        assertTrue(page.items.filter { it.type == HomeItemEntity.TYPE_APP }.all { it.cellY >= 3 })
        assertEquals(4, layout.dock.size) // limité au nombre d'emplacements
        assertEquals(listOf(0, 1, 2, 3), layout.dock.map { it.cellX })
        assertNoOverlap(layout)
    }

    @Test
    fun `ajout sur la premiere place libre puis nouvelle page quand la grille est pleine`() = runBlocking {
        repo.initializeIfEmpty(spec, emptyList(), emptyList())
        repeat(20) { repo.addApp(key(it), "App $it", spec, null) }
        assertEquals(1, repo.snapshot().pages.size)
        val pageId = repo.addApp(key(100), "App 100", spec, null)
        val layout = repo.snapshot()
        assertEquals(2, layout.pages.size)
        assertEquals(layout.pages[1].id, pageId)
        assertNoOverlap(layout)
    }

    @Test
    fun `deplacement refuse en cas de collision et accepte sur cellule libre`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(DefaultEntry.Widget("clock", 4, 2), app(1), app(2)), emptyList())
        val page = repo.snapshot().pages.single()
        val a = page.items.first { it.title == "App 1" }
        val b = page.items.first { it.title == "App 2" }
        assertFalse(repo.moveToDesktop(a.id, page.id, b.cellX, b.cellY, spec))     // occupé
        assertFalse(repo.moveToDesktop(a.id, page.id, 1, 1, spec))                 // dans le widget
        assertFalse(repo.moveToDesktop(a.id, page.id, 4, 0, spec))                 // hors grille
        assertTrue(repo.moveToDesktop(a.id, page.id, 2, 2, spec))
        val moved = repo.snapshot().item(a.id)!!
        assertEquals(2 to 2, moved.cellX to moved.cellY)
        assertNoOverlap(repo.snapshot())
    }

    @Test
    fun `dossier cree par depot, enrichi, renomme puis dissous`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(app(1), app(2), app(3)), emptyList())
        val items = repo.snapshot().pages.single().items
        val a = items.first { it.title == "App 1" }
        val b = items.first { it.title == "App 2" }
        val c = items.first { it.title == "App 3" }

        assertEquals(DropResult.FOLDER_CREATED, repo.dropOnItem(a.id, b.id, spec, "Dossier"))
        var layout = repo.snapshot()
        val folder = layout.pages.single().items.single { it.type == TYPE_FOLDER }
        assertEquals(b.cellX to b.cellY, folder.cellX to folder.cellY) // à la place de la cible
        assertEquals(listOf(b.id, a.id), layout.folders[folder.id]!!.map { it.id })

        assertEquals(DropResult.ADDED_TO_FOLDER, repo.dropOnItem(c.id, folder.id, spec, "Dossier"))
        repo.renameFolder(folder.id, "  Outils  ")
        layout = repo.snapshot()
        assertEquals("Outils", layout.item(folder.id)!!.title)
        assertEquals(3, layout.folders[folder.id]!!.size)

        // Un dossier ne peut pas être déposé dans un dossier.
        assertEquals(DropResult.REJECTED, repo.dropOnItem(folder.id, b.id, spec, "Dossier"))

        assertTrue(repo.removeFromFolder(c.id, spec, null))
        assertTrue(repo.removeFromFolder(a.id, spec, null))
        layout = repo.snapshot()
        // Il ne reste qu'une application : le dossier est remplacé par elle, à sa place.
        assertNull(layout.item(folder.id))
        val restored = layout.item(b.id)!!
        assertEquals(CONTAINER_DESKTOP, restored.container)
        assertEquals(folder.cellX to folder.cellY, restored.cellX to restored.cellY)
        assertTrue(layout.folders.isEmpty())
        assertNoOverlap(layout)
    }

    @Test
    fun `retirer un dossier retire ses raccourcis et un widget libere son identifiant`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(app(1), app(2)), emptyList())
        val items = repo.snapshot().pages.single().items
        repo.dropOnItem(items[0].id, items[1].id, spec, "Dossier")
        val folder = repo.snapshot().pages.single().items.single { it.type == TYPE_FOLDER }
        assertTrue(repo.removeItem(folder.id, spec).isEmpty())
        assertTrue(repo.snapshot().pages.single().items.isEmpty())
        assertTrue(repo.snapshot().folders.isEmpty())

        val widgetItem = repo.addWidget("provider", 2, 2, spec, null, appWidgetId = 42)
        assertNotNull(widgetItem)
        assertEquals(listOf(42), repo.removeItem(widgetItem!!, spec))
    }

    @Test
    fun `un widget sans place sur la page courante va sur une nouvelle page, que pageOf indique`() = runBlocking {
        repo.initializeIfEmpty(spec, (1..19).map { app(it) }, emptyList())
        val first = repo.snapshot().pages.single().id
        val widget = repo.addWidget("battery", 2, 2, spec, first)!!
        val pages = repo.snapshot().pages
        assertEquals(2, pages.size)
        assertEquals(pages[1].id, repo.pageOf(widget))
        // Un élément du dock n'est sur aucune page.
        val pageOfNew = repo.addApp(key(50), "Dock", spec, first)
        val docked = repo.snapshot().pages.first { it.id == pageOfNew }.items.single { it.appKey == key(50) }.id
        assertEquals(pageOfNew, repo.pageOf(docked))
        repo.moveToDock(docked, 0, spec)
        assertNull(repo.pageOf(docked))
    }

    @Test
    fun `desinstallation supprime les raccourcis partout sans toucher aux paquets proches`() = runBlocking {
        val target = AppKey("com.a_b", "com.a_b.Main", 0)
        val similar = AppKey("com.aXb", "com.aXb.Main", 0)
        repo.initializeIfEmpty(
            spec,
            listOf(DefaultEntry.App(target, "Cible"), DefaultEntry.App(similar, "Proche"), app(3)),
            listOf(DefaultEntry.App(target, "Cible")),
        )
        val items = repo.snapshot().pages.single().items
        // Cible également dans un dossier avec l'application 3.
        repo.dropOnItem(items.first { it.title == "Cible" }.id, items.first { it.title == "App 3" }.id, spec, "Dossier")

        val removed = repo.removePackage("com.a_b", 0, spec)
        assertEquals(2, removed)
        val layout = repo.snapshot()
        assertTrue(layout.dock.isEmpty())
        assertNotNull(layout.pages.single().items.firstOrNull { it.title == "Proche" })
        // Le dossier réduit à « App 3 » a été dissous.
        assertTrue(layout.folders.isEmpty())
        assertEquals(CONTAINER_DESKTOP, layout.pages.single().items.first { it.title == "App 3" }.container)
    }

    @Test
    fun `nettoyage des applications desinstallees hors execution`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(app(1), app(2), app(3)), emptyList())
        val removed = repo.pruneUninstalled(spec) { k ->
            when (k.packageName) {
                "com.exemple.app1" -> false   // désinstallée
                "com.exemple.app2" -> null    // état inconnu : conservée
                else -> true
            }
        }
        assertEquals(1, removed)
        assertEquals(setOf("App 2", "App 3"), repo.snapshot().pages.single().items.map { it.title }.toSet())
    }

    @Test
    fun `dock emplacements libres uniquement et reduction du dock`() = runBlocking {
        val spec5 = spec.copy(dockSlots = 5)
        repo.initializeIfEmpty(spec5, listOf(app(1)), listOf(app(10), app(11)))
        val desktopApp = repo.snapshot().pages.single().items.single()
        assertFalse(repo.moveToDock(desktopApp.id, 0, spec5)) // occupé
        assertFalse(repo.moveToDock(desktopApp.id, 5, spec5)) // hors dock
        assertTrue(repo.moveToDock(desktopApp.id, 4, spec5))
        assertEquals(CONTAINER_DOCK, repo.snapshot().item(desktopApp.id)!!.container)

        repo.reflow(spec) // dock ramené à 4 emplacements
        val layout = repo.snapshot()
        assertEquals(CONTAINER_DESKTOP, layout.item(desktopApp.id)!!.container)
        assertEquals(2, layout.dock.size)
    }

    @Test
    fun `reagencement d'une grille 5x6 vers 4x5 sans perte ni chevauchement`() = runBlocking {
        val big = GridSpec(5, 6, 4)
        repo.initializeIfEmpty(big, listOf(DefaultEntry.Widget("clock", 5, 2)), emptyList())
        repeat(28) { repo.addApp(key(it), "App $it", big, null) }
        val before = repo.snapshot().pages.flatMap { it.items }.map { it.id }.toSet()
        repo.reflow(spec)
        val after = repo.snapshot()
        assertEquals(before, after.pages.flatMap { it.items }.map { it.id }.toSet())
        assertNoOverlap(after)
        assertEquals(4, after.pages.first().items.first { it.type == HomeItemEntity.TYPE_WIDGET_INTERNAL }.spanX)
    }

    @Test
    fun `pages ajout et suppression d'une page vide uniquement`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(app(1)), emptyList())
        val first = repo.snapshot().pages.single().id
        val second = repo.addPage()
        assertFalse(repo.deletePageIfEmpty(first)) // non vide
        assertTrue(repo.deletePageIfEmpty(second))
        assertFalse(repo.deletePageIfEmpty(first))
        assertEquals(1, repo.snapshot().pages.size)
    }

    @Test
    fun `redimensionnement de widget sans collision`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(DefaultEntry.Widget("clock", 2, 2), app(1)), emptyList())
        val widget = repo.snapshot().pages.single().items.first { it.type == HomeItemEntity.TYPE_WIDGET_INTERNAL }
        assertTrue(repo.resizeWidget(widget.id, 4, 2, spec))
        assertFalse(repo.resizeWidget(widget.id, 5, 2, spec)) // déborde
        assertEquals(4, repo.snapshot().item(widget.id)!!.spanX)
    }

    @Test
    fun `disposition restauree apres fermeture et reouverture de la base`() = runBlocking {
        val name = "restart-test.db"
        context.deleteDatabase(name)
        val first = Room.databaseBuilder(context, FasoDatabase::class.java, name).allowMainThreadQueries().build()
        val r1 = HomeLayoutRepository(first)
        r1.initializeIfEmpty(spec, listOf(app(1), app(2)), listOf(app(3)))
        val items = r1.snapshot().pages.single().items
        r1.dropOnItem(items[0].id, items[1].id, spec, "Favoris")
        val expected = r1.snapshot()
        first.close()

        val second = Room.databaseBuilder(context, FasoDatabase::class.java, name).allowMainThreadQueries().build()
        val restored = HomeLayoutRepository(second).snapshot()
        assertEquals(expected, restored)
        assertEquals("Favoris", restored.pages.single().items.single { it.type == TYPE_FOLDER }.title)
        assertEquals(CONTAINER_FOLDER, restored.folders.values.single().first().container)
        second.close()
        context.deleteDatabase(name)
        Unit
    }

    @Test
    fun `sauvegarde puis restauration reproduit la disposition et libere les anciens widgets`() = runBlocking {
        repo.initializeIfEmpty(
            spec,
            listOf(DefaultEntry.Widget("clock", 4, 2), app(1), app(2), app(3)),
            listOf(app(10), app(11)),
        )
        val items = repo.snapshot().pages.single().items.filter { it.type == HomeItemEntity.TYPE_APP }
        repo.dropOnItem(items[1].id, items[2].id, spec, "Outils")
        repo.addWidget("provider", 2, 2, spec, null, appWidgetId = 77)
        val before = repo.snapshot()

        val exported = org.fasolauncher.app.core.backup.BackupCodec.export(
            before, org.fasolauncher.app.core.prefs.LauncherSettings(), emptyList(), "test", ownUserSerial = 0,
        )
        assertEquals(1, exported.skippedAndroidWidgets)
        val plan = org.fasolauncher.app.core.backup.BackupCodec.plan(exported.file, { c ->
            AppKey(c.substringBefore('/'), c.substringAfter('/'), 0)
        }) { null }

        // Disposition différente avant restauration.
        repo.clearAll()
        repo.initializeIfEmpty(spec, listOf(app(50)), emptyList())

        val freed = repo.restore(plan)
        assertTrue(freed.isEmpty()) // clearAll avait déjà rendu l'identifiant 77
        val after = repo.snapshot()
        fun describe(l: HomeLayout) = l.pages.map { p ->
            p.items.filter { it.type != HomeItemEntity.TYPE_APPWIDGET }
                .map { e -> listOf(e.type, e.component, e.title.takeIf { e.type == TYPE_FOLDER }, e.widgetKind, e.cellX, e.cellY, e.spanX, e.spanY) }
                .sortedBy { it.toString() }
        } to l.dock.map { it.component to it.cellX }
        assertEquals(describe(before), describe(after))
        val folder = after.pages.single().items.single { it.type == TYPE_FOLDER }
        assertEquals(before.folders.values.single().map { it.component }, after.folders[folder.id]!!.map { it.component })
        assertNoOverlap(after)

        // Une restauration libère les widgets Android de la disposition remplacée.
        repo.addWidget("provider", 1, 1, spec, null, appWidgetId = 88)
        assertEquals(listOf(88), repo.restore(plan))
    }

    @Test
    fun `pages deplacees et page supprimee avec son contenu, jamais la derniere`() = runBlocking {
        repo.initializeIfEmpty(spec, listOf(app(1), app(2)), emptyList())
        val first = repo.snapshot().pages.single().id
        val second = repo.addPage()
        val third = repo.addPage()
        repo.addApp(key(30), "Trente", spec, second)
        repo.addWidget("provider", 1, 1, spec, second, appWidgetId = 55)
        assertEquals(listOf(first, second, third), repo.snapshot().pages.map { it.id })

        assertTrue(repo.movePage(third, 0))
        assertEquals(listOf(third, first, second), repo.snapshot().pages.map { it.id })
        assertFalse("Déjà à cette place", repo.movePage(third, 0))
        assertTrue(repo.movePage(third, 99)) // borné à la dernière position
        assertEquals(listOf(first, second, third), repo.snapshot().pages.map { it.id })

        val freed = repo.deletePageWithItems(second, spec)
        assertEquals(listOf(55), freed)
        val after = repo.snapshot()
        assertEquals(listOf(first, third), after.pages.map { it.id })
        assertEquals(listOf(0, 1), after.pages.map { it.position })
        assertTrue(after.pages.flatMap { it.items }.none { it.appKey == key(30) })

        assertEquals(emptyList<Int>(), repo.deletePageWithItems(third, spec))
        assertNull("La dernière page est conservée", repo.deletePageWithItems(first, spec))
        assertEquals(2, repo.snapshot().pages.single().items.size)
    }
}
