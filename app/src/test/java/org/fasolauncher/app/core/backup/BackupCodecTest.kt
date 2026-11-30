package org.fasolauncher.app.core.backup

import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DESKTOP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_DOCK
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.CONTAINER_FOLDER
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APPWIDGET
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_FOLDER
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_WIDGET_INTERNAL
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.data.HomePage
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {

    private fun app(id: Long, pkg: String, x: Int, y: Int, container: Int = CONTAINER_DESKTOP, folderId: Long? = null, serial: Long = 0) =
        HomeItemEntity(
            id = id, container = container, type = TYPE_APP, pageId = if (container == CONTAINER_DESKTOP) 1 else null,
            folderId = folderId, component = "$pkg/$pkg.Main", userSerial = serial, title = pkg, cellX = x, cellY = y,
        )

    private val layout = HomeLayout(
        pages = listOf(
            HomePage(
                1, 0,
                listOf(
                    HomeItemEntity(id = 10, container = CONTAINER_DESKTOP, type = TYPE_WIDGET_INTERNAL, pageId = 1, widgetKind = "clock", spanX = 4, spanY = 2),
                    app(11, "com.a", 0, 2),
                    HomeItemEntity(id = 12, container = CONTAINER_DESKTOP, type = TYPE_FOLDER, pageId = 1, title = "Outils", cellX = 1, cellY = 2),
                    HomeItemEntity(id = 13, container = CONTAINER_DESKTOP, type = TYPE_APPWIDGET, pageId = 1, widgetId = 7, widgetKind = "x/y", cellX = 0, cellY = 3, spanX = 2, spanY = 2),
                    app(14, "com.travail", 3, 2, serial = 10),
                ),
            ),
        ),
        dock = listOf(app(20, "com.tel", 0, 0, CONTAINER_DOCK), app(21, "com.sms", 1, 0, CONTAINER_DOCK)),
        folders = mapOf(12L to listOf(app(30, "com.b", 0, 0, CONTAINER_FOLDER, 12), app(31, "com.c", 1, 0, CONTAINER_FOLDER, 12))),
    )

    private val settings = LauncherSettings(onboardingDone = true, gridColumns = 5, themeId = "faso_prestige", darkMode = DarkMode.DARK)

    private fun exported() = BackupCodec.export(layout, settings, listOf("q1"), "1.0.0", ownUserSerial = 0)

    private fun installed(vararg pkgs: String): (String) -> AppKey? = { component ->
        val pkg = component.substringBefore('/')
        if (pkg in pkgs) AppKey(pkg, component.substringAfter('/'), 0) else null
    }

    @Test
    fun `export complet sauf widgets d'autres applis et profil professionnel, aller-retour JSON fidele`() {
        val r = exported()
        assertEquals(1, r.skippedAndroidWidgets)
        assertEquals(1, r.skippedOtherProfiles)
        val page = r.file.pages.single().items
        assertEquals(listOf("widget", "app", "folder"), page.map { it.type })
        assertEquals(listOf("com.b/com.b.Main", "com.c/com.c.Main"), page[2].children.map { it.component })
        assertEquals(listOf(0, 1), r.file.dock.map { it.x })
        assertEquals(5, r.file.settings.gridColumns)
        assertEquals("DARK", r.file.settings.darkMode)
        assertEquals(r.file, BackupCodec.decode(BackupCodec.encode(r.file)))
        // Aucune donnée propre à l'appareil : ni identifiant de widget, ni profil.
        val text = BackupCodec.encode(r.file)
        assertTrue("widgetId" !in text && "userSerial" !in text && "com.travail" !in text)
    }

    @Test
    fun `restauration complete quand toutes les applis sont presentes`() {
        val plan = BackupCodec.plan(exported().file, installed("com.a", "com.b", "com.c", "com.tel", "com.sms")) { null }
        assertEquals(5, plan.spec.columns)
        val items = plan.pages.single()
        assertTrue(items[0] is PlannedItem.Widget)
        assertEquals(2, (items[2] as PlannedItem.Folder).children.size)
        assertEquals(2, plan.dock.size)
        assertEquals(RestoreReport(restored = 6, missingApps = 0, rejected = 0), plan.report)
    }

    @Test
    fun `applis absentes ignorees, dossier reduit a une appli devenu icone`() {
        val plan = BackupCodec.plan(exported().file, installed("com.b", "com.tel")) { "Libellé local" }
        val items = plan.pages.single()
        assertEquals(2, items.size) // horloge + com.b (l'ancien dossier) ; com.a absente
        val single = items[1] as PlannedItem.App
        assertEquals("com.b", single.key.packageName)
        assertEquals("Libellé local", single.label)
        assertEquals(1, single.rect.x) // place du dossier conservée
        assertEquals(listOf("com.tel"), plan.dock.map { (it as PlannedItem.App).key.packageName })
        assertEquals(3, plan.report.missingApps)
    }

    @Test
    fun `collisions, hors grille, types inconnus et doublons du dock ecartes`() {
        val file = BackupFile(
            settings = BackupSettings(gridColumns = 4, gridRows = 5),
            pages = listOf(
                BackupPage(
                    listOf(
                        BackupItem("app", "com.a/com.a.Main", x = 0, y = 0),
                        BackupItem("app", "com.b/com.b.Main", x = 0, y = 0), // collision
                        BackupItem("app", "com.c/com.c.Main", x = 4, y = 0), // hors grille
                        BackupItem("widget", widgetKind = "inconnu", x = 1, y = 1),
                        BackupItem("widget", widgetKind = "battery", x = 2, y = 2, spanX = 2, spanY = 2),
                        BackupItem("script", x = 3, y = 4),
                        BackupItem("app", "com.d/com.d.Main", x = -1, y = 0),
                    ),
                ),
                BackupPage(emptyList()),
            ),
            dock = listOf(
                BackupItem("app", "com.e/com.e.Main", x = 0),
                BackupItem("app", "com.f/com.f.Main", x = 0), // emplacement déjà pris
                BackupItem("app", "com.g/com.g.Main", x = 9), // emplacement inexistant
            ),
        )
        val plan = BackupCodec.plan(file, installed("com.a", "com.b", "com.c", "com.d", "com.e", "com.f", "com.g")) { null }
        assertEquals(1, plan.pages.size) // page vide supprimée
        assertEquals(2, plan.pages.single().size)
        assertEquals(1, plan.dock.size)
        assertEquals(RestoreReport(restored = 3, missingApps = 0, rejected = 7), plan.report)
    }

    @Test
    fun `il reste toujours une page`() {
        val plan = BackupCodec.plan(BackupFile(), installed()) { null }
        assertEquals(listOf(emptyList<PlannedItem>()), plan.pages)
    }

    @Test
    fun `fichiers refuses avec une raison precise`() {
        fun reason(text: String): BackupError = try {
            BackupCodec.decode(text)
            fail("accepté : $text")
            throw IllegalStateException()
        } catch (e: BackupException) {
            e.error
        }
        assertEquals(BackupError.INVALID, reason("pas du json"))
        assertEquals(BackupError.INVALID, reason("""{"format":"autre-chose","schemaVersion":1}"""))
        assertEquals(BackupError.UNSUPPORTED_VERSION, reason("""{"format":"faso-launcher-sauvegarde","schemaVersion":2}"""))
        assertEquals(BackupError.UNSUPPORTED_VERSION, reason("""{"format":"faso-launcher-sauvegarde","schemaVersion":0}"""))
        assertEquals(BackupError.TOO_LARGE, reason("x".repeat(BackupCodec.MAX_BYTES + 1)))
        val tooManyPages = BackupFile(pages = List(BackupCodec.MAX_PAGES + 1) { BackupPage() })
        assertEquals(BackupError.TOO_LARGE, reason(BackupCodec.encode(tooManyPages)))
        // Champs inconnus d'une version future tolérés.
        BackupCodec.decode("""{"format":"faso-launcher-sauvegarde","schemaVersion":1,"nouveau":true}""")
    }

    @Test
    fun `themes personnalises exportes et relus, anciennes sauvegardes sans themes acceptees`() {
        val theme = org.fasolauncher.app.core.theme.CustomTheme("custom_abcd1234", "Sahel", 0xFF3A2410.toInt(), 0xFFFCD116.toInt(), "original")
        val file = BackupCodec.export(layout, settings, emptyList(), "1.0.0", ownUserSerial = 0, customThemes = listOf(theme)).file
        assertEquals(listOf(theme), BackupCodec.decode(BackupCodec.encode(file)).customThemes)
        val old = BackupCodec.encode(file).replace(Regex(",?\\s*\"customThemes\"\\s*:\\s*\\[[^\\]]*\\]"), "")
        assertTrue(old.contains("Sahel").not())
        assertEquals(emptyList<org.fasolauncher.app.core.theme.CustomTheme>(), BackupCodec.decode(old).customThemes)
    }
}
