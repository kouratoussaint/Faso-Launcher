package org.fasolauncher.app.core.livewallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.liveStore: DataStore<Preferences> by preferencesDataStore(name = "live_wallpaper")

/** Scène choisie pour le fond animé, et accès au sélecteur système (choix toujours explicite). */
class LiveWallpaperStore(private val context: Context) {
    private val store = context.applicationContext.liveStore
    private val key = stringPreferencesKey("scene")

    val scene: Flow<LiveScene> = store.data.map { LiveScene.byId(it[key]) }

    suspend fun current(): LiveScene = scene.first()

    suspend fun setScene(scene: LiveScene) {
        store.edit { it[key] = scene.id }
    }

    private val component get() = ComponentName(context, FasoLiveWallpaper::class.java)

    /** Le fond animé de Faso Launcher est-il celui de l'écran d'accueil ? */
    fun isActive(): Boolean = runCatching {
        WallpaperManager.getInstance(context).wallpaperInfo?.component == component
    }.getOrDefault(false)

    /** Aperçu système du fond animé : l'utilisateur confirme lui-même (aucune application forcée). */
    fun previewIntent(): Intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)

    /** Repli : liste des fonds animés du système. */
    fun chooserIntent(): Intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
}
