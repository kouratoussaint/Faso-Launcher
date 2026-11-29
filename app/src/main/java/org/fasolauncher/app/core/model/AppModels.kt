package org.fasolauncher.app.core.model

/**
 * Identifiant stable d'une activité lançable : composant + numéro de série du profil utilisateur.
 * Le numéro de série (UserManager.getSerialNumberForUser) est stable entre redémarrages,
 * contrairement à l'identifiant d'utilisateur.
 */
data class AppKey(
    val packageName: String,
    val className: String,
    val userSerial: Long,
) {
    /** Forme textuelle persistée : `paquet/classe#série`. */
    fun flatten(): String = "$packageName/$className#$userSerial"

    companion object {
        fun parse(value: String): AppKey? {
            val hash = value.lastIndexOf('#')
            val slash = value.indexOf('/')
            if (hash <= 0 || slash <= 0 || slash > hash) return null
            val serial = value.substring(hash + 1).toLongOrNull() ?: return null
            val pkg = value.substring(0, slash)
            val cls = value.substring(slash + 1, hash)
            if (pkg.isBlank() || cls.isBlank()) return null
            return AppKey(pkg, cls, serial)
        }
    }
}

/** Application installée et lançable, telle que vue par le launcher. */
data class AppInfo(
    val key: AppKey,
    val label: String,
    /** Libellé normalisé (minuscules, sans accents) pour la recherche. */
    val searchKey: String,
    /** Profil professionnel ou autre profil géré (icône badgée). */
    val isOtherProfile: Boolean = false,
    /** Application système non désinstallable par l'utilisateur. */
    val isSystemApp: Boolean = false,
)
