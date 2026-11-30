package org.fasolauncher.app

import android.app.Application

/** Point d'entrée de l'application. L'injection de dépendances est manuelle (voir AppContainer). */
class FasoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.startPackageCleanup()
        container.startIconResolver()
        container.loadInstalledPacks()
        container.startSounds()
    }
}
