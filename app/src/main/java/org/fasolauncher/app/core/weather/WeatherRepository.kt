package org.fasolauncher.app.core.weather

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.fasolauncher.app.core.net.HttpGet
import org.fasolauncher.app.core.net.HttpsGet
import org.fasolauncher.app.core.net.NetworkException

/** État affiché par le widget et l'écran de réglages. */
data class WeatherState(
    val enabled: Boolean = false,
    val city: WeatherCity? = null,
    val snapshot: WeatherSnapshot? = null,
    val refreshing: Boolean = false,
    val lastError: NetworkException.Reason? = null,
)

private val Context.weatherStore: DataStore<Preferences> by preferencesDataStore(name = "weather")

/**
 * Météo facultative, désactivée par défaut. Aucune requête tant que l'utilisateur ne l'a pas
 * activée et n'a pas choisi de ville ; actualisation au plus une fois par [MAX_AGE_MS], seulement
 * lorsque le widget est affiché (aucun travail en arrière-plan).
 */
class WeatherRepository(
    private val store: DataStore<Preferences>,
    private val http: HttpGet,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    constructor(context: Context, userAgent: String) : this(context.applicationContext.weatherStore, HttpsGet(userAgent))

    private object Keys {
        val enabled = booleanPreferencesKey("enabled")
        val city = stringPreferencesKey("city")
        val snapshot = stringPreferencesKey("snapshot")
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val transient = MutableStateFlow(false to (null as NetworkException.Reason?))

    val state: Flow<WeatherState> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .combine(transient) { prefs, (refreshing, error) ->
            WeatherState(
                enabled = prefs[Keys.enabled] ?: false,
                city = prefs[Keys.city]?.let { decode(WeatherCity.serializer(), it) },
                snapshot = prefs[Keys.snapshot]?.let { decode(WeatherSnapshot.serializer(), it) },
                refreshing = refreshing,
                lastError = error,
            )
        }

    private fun <T> decode(serializer: kotlinx.serialization.KSerializer<T>, text: String): T? =
        runCatching { json.decodeFromString(serializer, text) }.getOrNull()

    suspend fun current(): WeatherState = state.first()

    suspend fun setEnabled(enabled: Boolean) {
        store.edit { it[Keys.enabled] = enabled }
        if (!enabled) transient.value = false to null
    }

    /** Recherche de villes (requiert l'activation préalable). */
    suspend fun search(query: String): List<WeatherCity> {
        if (!current().enabled || query.trim().length < 2) return emptyList()
        return withContext(Dispatchers.IO) { OpenMeteo.parseCities(http.get(OpenMeteo.searchUrl(query))) }
    }

    suspend fun setCity(city: WeatherCity) {
        store.edit {
            it[Keys.city] = json.encodeToString(WeatherCity.serializer(), city)
            it.remove(Keys.snapshot)
        }
        transient.value = false to null
        refresh(force = true)
    }

    /** Désactive la météo et efface la ville et le cache. */
    suspend fun clear() {
        store.edit { it.clear() }
        transient.value = false to null
    }

    /**
     * Actualise si la météo est activée, une ville choisie et le cache plus ancien que [MAX_AGE_MS]
     * (ou si [force]). En cas d'erreur, le cache est conservé et l'erreur exposée.
     */
    suspend fun refresh(force: Boolean = false) {
        mutex.withLock {
            val s = current()
            val city = s.city ?: return
            if (!s.enabled) return
            val snapshot = s.snapshot
            val fresh = snapshot != null && snapshot.city == city && clock() - snapshot.fetchedAt < MAX_AGE_MS
            if (fresh && !force) return
            transient.value = true to null
            try {
                val body = withContext(Dispatchers.IO) { http.get(OpenMeteo.forecastUrl(city)) }
                val result = OpenMeteo.parseForecast(body, city, clock())
                store.edit { it[Keys.snapshot] = json.encodeToString(WeatherSnapshot.serializer(), result) }
                transient.value = false to null
            } catch (e: NetworkException) {
                transient.value = false to e.reason
            }
        }
    }

    companion object {
        const val MAX_AGE_MS = 60 * 60 * 1000L

        /** Au-delà, les données sont signalées comme anciennes. */
        const val STALE_MS = 3 * 60 * 60 * 1000L
    }
}
