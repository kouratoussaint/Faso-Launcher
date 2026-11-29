package org.fasolauncher.app.core.icons

import org.fasolauncher.app.core.apps.DefaultApps
import org.fasolauncher.app.core.designsystem.Contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPacksTest {

    @Test
    fun `cinq packs aux identifiants uniques`() {
        assertEquals(listOf("original", "prestige", "emeraude", "ivoire", "rouge"), IconPacks.ALL.map { it.id })
        assertNull(IconPacks.byId(IconPacks.SYSTEM))
        assertNull(IconPacks.byId("inconnu"))
    }

    /** Glyphe lisible sur les deux teintes du fond (composant graphique : 3:1 minimum WCAG 1.4.11). */
    @Test
    fun `contraste des glyphes de chaque pack`() {
        IconPacks.ALL.forEach { pack ->
            listOf(pack.backgroundTop, pack.backgroundBottom).forEach { bg ->
                val ratio = Contrast.ratio(pack.glyph, bg)
                assertTrue("${pack.id} : $ratio", ratio >= Contrast.AA_LARGE)
            }
        }
    }

    @Test
    fun `association par role systeme avec repli boutique`() {
        val roles = mapOf(
            DefaultApps.Role.PHONE to "com.exemple.dialer",
            DefaultApps.Role.CONTACTS to "com.exemple.dialer", // même appli : le premier rôle prime
            DefaultApps.Role.BROWSER to "org.exemple.browser",
            DefaultApps.Role.SETTINGS to "com.android.settings",
        )
        val map = IconResolver.build { roles[it] }
        assertEquals(GlyphKind.PHONE, map["com.exemple.dialer"])
        assertEquals(GlyphKind.BROWSER, map["org.exemple.browser"])
        assertEquals(GlyphKind.SETTINGS, map["com.android.settings"])
        assertEquals(GlyphKind.STORE, map[IconResolver.SYSTEM_STORE_PACKAGE])
        assertNull(map["com.inconnue"])
    }

    @Test
    fun `forme par identifiant avec repli`() {
        assertEquals(IconShape.CIRCLE, IconShape.byId("cercle"))
        assertEquals(IconShape.SQUIRCLE, IconShape.byId(null))
        assertEquals(IconShape.SQUIRCLE, IconShape.byId("???"))
    }
}
