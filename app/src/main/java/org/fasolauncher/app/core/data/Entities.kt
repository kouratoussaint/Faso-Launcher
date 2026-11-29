package org.fasolauncher.app.core.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.fasolauncher.app.core.model.AppKey

/** Page de l'écran d'accueil, ordonnée par [position]. */
@Entity(tableName = "home_pages")
data class HomePageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val position: Int,
)

/**
 * Élément de l'accueil : application, dossier, widget interne ou widget Android.
 *
 * - Bureau : [container] = DESKTOP, [pageId] et cellule ([cellX], [cellY], [spanX], [spanY]).
 * - Dock : [container] = DOCK, [cellX] = emplacement.
 * - Dossier : [container] = FOLDER, [folderId] = identifiant de l'élément dossier, [cellX] = rang.
 *
 * Un dossier est lui-même un élément de type FOLDER dont [title] est le nom (le tableau `Folder`
 * de l'architecture est ainsi fusionné ; voir ADR 0002).
 */
@Entity(
    tableName = "home_items",
    indices = [Index("pageId"), Index("folderId"), Index("component", "userSerial")],
)
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val container: Int,
    val type: Int,
    val pageId: Long? = null,
    val folderId: Long? = null,
    /** Composant `paquet/classe` pour les applications. */
    val component: String? = null,
    val userSerial: Long = 0,
    /** Libellé mis en cache (rendu immédiat) ou nom du dossier. */
    val title: String? = null,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    /** Identifiant AppWidget alloué par AppWidgetHost (type APPWIDGET). */
    val widgetId: Int? = null,
    /** Type de widget interne (horloge, date, batterie…) ou fournisseur du widget Android. */
    @ColumnInfo(name = "widgetKind") val widgetKind: String? = null,
) {
    val appKey: AppKey?
        get() {
            val c = component ?: return null
            val slash = c.indexOf('/')
            if (slash <= 0) return null
            return AppKey(c.substring(0, slash), c.substring(slash + 1), userSerial)
        }

    companion object {
        const val CONTAINER_DESKTOP = 0
        const val CONTAINER_DOCK = 1
        const val CONTAINER_FOLDER = 2

        const val TYPE_APP = 0
        const val TYPE_FOLDER = 1
        const val TYPE_WIDGET_INTERNAL = 2
        const val TYPE_APPWIDGET = 3

        fun componentOf(key: AppKey) = "${key.packageName}/${key.className}"
    }
}

/** Citation mise en favori (catalogue documentaire facultatif, données locales). */
@Entity(tableName = "favorite_quotes")
data class FavoriteQuoteEntity(
    @PrimaryKey val quoteId: String,
    val addedAt: Long,
)
