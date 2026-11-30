package org.fasolauncher.app.core.backup

import android.content.ContentResolver
import android.net.Uri
import android.os.Process
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fasolauncher.app.core.apps.AppsRepository
import org.fasolauncher.app.core.data.FavoriteDao
import org.fasolauncher.app.core.data.FavoriteQuoteEntity
import org.fasolauncher.app.core.data.HomeLayoutRepository
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureCodec
import org.fasolauncher.app.core.gestures.GestureKind
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.prefs.SettingsRepository
import org.fasolauncher.app.core.theme.CustomThemeRegistry
import org.fasolauncher.app.core.theme.CustomThemeRepository
import org.fasolauncher.app.core.theme.CustomThemeValidator
import org.fasolauncher.app.core.theme.ThemeCatalog
import org.fasolauncher.app.core.widgets.WidgetHostManager

/**
 * Écrit et relit une sauvegarde dans le document choisi par l'utilisateur (sélecteur du système :
 * aucune autorisation de stockage). Rien n'est envoyé ailleurs.
 */
class BackupManager(
    private val resolver: ContentResolver,
    private val settings: SettingsRepository,
    private val layout: HomeLayoutRepository,
    private val favorites: FavoriteDao,
    private val apps: AppsRepository,
    private val widgets: WidgetHostManager,
    private val appVersion: String,
    private val customThemes: CustomThemeRepository,
) {

    private val ownSerial: Long get() = apps.serialOf(Process.myUserHandle())

    suspend fun export(uri: Uri): ExportResult = withContext(Dispatchers.IO) {
        val result = BackupCodec.export(layout.snapshot(), settings.current(), favorites.ids(), appVersion, ownSerial, CustomThemeRegistry.all())
        val bytes = BackupCodec.encode(result.file).toByteArray(Charsets.UTF_8)
        try {
            val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull() ?: resolver.openOutputStream(uri)
            stream?.use { it.write(bytes) } ?: throw BackupException(BackupError.IO)
        } catch (_: IOException) {
            throw BackupException(BackupError.IO)
        } catch (_: SecurityException) {
            throw BackupException(BackupError.IO)
        }
        result
    }

    /** Remplace l'accueil, les réglages et les favoris par ceux du fichier. */
    suspend fun import(uri: Uri): RestoreReport = withContext(Dispatchers.IO) {
        val text = try {
            resolver.openInputStream(uri)?.use { readLimited(it) } ?: throw BackupException(BackupError.IO)
        } catch (_: IOException) {
            throw BackupException(BackupError.IO)
        } catch (_: SecurityException) {
            throw BackupException(BackupError.IO)
        }
        val file = BackupCodec.decode(text)
        val plan = BackupCodec.plan(file, ::resolve, apps::labelOf)
        // Disposition d'abord (elle correspond déjà à la grille restaurée), puis réglages.
        layout.restore(plan).forEach(widgets::deleteId)
        // Thèmes personnalisés avant les réglages : le thème actif restauré peut en faire partie.
        val themes = CustomThemeValidator.sanitizeAll(file.customThemes) { IconPacks.byId(it) != null }
        customThemes.merge(themes)
        settings.restore(remapGestures(sanitize(file.settings, CustomThemeRegistry.themes.keys.toSet())))
        favorites.clear()
        file.favoriteQuotes.distinct().forEachIndexed { i, id ->
            favorites.add(FavoriteQuoteEntity(id.take(MAX_ID), System.currentTimeMillis() - i))
        }
        plan.report
    }

    /** Gestes « ouvrir une application » rattachés à l'application installée ici, sinon désactivés. */
    private fun remapGestures(s: BackupSettings): BackupSettings {
        fun remap(kind: GestureKind, value: String?): String? = when (val a = GestureCodec.decode(kind, value)) {
            is GestureAction.App -> resolve("${a.key.packageName}/${a.key.className}")
                ?.let { GestureCodec.encode(GestureAction.App(it)) } ?: GestureCodec.encode(GestureAction.None)
            else -> value
        }
        return s.copy(
            swipeUpAction = remap(GestureKind.SWIPE_UP, s.swipeUpAction),
            swipeDownAction = remap(GestureKind.SWIPE_DOWN, s.swipeDownAction),
            doubleTapAction = remap(GestureKind.DOUBLE_TAP, s.doubleTapAction),
        )
    }

    /** Application installée ici correspondant au composant exporté (ou sa première activité). */
    private fun resolve(component: String): AppKey? {
        val slash = component.indexOf('/')
        if (slash <= 0 || slash == component.length - 1) return null
        val key = AppKey(component.substring(0, slash), component.substring(slash + 1), ownSerial)
        if (apps.activityInfo(key) != null) return key
        return if (apps.isInstalled(key) == true) apps.firstActivityOf(key.packageName) else null
    }

    private fun readLimited(input: InputStream): String {
        // Lecture bornée compatible API 26 (InputStream.readNBytes n'existe qu'à partir de l'API 33).
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > BackupCodec.MAX_BYTES) throw BackupException(BackupError.TOO_LARGE)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private companion object {
        const val MAX_ID = 100

        /** Identifiants inconnus de cette version remplacés par les valeurs par défaut. */
        fun sanitize(s: BackupSettings, customThemeIds: Set<String>) = s.copy(
            themeId = s.themeId.takeIf { id -> ThemeCatalog.ALL.any { it.id == id } || id in customThemeIds } ?: LauncherSettings.DEFAULT_THEME,
            iconPackId = s.iconPackId.takeIf { it == IconPacks.SYSTEM || IconPacks.byId(it) != null } ?: LauncherSettings.DEFAULT_ICON_PACK,
            iconShape = IconShape.byId(s.iconShape).id,
        )
    }
}
