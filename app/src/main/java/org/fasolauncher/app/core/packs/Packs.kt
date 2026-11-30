package org.fasolauncher.app.core.packs

import androidx.annotation.VisibleForTesting
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.fasolauncher.app.core.designsystem.Contrast
import org.fasolauncher.app.core.icons.IconPack
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.net.HttpGet
import org.fasolauncher.app.core.net.NetworkException
import org.fasolauncher.app.core.wallpaper.RecipeArt
import org.fasolauncher.app.core.wallpaper.RecipeStyle
import org.fasolauncher.app.core.wallpaper.WallpaperCatalog
import org.fasolauncher.app.core.wallpaper.WallpaperRecipe

/*
 * Packs téléchargeables (lots V2 et V3). Un pack est un fichier de DONNÉES (couleurs d'un pack
 * d'icônes, ou « recettes » de fonds d'écran : un style connu et quelques couleurs) :
 * aucun code n'est téléchargé ni exécuté. Source unique : le dossier `packs/` du dépôt public du
 * projet, où chaque pack entre par une PR relue (validation humaine). L'index donne l'empreinte
 * SHA-256 et la taille de chaque fichier ; un fichier modifié ou non conforme est refusé.
 * Aucune requête n'est faite tant que l'utilisateur ne demande pas la liste des packs.
 */

@Serializable
data class PackIndex(
    val format: String,
    val schemaVersion: Int,
    val packs: List<PackEntry> = emptyList(),
)

@Serializable
data class PackEntry(
    val id: String,
    val type: String,
    val name: String,
    val description: String = "",
    val version: Int,
    val file: String,
    val sha256: String,
    val size: Int,
    val author: String = "",
    val license: String = "",
)

@Serializable
data class IconPackFile(
    val format: String,
    val schemaVersion: Int,
    val type: String,
    val id: String,
    val name: String,
    val description: String = "",
    val version: Int,
    val backgroundTop: String,
    val backgroundBottom: String,
    val border: String,
    val glyph: String,
)

@Serializable
data class WallpaperPackFile(
    val format: String,
    val schemaVersion: Int,
    val type: String,
    val id: String,
    val name: String,
    val description: String = "",
    val version: Int,
    val wallpapers: List<RecipeFile> = emptyList(),
)

@Serializable
data class RecipeFile(val id: String, val name: String, val style: String, val colors: List<String> = emptyList())

/** Pack de fonds installé : recettes validées. */
data class InstalledWallpaperPack(val id: String, val name: String, val version: Int, val recipes: List<WallpaperRecipe>)

enum class PackError { NETWORK, SERVICE, INVALID, INTEGRITY, CONTRAST }

class PackException(val error: PackError, message: String = error.name) : Exception(message)

/** Pack installé : apparence et version. */
data class InstalledPack(val pack: IconPack, val version: Int)

object PackValidator {
    const val INDEX_FORMAT = "faso-launcher-packs"
    const val PACK_FORMAT = "faso-launcher-pack"
    const val SCHEMA_VERSION = 1
    const val TYPE_ICONS = "icons"
    const val TYPE_WALLPAPERS = "wallpapers"
    const val MAX_WALLPAPERS = 12
    const val MAX_COLORS = 6
    private val TYPES = setOf(TYPE_ICONS, TYPE_WALLPAPERS)
    private val RECIPE_ID = Regex("^[a-z0-9_]{2,20}$")
    const val MAX_INDEX_BYTES = 64 * 1024
    const val MAX_PACK_BYTES = 16 * 1024
    const val MAX_PACKS = 50

    private val ID = Regex("^dl_[a-z0-9_]{2,30}$")
    private val FILE = Regex("^(icons|wallpapers)/[a-z0-9_]{2,30}\\.json$")
    private val SHA = Regex("^[0-9a-f]{64}$")
    private val COLOR = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

    private val json = Json { ignoreUnknownKeys = true }

    private fun invalid(why: String): Nothing = throw PackException(PackError.INVALID, why)

