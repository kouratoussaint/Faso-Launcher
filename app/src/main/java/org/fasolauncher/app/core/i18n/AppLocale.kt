package org.fasolauncher.app.core.i18n

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import java.text.DateFormatSymbols
import java.util.Locale
import org.fasolauncher.app.R

/**
 * Langue des textes réellement affichés (et non celle du téléphone) : chaque traduction déclare son
 * code dans `app_locale_tag`. Les dates suivent cette langue si Java en connaît les noms de jours et
 * de mois ; sinon (cas probable du mooré, du dioula ou du fulfulde) elles restent en français,
 * langue officielle, plutôt que de basculer en anglais.
 */
object AppLocale {
    fun fromTag(tag: String): Locale {
        val locale = runCatching { Locale.forLanguageTag(tag.trim()) }.getOrNull()
        return if (locale == null || locale.language.isEmpty() || locale.language == "und") Locale.FRENCH else locale
    }

    fun forDates(tag: String): Locale {
        val ui = fromTag(tag)
        return if (DateFormatSymbols.getAvailableLocales().any { it.language == ui.language }) ui else Locale.FRENCH
    }

    fun forDates(resources: Resources): Locale = forDates(resources.getString(R.string.app_locale_tag))
}

/** Locale des dates pour l'interface Compose. */
@Composable
fun dateLocale(): Locale {
    val tag = stringResource(R.string.app_locale_tag)
    return remember(tag) { AppLocale.forDates(tag) }
}
