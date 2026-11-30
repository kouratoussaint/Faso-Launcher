package org.fasolauncher.app.core.weather

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.net.HttpGet
import org.fasolauncher.app.core.net.NetworkException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class WeatherTest {

    private val ouaga = WeatherCity("Ouagadougou", "Centre", "Burkina Faso", 12.36566, -1.53388)

    private val forecastJson = """
        {"latitude":12.375,"longitude":-1.5,"timezone":"Africa/Ouagadougou",
         "current_units":{"temperature_2m":"°C"},
         "current":{"time":"2026-11-29T21:30","interval":900,"temperature_2m":27.4,"weather_code":2,"is_day":0},
         "daily":{"time":["2026-11-29","2026-11-30","2026-12-01"],"weather_code":[1,3,null],
                  "temperature_2m_max":[34.1,33.0,32.5],"temperature_2m_min":[21.2,20.4,19.9]}}
    """.trimIndent()

    // ------------------------------------------------------------------ adresses et lecture

    @Test
    fun `adresses https, coordonnees arrondies a 1 km quelle que soit la langue, recherche encodee`() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE) // séparateur décimal « , » en français
            val url = OpenMeteo.forecastUrl(ouaga)
            assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"))
            assertTrue(url, url.contains("latitude=12.37&longitude=-1.53&"))
            assertTrue(url.contains("current=temperature_2m,weather_code,is_day"))
            assertTrue(url.contains("timezone=auto"))
        } finally {
            Locale.setDefault(saved)
        }
        val search = OpenMeteo.searchUrl("  Bobo-Dioulasso & co ")
        assertTrue(search.startsWith("https://geocoding-api.open-meteo.com/v1/search?name=Bobo-Dioulasso+%26+co&"))
        assertTrue(search.contains("language=fr"))
        assertEquals(OpenMeteo.MAX_QUERY, java.net.URLDecoder.decode(OpenMeteo.searchUrl("x".repeat(500)).substringAfter("name=").substringBefore('&'), "UTF-8").length)
    }

    @Test
    fun `lecture des villes, resultats absents ou invalides ecartes`() {
        val body = """
            {"results":[
              {"id":2357048,"name":"Ouagadougou","latitude":12.36566,"longitude":-1.53388,"country_code":"BF","admin1":"Centre","country":"Burkina Faso"},
              {"id":1,"name":"Erreur","latitude":123.0,"longitude":0.0},
              {"id":2,"name":"Koudougou","latitude":12.25,"longitude":-2.36667,"country":"Burkina Faso"}
            ],"generationtime_ms":0.5}
        """.trimIndent()
        val cities = OpenMeteo.parseCities(body)
        assertEquals(listOf("Ouagadougou", "Koudougou"), cities.map { it.name })
        assertEquals("Centre, Burkina Faso", cities[0].subtitle)
        assertEquals("Burkina Faso", cities[1].subtitle)
        assertEquals(emptyList<WeatherCity>(), OpenMeteo.parseCities("""{"generationtime_ms":0.3}"""))
        try {
            OpenMeteo.parseCities("<html>")
            fail()
        } catch (e: NetworkException) {
            assertEquals(NetworkException.Reason.INVALID_RESPONSE, e.reason)
        }
    }

    @Test
    fun `lecture des previsions, jour incomplet ignore, reponse sans temperature refusee`() {
        val s = OpenMeteo.parseForecast(forecastJson, ouaga, now = 1000)
        assertEquals(27.4, s.temperatureC, 0.0)
        assertEquals(2, s.code)
        assertFalse(s.isDay)
        assertEquals(listOf("2026-11-29", "2026-11-30"), s.days.map { it.date })
        assertEquals(21.2, s.days[0].minC, 0.0)
        assertEquals(1000, s.fetchedAt)
        try {
            OpenMeteo.parseForecast("""{"current":{"weather_code":1}}""", ouaga, 0)
            fail()
        } catch (e: NetworkException) {
            assertEquals(NetworkException.Reason.INVALID_RESPONSE, e.reason)
        }
    }

    @Test
    fun `codes meteo de l'OMM classes`() {
        assertEquals(WeatherKind.CLEAR, WeatherCodes.kind(0))
        assertEquals(WeatherKind.PARTLY_CLOUDY, WeatherCodes.kind(2))
        assertEquals(WeatherKind.CLOUDY, WeatherCodes.kind(3))
        assertEquals(WeatherKind.FOG, WeatherCodes.kind(45))
        assertEquals(WeatherKind.DRIZZLE, WeatherCodes.kind(53))
        assertEquals(WeatherKind.RAIN, WeatherCodes.kind(81))
        assertEquals(WeatherKind.SNOW, WeatherCodes.kind(73))
        assertEquals(WeatherKind.STORM, WeatherCodes.kind(95))
        assertEquals(WeatherKind.UNKNOWN, WeatherCodes.kind(42))
    }

    // ------------------------------------------------------------------ dépôt (faux réseau)

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dir = File(System.getProperty("java.io.tmpdir"), "meteo-test-${System.nanoTime()}")

    @After
    fun tearDown() {
        scope.cancel()
        dir.deleteRecursively()
    }

    private class FakeHttp : HttpGet {
        val calls = mutableListOf<String>()
        var failure: NetworkException.Reason? = null
        var body = ""
        override fun get(url: String, maxBytes: Int): String {
            calls += url
            failure?.let { throw NetworkException(it) }
            return if (url.contains("geocoding")) """{"results":[{"name":"Ouagadougou","latitude":12.36566,"longitude":-1.53388,"country":"Burkina Faso"}]}""" else body
        }
    }

    private fun repo(http: HttpGet, clock: () -> Long) = WeatherRepository(
        PreferenceDataStoreFactory.create(scope = scope) { File(dir, "weather.preferences_pb") },
        http,
        clock,
    )

    @Test
    fun `aucune requete tant que la meteo est desactivee`() = runBlocking {
        val http = FakeHttp()
        val r = repo(http) { 0L }
        assertEquals(emptyList<WeatherCity>(), r.search("Ouagadougou"))
        r.refresh(force = true)
        assertFalse(r.current().enabled)
        assertTrue("Aucun appel réseau : ${http.calls}", http.calls.isEmpty())
    }

    @Test
    fun `une requete par heure au plus, cache conserve en cas d'erreur, effacement complet`() = runBlocking {
        val http = FakeHttp().apply { body = forecastJson }
        var now = 1_000_000L
        val r = repo(http) { now }
        r.setEnabled(true)
        val city = r.search("Ouaga").single()
        assertEquals(1, http.calls.size)
        r.setCity(city) // actualisation immédiate
        assertEquals(2, http.calls.size)
        assertEquals(27.4, r.current().snapshot!!.temperatureC, 0.0)

        now += 30 * 60 * 1000L
        r.refresh()
        assertEquals("Cache frais : pas de nouvel appel", 2, http.calls.size)

        now += 31 * 60 * 1000L
        http.failure = NetworkException.Reason.NETWORK
        r.refresh()
        assertEquals(3, http.calls.size)
        val s = r.current()
        assertEquals(NetworkException.Reason.NETWORK, s.lastError)
        assertEquals("Dernières données conservées", 27.4, s.snapshot!!.temperatureC, 0.0)

        r.setEnabled(false)
        r.refresh(force = true)
        assertEquals("Désactivée : plus aucun appel", 3, http.calls.size)

        r.clear()
        val cleared = r.current()
        assertFalse(cleared.enabled)
        assertNull(cleared.city)
        assertNull(cleared.snapshot)
    }
}