    /** Entrées d'index valides et prises en charge par cette version (les autres sont ignorées). */
    fun parseIndex(text: String): List<PackEntry> {
        if (text.length > MAX_INDEX_BYTES) invalid("index trop volumineux")
        val index = try {
            json.decodeFromString(PackIndex.serializer(), text)
        } catch (_: Exception) {
            invalid("index illisible")
        }
        if (index.format != INDEX_FORMAT) invalid("format d'index inconnu")
        if (index.schemaVersion > SCHEMA_VERSION) return emptyList()
        return index.packs.asSequence()
            .filter { it.type in TYPES }
            .filter { ID.matches(it.id) && FILE.matches(it.file) && it.file.startsWith(it.type + "/") && SHA.matches(it.sha256) }
            .filter { it.size in 1..MAX_PACK_BYTES && it.version >= 1 && it.name.isNotBlank() }
            .distinctBy { it.id }
            .take(MAX_PACKS)
            .map { it.copy(name = it.name.take(40), description = it.description.take(160), author = it.author.take(60), license = it.license.take(40)) }
            .toList()
    }

    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Couleur opaque « #RRGGBB » ou « #FFRRGGBB » ; null si invalide ou transparente. */
    fun color(value: String): Int? {
        if (!COLOR.matches(value)) return null
        val hex = value.substring(1)
        val argb = (if (hex.length == 6) "FF$hex" else hex).toLong(16).toInt()
        return argb.takeIf { (it ushr 24) == 0xFF }
    }

    /**
     * Vérifie un fichier téléchargé contre son entrée d'index (taille, empreinte, identité) puis
     * son contenu (couleurs opaques, contraste du glyphe ≥ 3:1 sur les deux teintes du fond).
     */
    fun verifyDownload(bytes: ByteArray, entry: PackEntry): InstalledPack {
        if (bytes.size != entry.size || sha256(bytes) != entry.sha256) throw PackException(PackError.INTEGRITY)
        val installed = parseIconPack(String(bytes, Charsets.UTF_8))
        if (installed.pack.id != entry.id || installed.version != entry.version) throw PackException(PackError.INTEGRITY)
        return installed
    }

    /** Pack de fonds téléchargé, vérifié contre son entrée d'index puis validé (voir [parseWallpaperPack]). */
    fun verifyWallpaperDownload(bytes: ByteArray, entry: PackEntry): InstalledWallpaperPack {
        if (bytes.size != entry.size || sha256(bytes) != entry.sha256) throw PackException(PackError.INTEGRITY)
        val installed = parseWallpaperPack(String(bytes, Charsets.UTF_8))
        if (installed.id != entry.id || installed.version != entry.version) throw PackException(PackError.INTEGRITY)
        return installed
    }

    /**
     * Recettes de fonds : 1 à 12, identifiants uniques, nom non vide, style connu de cette version,
     * nombre de couleurs adapté au style, couleurs opaques. Une seule recette invalide refuse le pack.
     */
    fun parseWallpaperPack(text: String): InstalledWallpaperPack {
        if (text.length > MAX_PACK_BYTES) invalid("pack trop volumineux")
        val f = try {
            json.decodeFromString(WallpaperPackFile.serializer(), text)
        } catch (_: Exception) {
            invalid("pack illisible")
        }
        if (f.format != PACK_FORMAT || f.type != TYPE_WALLPAPERS || f.schemaVersion !in 1..SCHEMA_VERSION) invalid("pack non pris en charge")
        if (!ID.matches(f.id) || f.name.isBlank() || f.version < 1) invalid("identité du pack invalide")
        if (f.wallpapers.isEmpty() || f.wallpapers.size > MAX_WALLPAPERS) invalid("nombre de fonds invalide")
        if (f.wallpapers.map { it.id }.toSet().size != f.wallpapers.size) invalid("fonds en double")
        val recipes = f.wallpapers.map { r ->
            if (!RECIPE_ID.matches(r.id) || r.name.isBlank()) invalid("fond invalide")
            val style = RecipeStyle.byId(r.style) ?: invalid("style inconnu")
            if (r.colors.size !in style.minColors..MAX_COLORS) invalid("nombre de couleurs invalide")
            WallpaperRecipe(r.id, r.name.take(30), style, r.colors.map { color(it) ?: invalid("couleur invalide") })
        }
        return InstalledWallpaperPack(f.id, f.name.take(40), f.version, recipes)
    }

    fun parseIconPack(text: String): InstalledPack {
        if (text.length > MAX_PACK_BYTES) invalid("pack trop volumineux")
        val f = try {
            json.decodeFromString(IconPackFile.serializer(), text)
        } catch (_: Exception) {
            invalid("pack illisible")
        }
        if (f.format != PACK_FORMAT || f.type != TYPE_ICONS || f.schemaVersion !in 1..SCHEMA_VERSION) invalid("pack non pris en charge")
        if (!ID.matches(f.id) || f.name.isBlank() || f.version < 1) invalid("identité du pack invalide")
        val top = color(f.backgroundTop) ?: invalid("couleur invalide")
        val bottom = color(f.backgroundBottom) ?: invalid("couleur invalide")
        val border = color(f.border) ?: invalid("couleur invalide")
        val glyph = color(f.glyph) ?: invalid("couleur invalide")
        if (Contrast.ratio(glyph, top) < Contrast.AA_LARGE || Contrast.ratio(glyph, bottom) < Contrast.AA_LARGE) {
            throw PackException(PackError.CONTRAST)
        }
        val pack = IconPack(
            id = f.id,
            backgroundTop = top,
            backgroundBottom = bottom,
            border = border,
            glyph = glyph,
            name = f.name.take(40),
            description = f.description.take(160),
        )
        return InstalledPack(pack, f.version)
    }
}

