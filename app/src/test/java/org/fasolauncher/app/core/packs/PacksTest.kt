package org.fasolauncher.app.core.packs

import java.io.File
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.net.HttpGet
import org.fasolauncher.app.core.net.NetworkException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PacksTest {

    private fun packJson(
        id: String = "dl_test",
        version: Int = 1,
        top: String = "#1F3057",
        bottom: String = "#0E1730",
        glyph: String = "#F2D27A",
        border: String = "#E8B931",
    ) = """{"format":"faso-launcher-pack","schemaVersion":1,"type":"icons","id":"$id","name":"Test","description":"d",
        |"version":$version,"backgroundTop":"$top","backgroundBottom":"$bottom","border":"$border","glyph":"$glyph"}""".trimMargin()

    private fun entry(json: String, id: String = "dl_test", version: Int = 1) = PackEntry(
        id = id, type = "icons", name = "Test", version = version, file = "icons/test.json",
        sha256 = PackValidator.sha256(json.toByteArray()), size = json.toByteArray().size,
    )

    private fun error(block: () -> Unit): PackError = try {
        block()
        fail("accepté")
        throw IllegalStateException()
    } catch (e: PackException) {
        e.error
    }

    @Test
    fun `pack conforme accepte, couleurs opaques uniquement`() {
        val installed = PackValidator.verifyDownload(packJson().toByteArray(), entry(packJson()))
        assertEquals("dl_test", installed.pack.id)
        assertEquals(0xFFF2D27A.toInt(), installed.pack.glyph)
        assertEquals(0xFF1F3057.toInt(), PackValidator.color("#FF1F3057"))
        assertNull(PackValidator.color("#801F3057")) // semi-transparente
        assertNull(PackValidator.color("rouge"))
        assertNull(PackValidator.color("#12345"))
    }

    @Test
    fun `refus des contenus non conformes`() {
        assertEquals(PackError.CONTRAST, error { PackValidator.parseIconPack(packJson(glyph = "#22304F")) })
        assertEquals(PackError.INVALID, error { PackValidator.parseIconPack(packJson(top = "#00FFFFFF")) })
        assertEquals(PackError.INVALID, error { PackValidator.parseIconPack(packJson(id = "original")) }) // collision avec un pack intégré
        assertEquals(PackError.INVALID, error { PackValidator.parseIconPack(packJson(id = "dl_../x")) })
        assertEquals(PackError.INVALID, error { PackValidator.parseIconPack("""{"format":"autre"}""") })
        assertEquals(PackError.INVALID, error { PackValidator.parseIconPack("x".repeat(PackValidator.MAX_PACK_BYTES + 1)) })
    }

    @Test
    fun `integrite verifiee contre l'index`() {
        val json = packJson()
        val tampered = json.replace("Test", "Tset").toByteArray()
        assertEquals(PackError.INTEGRITY, error { PackValidator.verifyDownload(tampered, entry(json)) })
        // Bonne empreinte mais identité ou version différente de l'index.
        assertEquals(PackError.INTEGRITY, error { PackValidator.verifyDownload(json.toByteArray(), entry(json, id = "dl_autre")) })
        assertEquals(PackError.INTEGRITY, error { PackValidator.verifyDownload(json.toByteArray(), entry(json, version = 2)) })
    }

    @Test
    fun `index filtre les entrees invalides et ignore les versions futures`() {
        val ok = """{"id":"dl_aa","type":"icons","name":"A","version":1,"file":"icons/aa.json","sha256":"${"a".repeat(64)}","size":10}"""
        val badId = ok.replace("dl_aa", "AA")
        val badFile = ok.replace("icons/aa.json", "../secret.json")
        val badSha = ok.replace("a".repeat(64), "zz")
        val tooBig = ok.replace("\"size\":10", "\"size\":999999")
        val other = ok.replace("\"icons\",", "\"themes\",")
        val wrongDir = ok.replace("\"icons\",", "\"wallpapers\",")
        val text = """{"format":"faso-launcher-packs","schemaVersion":1,"packs":[$ok,$badId,$badFile,$badSha,$tooBig,$other,$wrongDir,$ok]}"""
        assertEquals(listOf("dl_aa"), PackValidator.parseIndex(text).map { it.id })
        assertEquals(emptyList<PackEntry>(), PackValidator.parseIndex("""{"format":"faso-launcher-packs","schemaVersion":2,"packs":[$ok]}"""))
        assertEquals(PackError.INVALID, error { PackValidator.parseIndex("""{"format":"x","schemaVersion":1}""") })
        assertEquals(PackError.INVALID, error { PackValidator.parseIndex("<html>") })
    }

    // ------------------------------------------------------------------ dépôt

    private val dir = File(System.getProperty("java.io.tmpdir"), "packs-test-${System.nanoTime()}")

    @After
    fun tearDown() {
        dir.deleteRecursively()
        IconPacks.downloaded.clear()
        org.fasolauncher.app.core.wallpaper.WallpaperCatalog.downloaded.clear()
    }

    private class FakeHttp(val files: Map<String, String>) : HttpGet {
        val calls = mutableListOf<String>()
        override fun get(url: String, maxBytes: Int): String {
            calls += url
            return files[url.substringAfterLast("/packs/")] ?: throw NetworkException(NetworkException.Reason.SERVICE, 404)
        }
    }

    @Test
    fun `installation, rechargement depuis le disque et suppression, sans requete au demarrage`() = runBlocking {
        val json = packJson()
        val e = entry(json)
        val index = """{"format":"faso-launcher-packs","schemaVersion":1,"packs":[${kotlinx.serialization.json.Json.encodeToString(PackEntry.serializer(), e)}]}"""
        val http = FakeHttp(mapOf("index.json" to index, "icons/test.json" to json))
        val repo = PackRepository(dir, http, "https://exemple.test/packs/")
        repo.loadInstalled()
        assertTrue("Aucune requête au démarrage", http.calls.isEmpty())

        val listed = repo.fetchIndex()
        repo.install(listed.single())
        assertEquals(mapOf("dl_test" to 1), repo.versions.value)
        assertEquals("Test", IconPacks.byId("dl_test")!!.name)
        assertTrue(File(dir, "packs/dl_test.json").exists())

        IconPacks.downloaded.clear()
        val reloaded = PackRepository(dir, FakeHttp(emptyMap()), "https://exemple.test/packs/")
        reloaded.loadInstalled()
        assertEquals("Test", IconPacks.byId("dl_test")!!.name)

        reloaded.remove("dl_test")
        assertNull(IconPacks.byId("dl_test"))
        assertFalse(File(dir, "packs/dl_test.json").exists())
    }

    @Test
    fun `fichier falsifie refuse et rien n'est ecrit`() = runBlocking {
        val json = packJson()
        val http = FakeHttp(mapOf("icons/test.json" to json.replace("#F2D27A", "#F2D27B")))
        val repo = PackRepository(dir, http, "https://exemple.test/packs/")
        assertEquals(PackError.INTEGRITY, error { runBlocking { repo.install(entry(json)) } })
        assertFalse(File(dir, "packs/dl_test.json").exists())
        assertNull(IconPacks.byId("dl_test"))
        assertEquals(PackError.SERVICE, error { runBlocking { repo.fetchIndex() } })
    }

    @Test
    fun `packs publies dans le depot acceptes par l'application`() {
        val root = File("../packs").takeIf { it.isDirectory } ?: File("packs")
        val entries = PackValidator.parseIndex(File(root, "index.json").readText())
        assertTrue("Au moins un pack publié", entries.isNotEmpty())
        entries.forEach { e ->
            val name = if (e.type == PackValidator.TYPE_WALLPAPERS) {
                PackValidator.verifyWallpaperDownload(File(root, e.file).readBytes(), e).name
            } else {
                PackValidator.verifyDownload(File(root, e.file).readBytes(), e).pack.name
            }
            assertEquals(e.name, name)
        }
        for (dir in listOf("icons", "wallpapers")) {
            assertEquals(
                "Chaque fichier de packs/$dir est référencé par l'index",
                File(root, dir).list().orEmpty().sorted(),
                entries.filter { it.file.startsWith("$dir/") }.map { it.file.removePrefix("$dir/") }.sorted(),
            )
        }
        assertTrue("Au moins un pack de fonds", entries.any { it.type == PackValidator.TYPE_WALLPAPERS })
    }

    // ------------------------------------------------------------------ packs de fonds

    private fun wallJson(id: String = "dl_fonds", version: Int = 1, walls: String = """{"id":"aube","name":"Aube","style":"gradient","colors":["#102030","#F0C040"]}""") =
        """{"format":"faso-launcher-pack","schemaVersion":1,"type":"wallpapers","id":"$id","name":"Fonds","version":$version,"wallpapers":[$walls]}"""

    @Test
    fun `pack de fonds conforme accepte, contenus non conformes refuses`() {
        val ok = PackValidator.parseWallpaperPack(wallJson())
        assertEquals("dl_fonds", ok.id)
        assertEquals(org.fasolauncher.app.core.wallpaper.RecipeStyle.GRADIENT, ok.recipes.single().style)
        assertEquals(0xFF102030.toInt(), ok.recipes.single().colors.first())
        val bad = listOf(
            wallJson(walls = """{"id":"aube","name":"Aube","style":"inconnu","colors":["#102030","#F0C040"]}"""),
            wallJson(walls = """{"id":"aube","name":"Aube","style":"waves","colors":["#102030","#F0C040"]}"""),
            wallJson(walls = """{"id":"aube","name":"Aube","style":"gradient","colors":["#00102030","#F0C040"]}"""),
            wallJson(walls = """{"id":"AUBE","name":"Aube","style":"gradient","colors":["#102030","#F0C040"]}"""),
            wallJson(walls = """{"id":"aube","name":" ","style":"gradient","colors":["#102030","#F0C040"]}"""),
            wallJson(walls = """{"id":"aube","name":"A","style":"gradient","colors":["#102030","#F0C040"]},{"id":"aube","name":"B","style":"gradient","colors":["#102030","#F0C040"]}"""),
            wallJson(walls = (1..13).joinToString(",") { """{"id":"f$it","name":"F","style":"gradient","colors":["#102030","#F0C040"]}""" }),
            wallJson(walls = ""),
            wallJson(walls = """{"id":"aube","name":"Aube","style":"gradient","colors":["#1","#2","#3","#4","#5","#6","#7"]}"""),
            wallJson(id = "fonds"),
            packJson(),
        )
        bad.forEach { assertEquals(it, PackError.INVALID, error { PackValidator.parseWallpaperPack(it) }) }
    }

    @Test
    fun `installation d'un pack de fonds, galerie alimentee, suppression`() = runBlocking {
        val json = wallJson()
        val entry = PackEntry(
            id = "dl_fonds", type = "wallpapers", name = "Fonds", version = 1, file = "wallpapers/fonds.json",
            sha256 = PackValidator.sha256(json.toByteArray()), size = json.toByteArray().size,
        )
        val repo = PackRepository(dir, FakeHttp(mapOf("wallpapers/fonds.json" to json)), baseUrl = "https://x/packs/")
        assertEquals("Fonds", repo.install(entry))
        val spec = org.fasolauncher.app.core.wallpaper.WallpaperCatalog.byId("dl_fonds__aube")
        assertEquals("Aube", spec?.name)
        assertEquals(org.fasolauncher.app.core.wallpaper.WallpaperCollection.TELECHARGES, spec?.collection)
        assertEquals(1, repo.versions.value["dl_fonds"])

        org.fasolauncher.app.core.wallpaper.WallpaperCatalog.downloaded.clear()
        PackRepository(dir, FakeHttp(emptyMap())).loadInstalled()
        assertTrue("Rechargé depuis le disque", org.fasolauncher.app.core.wallpaper.WallpaperCatalog.byId("dl_fonds__aube") != null)

        repo.remove("dl_fonds")
        assertEquals(null, org.fasolauncher.app.core.wallpaper.WallpaperCatalog.byId("dl_fonds__aube"))
        assertEquals(PackError.INTEGRITY, error { runBlocking { repo.install(entry.copy(sha256 = "0".repeat(64))) } })
    }
}
