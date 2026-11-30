package org.fasolauncher.app.core.theme

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.designsystem.Contrast
import org.fasolauncher.app.core.designsystem.FasoTokens
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomThemesTest {

    @After
    fun clear() = CustomThemeRegistry.themes.clear()

    /** Grille de couleurs couvrant teintes, gris moyens (cas difficiles) et extrêmes. */
    private val sweep: List<Int> = buildList {
        for (r in 0..255 step 51) for (g in 0..255 step 51) for (b in 0..255 step 51) add(0xFF000000.toInt() or (r shl 16) or (g shl 8) or b)
        add(0xFF777777.toInt()); add(0xFF808080.toInt()); add(0xFF6B6B6B.toInt())
    }

    @Test
    fun `toute palette derivee reste lisible quel que soit le choix`() {
        val accents = listOf(FasoTokens.GOLD, FasoTokens.RED, FasoTokens.GREEN, 0xFF777777.toInt(), FasoTokens.BLACK, FasoTokens.WHITE, 0x00123456)
        for (bg in sweep) for (accent in accents) {
            val p = ThemeDerivation.derive(bg, accent)
            val where = "fond %08X accent %08X".format(bg, accent)
            for (surface in listOf(p.background, p.surface, p.surfaceVariant)) {
                assertTrue("texte $where", Contrast.ratio(p.onBackground, surface) >= Contrast.AA_NORMAL)
                assertTrue("texte secondaire $where", Contrast.ratio(p.onSurfaceMuted, surface) >= Contrast.AA_NORMAL)
            }
            assertTrue("accent $where", Contrast.ratio(p.accent, p.background) >= Contrast.AA_LARGE)
            assertTrue("texte sur accent $where", Contrast.ratio(p.onAccent, p.accent) >= Contrast.AA_NORMAL)
            assertTrue("danger $where", Contrast.ratio(p.danger, p.background) >= Contrast.AA_LARGE)
            assertEquals("opaque $where", 0xFF, (p.accent ushr 24))
        }
    }

    @Test
    fun `un accent deja lisible n est pas modifie et un accent trop pale est ajuste`() {
        val bg = FasoTokens.DEEP_GREEN
        assertEquals(FasoTokens.GOLD, ThemeDerivation.adjustAccent(bg, FasoTokens.GOLD))
        val pale = ThemeDerivation.adjustAccent(FasoTokens.IVORY, 0xFFFFE680.toInt())
        assertTrue(ThemeDerivation.isAccentReadable(FasoTokens.IVORY, pale))
        assertFalse(ThemeDerivation.isDark(FasoTokens.IVORY))
        assertTrue(ThemeDerivation.isDark(FasoTokens.DEEP_GREEN))
    }

    @Test
    fun `validation des themes importes`() {
        val known = { id: String -> id == "original" || id == "prestige" }
        val ok = CustomTheme("custom_abcd1234", "  Mon\u0007 thème  ", 0x00102030, 0xFF102030.toInt(), "inconnu")
        val s = CustomThemeValidator.sanitize(ok, known)!!
        assertEquals("Mon thème", s.name)
        assertEquals("original", s.iconPackId)
        assertEquals(0xFF102030.toInt(), s.background)
        assertTrue(ThemeDerivation.isAccentReadable(s.background, s.accent))
        assertNull(CustomThemeValidator.sanitize(ok.copy(id = "faso_original"), known))
        assertNull(CustomThemeValidator.sanitize(ok.copy(id = "custom_../x"), known))
        assertNull(CustomThemeValidator.sanitize(ok.copy(name = "   "), known))
        val many = (1..20).map { ok.copy(id = "custom_id%04d".format(it)) } + ok.copy(id = "custom_id0001")
        assertEquals(CustomTheme.MAX_THEMES, CustomThemeValidator.sanitizeAll(many, known).size)
    }

    @Test
    fun `catalogue, enregistrement, limite, suppression et fusion persistantes`() = runBlocking {
        val dir = Files.createTempDirectory("themes").toFile()
        val file = File(dir, "custom_themes.json")
        val repo = CustomThemeRepository(file)
        val t = CustomTheme(CustomThemeRepository.newId(), "Harmattan", 0xFF3A2410.toInt(), FasoTokens.GOLD, "prestige")
        assertTrue(repo.save(t))
        val spec = ThemeCatalog.byId(t.id)
        assertEquals("Harmattan", spec.customName)
        assertEquals(ThemeCategory.CUSTOM, spec.category)
        assertEquals("", spec.wallpaperId)
        assertTrue(ThemeCatalog.all().any { it.id == t.id })

        // Relecture depuis le fichier (nouveau démarrage).
        CustomThemeRegistry.themes.clear()
        CustomThemeRepository(file).loadBlocking()
        assertEquals(t, CustomThemeRegistry.themes[t.id])

        repeat(CustomTheme.MAX_THEMES - 1) { assertTrue(repo.save(t.copy(id = CustomThemeRepository.newId(), name = "T$it"))) }
        assertFalse("Limite atteinte", repo.save(t.copy(id = CustomThemeRepository.newId())))
        assertTrue("Modifier reste possible", repo.save(t.copy(name = "Harmattan 2")))

        repo.delete(t.id)
        assertEquals(ThemeCatalog.ORIGINAL, ThemeCatalog.byId(t.id))
        val restored = t.copy(name = "Restauré")
        repo.merge(listOf(restored))
        assertEquals(CustomTheme.MAX_THEMES, CustomThemeRegistry.themes.size)
        assertEquals("Restauré", CustomThemeRegistry.themes[t.id]?.name)
        CustomThemeRegistry.themes.clear()
        CustomThemeRepository(file).loadBlocking()
        assertEquals(CustomTheme.MAX_THEMES, CustomThemeRegistry.themes.size)
        dir.deleteRecursively()
        Unit
    }

    @Test
    fun `fichier corrompu ignore sans plantage`() {
        val dir = Files.createTempDirectory("themes").toFile()
        val file = File(dir, "custom_themes.json").apply { writeText("{pas du json") }
        CustomThemeRepository(file).loadBlocking()
        assertTrue(CustomThemeRegistry.themes.isEmpty())
        dir.deleteRecursively()
    }
}
