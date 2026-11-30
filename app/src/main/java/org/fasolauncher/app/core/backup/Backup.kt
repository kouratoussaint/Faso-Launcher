package org.fasolauncher.app.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.fasolauncher.app.core.data.GridSpec
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APP
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_APPWIDGET
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_FOLDER
import org.fasolauncher.app.core.data.HomeItemEntity.Companion.TYPE_WIDGET_INTERNAL
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.layout.CellRect
import org.fasolauncher.app.core.layout.GridLogic
import org.fasolauncher.app.core.layout.Placed
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings

/*
 * Sauvegarde locale de l'accueil (lot V2, P1 « sauvegarde locale export/import »).
 *
 * Fichier JSON écrit et relu UNIQUEMENT à la demande de l'utilisateur, à l'emplacement qu'il choisit
 * (sélecteur de documents du système). Il contient la disposition (pages, dock, dossiers, widgets
 * Faso), les réglages et les citations favorites. Il ne contient ni image, ni identifiant d'appareil,
 * ni widget d'autres applications (leurs autorisations sont propres à chaque appareil).
 */

@Serializable
data class BackupFile(
    val format: String = BackupCodec.FORMAT,
    val schemaVersion: Int = BackupCodec.SCHEMA_VERSION,
    val appVersion: String = "",
    val settings: BackupSettings = BackupSettings(),
    val pages: List<BackupPage> = emptyList(),
    val dock: List<BackupItem> = emptyList(),
    val favoriteQuotes: List<String> = emptyList(),
    /** Thèmes personnalisés (ajout compatible : absent des anciennes sauvegardes). */
    val customThemes: List<org.fasolauncher.app.core.theme.CustomTheme> = emptyList(),
)

@Serializable
data class BackupSettings(
    val gridColumns: Int = LauncherSettings.DEFAULT_COLUMNS,
    val gridRows: Int = LauncherSettings.DEFAULT_ROWS,
    val dockSlots: Int = LauncherSettings.DEFAULT_DOCK_SLOTS,
    val showDockAppsButton: Boolean = true,
    val showLabels: Boolean = true,
    val iconSizeDp: Int = LauncherSettings.DEFAULT_ICON_SIZE,
    val iconPackId: String = LauncherSettings.DEFAULT_ICON_PACK,
    val iconShape: String = LauncherSettings.DEFAULT_ICON_SHAPE,
    val themeId: String = LauncherSettings.DEFAULT_THEME,
    val darkMode: String = "THEME",
    val reduceMotion: Boolean = false,
    val soundsEnabled: Boolean = true,
    val swipeUpAction: String? = null,
    val swipeDownAction: String? = null,
    val doubleTapAction: String? = null,
    val drawerColumns: Int = LauncherSettings.DEFAULT_COLUMNS,
) {
    /** Grille décrite par la sauvegarde, bornée aux valeurs autorisées. */
    fun gridSpec() = GridSpec(
        columns = gridColumns.coerceIn(LauncherSettings.COLUMN_RANGE),
        rows = gridRows.coerceIn(LauncherSettings.ROW_RANGE),
        dockSlots = dockSlots.coerceIn(LauncherSettings.DOCK_RANGE),
    )
}

@Serializable
data class BackupPage(val items: List<BackupItem> = emptyList())

/** Élément : [type] = "app", "folder" ou "widget". Dans le dock, [x] est l'emplacement. */
@Serializable
data class BackupItem(
    val type: String,
    val component: String? = null,
    val title: String? = null,
    val x: Int = 0,
    val y: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val widgetKind: String? = null,
    val children: List<BackupItem> = emptyList(),
)

/** Raisons de refus d'un fichier, traduites par l'interface. */
enum class BackupError { INVALID, UNSUPPORTED_VERSION, TOO_LARGE, IO }

class BackupException(val error: BackupError) : Exception(error.name)

/** Résultat d'un export : éléments non exportables comptés pour en informer l'utilisateur. */
data class ExportResult(val file: BackupFile, val skippedAndroidWidgets: Int, val skippedOtherProfiles: Int)

