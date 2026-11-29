package org.fasolauncher.app

import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice

/**
 * Les tests marqués ainsi modifient un réglage global du téléphone (taille de police…). La CI les
 * exécute dans un passage séparé, après tous les autres, pour ne pas perturber les autres tests.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
annotation class ModifieReglagesGlobaux

/**
 * Ferme une boîte « … ne répond pas » d'une AUTRE application (fréquent sur les émulateurs lents de
 * la CI, par exemple le launcher du système). Le bouton « Attendre » ne ferme rien de force.
 */
fun UiDevice.dismissAnrDialogs() {
    repeat(3) {
        val wait = findObject(By.res("android", "aerr_wait")) ?: return
        wait.click()
        waitForIdle()
    }
}
