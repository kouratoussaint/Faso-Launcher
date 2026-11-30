package org.fasolauncher.app.core.i18n

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLocaleTest {
    @Test
    fun `dates dans la langue affichee, sinon en francais et jamais en anglais par defaut`() {
        assertEquals(Locale.FRENCH.language, AppLocale.forDates("fr").language)
        assertEquals("en", AppLocale.forDates("en").language)
        // Code inconnu de Java (cas d'une langue nationale sans données de dates) : français.
        assertEquals(Locale.FRENCH, AppLocale.forDates("qqq"))
        // Valeur illisible (pseudo-langue, faute de frappe) : français.
        assertEquals(Locale.FRENCH, AppLocale.forDates("[ƒŕ one]"))
        assertEquals(Locale.FRENCH, AppLocale.forDates(""))
    }
}
