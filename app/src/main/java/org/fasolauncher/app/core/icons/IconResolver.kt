package org.fasolauncher.app.core.icons

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.fasolauncher.app.core.apps.DefaultApps
import org.fasolauncher.app.core.model.AppKey

/**
 * Associe une application à un glyphe selon son rôle système (téléphone, messages, navigateur…),
 * déterminé par les applications par défaut de l'appareil — jamais par une liste de marques.
 */
class IconResolver(private val defaultApps: DefaultApps?) {
    private val _mapping = MutableStateFlow<Map<String, GlyphKind>>(emptyMap())
    val mapping: StateFlow<Map<String, GlyphKind>> = _mapping.asStateFlow()

    /** Recalcule les associations (à appeler hors du fil principal, après un changement d'applications). */
    fun refresh() {
        val apps = defaultApps ?: return
        _mapping.value = build { role -> apps.packageFor(role) }
    }

    fun glyphFor(key: AppKey): GlyphKind? = mapping.value[key.packageName]

    companion object {
        private val ROLES = listOf(
            DefaultApps.Role.PHONE to GlyphKind.PHONE,
            DefaultApps.Role.MESSAGES to GlyphKind.MESSAGES,
            DefaultApps.Role.CAMERA to GlyphKind.CAMERA,
            DefaultApps.Role.BROWSER to GlyphKind.BROWSER,
            DefaultApps.Role.SETTINGS to GlyphKind.SETTINGS,
            DefaultApps.Role.GALLERY to GlyphKind.GALLERY,
            DefaultApps.Role.CONTACTS to GlyphKind.CONTACTS,
            DefaultApps.Role.CALENDAR to GlyphKind.CALENDAR,
            DefaultApps.Role.CLOCK to GlyphKind.CLOCK,
            DefaultApps.Role.CALCULATOR to GlyphKind.CALCULATOR,
            DefaultApps.Role.EMAIL to GlyphKind.EMAIL,
            DefaultApps.Role.MAPS to GlyphKind.MAPS,
            DefaultApps.Role.MUSIC to GlyphKind.MUSIC,
            DefaultApps.Role.FILES to GlyphKind.FILES,
        )

        /** Magasin d'applications système (catégorie « boutique », glyphe générique). */
        const val SYSTEM_STORE_PACKAGE = "com.android.vending"

        /**
         * Construit l'association paquet → glyphe. Un paquet qui remplit plusieurs rôles garde le
         * premier (ordre de priorité ci-dessus) : par ex. une appli « Téléphone » qui gère aussi les contacts.
         */
        fun build(resolve: (DefaultApps.Role) -> String?): Map<String, GlyphKind> {
            val map = LinkedHashMap<String, GlyphKind>()
            for ((role, glyph) in ROLES) {
                val pkg = resolve(role) ?: continue
                if (pkg !in map) map[pkg] = glyph
            }
            if (SYSTEM_STORE_PACKAGE !in map) map[SYSTEM_STORE_PACKAGE] = GlyphKind.STORE
            return map
        }
    }
}
