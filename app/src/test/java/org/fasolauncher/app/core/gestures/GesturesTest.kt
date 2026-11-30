package org.fasolauncher.app.core.gestures

import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class GesturesTest {
    @Test
    fun `actions par defaut sans reglage`() {
        val s = LauncherSettings()
        assertEquals(GestureAction.Drawer, s.gesture(GestureKind.SWIPE_UP))
        assertEquals(GestureAction.Search, s.gesture(GestureKind.SWIPE_DOWN))
        assertEquals(GestureAction.None, s.gesture(GestureKind.DOUBLE_TAP))
    }

    @Test
    fun `codage aller-retour de toutes les actions`() {
        val app = GestureAction.App(AppKey("com.exemple", "com.exemple.Main", 0))
        listOf(GestureAction.None, GestureAction.Drawer, GestureAction.Search, GestureAction.EditHome, GestureAction.Settings, app)
            .forEach { assertEquals(it, GestureCodec.decode(GestureKind.DOUBLE_TAP, GestureCodec.encode(it))) }
        assertEquals("APP:com.exemple/com.exemple.Main#0", GestureCodec.encode(app))
        val s = LauncherSettings(doubleTapAction = GestureCodec.encode(app))
        assertEquals(app, s.gesture(GestureKind.DOUBLE_TAP))
    }

    @Test
    fun `valeurs inconnues ou corrompues ramenees a l'action par defaut`() {
        assertEquals(GestureAction.Search, GestureCodec.decode(GestureKind.SWIPE_DOWN, "VERROUILLER"))
        assertEquals(GestureAction.Drawer, GestureCodec.decode(GestureKind.SWIPE_UP, "APP:pas-une-cle"))
        assertEquals(GestureAction.None, GestureCodec.decode(GestureKind.DOUBLE_TAP, ""))
    }
}
