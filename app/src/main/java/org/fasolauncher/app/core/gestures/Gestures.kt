package org.fasolauncher.app.core.gestures

import org.fasolauncher.app.core.model.AppKey

/** Gestes reconnus sur une zone vide de l'accueil. */
enum class GestureKind { SWIPE_UP, SWIPE_DOWN, DOUBLE_TAP }

/**
 * Action associée à un geste. Aucune action ne simule une fonction système (pas de verrouillage
 * d'écran ni d'ouverture forcée des notifications, qui exigeraient une API cachée ou un service
 * d'accessibilité détourné).
 */
sealed interface GestureAction {
    data object None : GestureAction
    data object Drawer : GestureAction
    data object Search : GestureAction
    data object EditHome : GestureAction
    data object Settings : GestureAction
    data class App(val key: AppKey) : GestureAction
}

object GestureCodec {
    fun default(kind: GestureKind): GestureAction = when (kind) {
        GestureKind.SWIPE_UP -> GestureAction.Drawer
        GestureKind.SWIPE_DOWN -> GestureAction.Search
        GestureKind.DOUBLE_TAP -> GestureAction.None
    }

    fun encode(action: GestureAction): String = when (action) {
        GestureAction.None -> "NONE"
        GestureAction.Drawer -> "DRAWER"
        GestureAction.Search -> "SEARCH"
        GestureAction.EditHome -> "EDIT_HOME"
        GestureAction.Settings -> "SETTINGS"
        is GestureAction.App -> "APP:" + action.key.flatten()
    }

    /** Valeur enregistrée → action ; valeur absente ou inconnue → action par défaut du geste. */
    fun decode(kind: GestureKind, value: String?): GestureAction = when {
        value == null -> default(kind)
        value == "NONE" -> GestureAction.None
        value == "DRAWER" -> GestureAction.Drawer
        value == "SEARCH" -> GestureAction.Search
        value == "EDIT_HOME" -> GestureAction.EditHome
        value == "SETTINGS" -> GestureAction.Settings
        value.startsWith("APP:") -> AppKey.parse(value.removePrefix("APP:"))?.let { GestureAction.App(it) } ?: default(kind)
        else -> default(kind)
    }
}