/** Élément prêt à être inséré lors d'une restauration. */
sealed interface PlannedItem {
    val rect: CellRect

    data class App(val key: AppKey, val label: String, override val rect: CellRect) : PlannedItem
    data class Folder(val title: String, val children: List<App>, override val rect: CellRect) : PlannedItem
    data class Widget(val kind: String, override val rect: CellRect) : PlannedItem
}

/** Bilan d'une restauration, présenté à l'utilisateur. */
data class RestoreReport(val restored: Int, val missingApps: Int, val rejected: Int)

data class RestorePlan(
    val spec: GridSpec,
    val pages: List<List<PlannedItem>>,
    val dock: List<PlannedItem>,
    val report: RestoreReport,
)

object BackupCodec {
    const val FORMAT = "faso-launcher-sauvegarde"
    const val SCHEMA_VERSION = 1
    const val MAX_BYTES = 1_000_000
    const val MAX_PAGES = 20
    const val MAX_ITEMS = 1_000
    const val MIME = "application/json"

    /** Widgets Faso restaurables (les widgets d'autres applications ne le sont pas). */
    val INTERNAL_WIDGETS = setOf("clock", "date", "battery", "quote", "weather")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    // ------------------------------------------------------------------ export

    fun export(
        layout: HomeLayout,
        settings: LauncherSettings,
        favoriteQuotes: List<String>,
        appVersion: String,
        ownUserSerial: Long,
        customThemes: List<org.fasolauncher.app.core.theme.CustomTheme> = emptyList(),
    ): ExportResult {
        var androidWidgets = 0
        var otherProfiles = 0

        fun app(e: HomeItemEntity, x: Int, y: Int): BackupItem? {
            if (e.userSerial != ownUserSerial) {
                otherProfiles++
                return null
            }
            val component = e.component ?: return null
            return BackupItem(type = "app", component = component, title = e.title, x = x, y = y)
        }

        fun item(e: HomeItemEntity): BackupItem? = when (e.type) {
            TYPE_APP -> app(e, e.cellX, e.cellY)
            TYPE_FOLDER -> BackupItem(
                type = "folder",
                title = e.title,
                x = e.cellX,
                y = e.cellY,
                children = layout.folders[e.id].orEmpty().mapIndexedNotNull { i, child -> app(child, i, 0) },
            )
            TYPE_WIDGET_INTERNAL -> BackupItem(
                type = "widget",
                widgetKind = e.widgetKind,
                x = e.cellX,
                y = e.cellY,
                spanX = e.spanX,
                spanY = e.spanY,
            )
            TYPE_APPWIDGET -> {
                androidWidgets++
                null
            }
            else -> null
        }

        val file = BackupFile(
            appVersion = appVersion,
            customThemes = customThemes,
            settings = BackupSettings(
                gridColumns = settings.gridColumns,
                gridRows = settings.gridRows,
                dockSlots = settings.dockSlots,
                showDockAppsButton = settings.showDockAppsButton,
                showLabels = settings.showLabels,
                iconSizeDp = settings.iconSizeDp,
                iconPackId = settings.iconPackId,
                iconShape = settings.iconShape,
                themeId = settings.themeId,
                darkMode = settings.darkMode.name,
                reduceMotion = settings.reduceMotion,
                soundsEnabled = settings.soundsEnabled,
                swipeUpAction = settings.swipeUpAction,
                swipeDownAction = settings.swipeDownAction,
                doubleTapAction = settings.doubleTapAction,
                drawerColumns = settings.drawerColumns,
            ),
            pages = layout.pages.map { page -> BackupPage(page.items.sortedWith(compareBy({ it.cellY }, { it.cellX })).mapNotNull(::item)) },
            dock = layout.dock.mapNotNull(::item),
            favoriteQuotes = favoriteQuotes,
        )
        return ExportResult(file, androidWidgets, otherProfiles)
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    // ------------------------------------------------------------------ lecture

    /** Lit et valide un fichier ; lève [BackupException] s'il est illisible, trop gros ou inconnu. */
    fun decode(text: String): BackupFile {
        if (text.length > MAX_BYTES) throw BackupException(BackupError.TOO_LARGE)
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (_: Exception) {
            throw BackupException(BackupError.INVALID)
        }
        if (file.format != FORMAT) throw BackupException(BackupError.INVALID)
        if (file.schemaVersion < 1 || file.schemaVersion > SCHEMA_VERSION) throw BackupException(BackupError.UNSUPPORTED_VERSION)
        val itemCount = file.pages.sumOf { p -> p.items.sumOf { 1 + it.children.size } } + file.dock.sumOf { 1 + it.children.size }
        if (file.pages.size > MAX_PAGES || itemCount > MAX_ITEMS || file.favoriteQuotes.size > MAX_ITEMS) {
            throw BackupException(BackupError.TOO_LARGE)
        }
        return file
    }

    // ------------------------------------------------------------------ restauration

    /**
     * Construit le plan de restauration pour CET appareil.
     *
     * @param resolve composant exporté (« paquet/classe ») → application installée ici, ou null.
     * @param labelOf libellé actuel de l'application, si disponible.
     *
     * Les applications absentes sont ignorées (un dossier réduit à une application redevient une
     * icône, un dossier vide disparaît) ; tout élément hors grille, en collision ou d'un type inconnu
     * est écarté. Il reste toujours au moins une page.
     */
    fun plan(file: BackupFile, resolve: (String) -> AppKey?, labelOf: (AppKey) -> String?): RestorePlan {
        val spec = file.settings.gridSpec()
        var restored = 0
        var missing = 0
        var rejected = 0

        fun rectOf(item: BackupItem, spanX: Int = 1, spanY: Int = 1): CellRect? =
            if (item.x < 0 || item.y < 0 || spanX < 1 || spanY < 1) null else CellRect(item.x, item.y, spanX, spanY)

        fun resolveApp(item: BackupItem, rect: CellRect): PlannedItem.App? {
            val key = item.component?.let(resolve)
            if (key == null) {
                missing++
                return null
            }
            return PlannedItem.App(key, labelOf(key) ?: item.title ?: key.packageName, rect)
        }

        fun convert(item: BackupItem, inDock: Boolean): PlannedItem? {
            val rect = rectOf(item, if (inDock) 1 else item.spanX, if (inDock) 1 else item.spanY)
            if (rect == null) {
                rejected++
                return null
            }
            return when (item.type) {
                "app" -> resolveApp(item, rect)
                "folder" -> {
                    val children = item.children.filter { it.type == "app" }.mapNotNull { resolveApp(it, CellRect(0, 0)) }
                    rejected += item.children.count { it.type != "app" }
                    when (children.size) {
                        0 -> null
                        1 -> children.single().copy(rect = rect)
                        else -> PlannedItem.Folder(item.title?.take(60).orEmpty(), children, rect)
                    }
                }
                "widget" -> {
                    if (!inDock && item.widgetKind in INTERNAL_WIDGETS) {
                        PlannedItem.Widget(item.widgetKind!!, rect)
                    } else {
                        rejected++
                        null
                    }
                }
                else -> {
                    rejected++
                    null
                }
            }
        }

        fun count(p: PlannedItem) {
            restored += if (p is PlannedItem.Folder) p.children.size else 1
        }

        val pages = file.pages.map { page ->
            val placed = mutableListOf<Placed>()
            page.items.mapNotNull { convert(it, inDock = false) }.filter { p ->
                val ok = GridLogic.canPlace(placed, p.rect, spec.columns, spec.rows)
                if (ok) {
                    placed += Placed(placed.size.toLong(), p.rect)
                    count(p)
                } else {
                    rejected++
                }
                ok
            }
        }.filter { it.isNotEmpty() }.ifEmpty { listOf(emptyList()) }

        val usedSlots = mutableSetOf<Int>()
        val dock = file.dock.mapNotNull { convert(it, inDock = true) }.filter { p ->
            val slot = p.rect.x
            val ok = p !is PlannedItem.Widget && slot in 0 until spec.dockSlots && usedSlots.add(slot)
            if (ok) count(p) else rejected++
            ok
        }

        return RestorePlan(spec, pages, dock, RestoreReport(restored, missing, rejected))
    }
}