/** Liste, installe et supprime les packs ; stockage dans le dossier privé de l'application. */
class PackRepository(
    filesDir: File,
    private val http: HttpGet,
    @get:VisibleForTesting var baseUrl: String = OFFICIAL_BASE_URL,
) {
    private val dir = File(filesDir, "packs")
    private val _versions = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** Version de chaque pack installé. */
    val versions: StateFlow<Map<String, Int>> = _versions.asStateFlow()

    /** Recharge les packs installés (au démarrage) ; un fichier devenu invalide est ignoré. */
    suspend fun loadInstalled() = withContext(Dispatchers.IO) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
        val icons = files.mapNotNull { f -> runCatching { PackValidator.parseIconPack(f.readText()) }.getOrNull()?.takeIf { f.name == "${it.pack.id}.json" } }
        val walls = files.mapNotNull { f -> runCatching { PackValidator.parseWallpaperPack(f.readText()) }.getOrNull()?.takeIf { f.name == "${it.id}.json" } }
        icons.forEach { IconPacks.downloaded[it.pack.id] = it.pack }
        walls.forEach(::register)
        _versions.value = icons.associate { it.pack.id to it.version } + walls.associate { it.id to it.version }
    }

    private fun register(pack: InstalledWallpaperPack) {
        unregisterWallpapers(pack.id)
        pack.recipes.forEach { r -> RecipeArt.toSpec(pack.id, r).let { WallpaperCatalog.downloaded[it.id] = it } }
    }

    private fun unregisterWallpapers(packId: String) {
        WallpaperCatalog.downloaded.keys.filter { WallpaperCatalog.downloaded[it]?.packId == packId }.forEach { WallpaperCatalog.downloaded.remove(it) }
    }

    /** Liste des packs proposés (requête réseau explicite de l'utilisateur). */
    suspend fun fetchIndex(): List<PackEntry> = withContext(Dispatchers.IO) {
        PackValidator.parseIndex(download(baseUrl + "index.json", PackValidator.MAX_INDEX_BYTES).toString(Charsets.UTF_8))
    }

    /** Télécharge, vérifie et installe un pack ; remplace une version antérieure. Rend son nom. */
    suspend fun install(entry: PackEntry): String = withContext(Dispatchers.IO) {
        val bytes = download(baseUrl + entry.file, PackValidator.MAX_PACK_BYTES)
        if (entry.type == PackValidator.TYPE_WALLPAPERS) {
            val pack = PackValidator.verifyWallpaperDownload(bytes, entry)
            write(entry.id, bytes)
            register(pack)
            _versions.value = _versions.value + (pack.id to pack.version)
            return@withContext pack.name
        }
        val installed = PackValidator.verifyDownload(bytes, entry)
        write(entry.id, bytes)
        IconPacks.downloaded[installed.pack.id] = installed.pack
        _versions.value = _versions.value + (installed.pack.id to installed.version)
        installed.pack.name.orEmpty()
    }

    private fun write(id: String, bytes: ByteArray) {
        dir.mkdirs()
        val tmp = File(dir, "$id.json.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(File(dir, "$id.json"))) {
            tmp.delete()
            throw PackException(PackError.INVALID, "écriture impossible")
        }
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        File(dir, "$id.json").delete()
        IconPacks.downloaded.remove(id)
        unregisterWallpapers(id)
        _versions.value = _versions.value - id
    }

    private fun download(url: String, maxBytes: Int): ByteArray = try {
        http.get(url, maxBytes).toByteArray(Charsets.UTF_8)
    } catch (e: NetworkException) {
        throw PackException(
            when (e.reason) {
                NetworkException.Reason.NETWORK -> PackError.NETWORK
                NetworkException.Reason.SERVICE -> PackError.SERVICE
                NetworkException.Reason.INVALID_RESPONSE -> PackError.INVALID
            },
            e.message.orEmpty(),
        )
    }

    companion object {
        /** Dossier `packs/` du dépôt public du projet, branche principale. */
        const val OFFICIAL_BASE_URL = "https://raw.githubusercontent.com/kouratoussaint/Faso-Launcher/main/packs/"
    }
}
