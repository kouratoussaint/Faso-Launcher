package org.fasolauncher.app.core.weather

import androidx.annotation.StringRes
import java.net.URLEncoder
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.fasolauncher.app.R

/*
 * Météo facultative (lot V2) — fournisseur Open-Meteo (https://open-meteo.com) :
 * sans clé ni compte, gratuit pour un usage non commercial, données sous licence CC BY 4.0.
 *
 * Données envoyées, UNIQUEMENT si l'utilisateur a activé la météo :
 * - le nom de ville qu'il tape (recherche, API de géocodage) ;
 * - les coordonnées de la ville choisie, arrondies à 0,01° (≈ 1 km), pour les prévisions.
 * Aucune position de l'appareil n'est lue (pas d'autorisation de localisation).
 */

/** Ville choisie par l'utilisateur (centre-ville donné par le géocodage, pas sa position). */
@Serializable
data class WeatherCity(
    val name: String,
    val region: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
) {
    val subtitle: String get() = listOfNotNull(region, country).distinct().joinToString(", ")
}

@Serializable
data class DayForecast(val date: String, val code: Int, val minC: Double, val maxC: Double)

/** Dernières données reçues, conservées en cache local. */
@Serializable
data class WeatherSnapshot(
    val city: WeatherCity,
    val temperatureC: Double,
    val code: Int,
    val isDay: Boolean,
    val days: List<DayForecast>,
    val fetchedAt: Long,
)

/** Catégories d'affichage des codes météo de l'OMM utilisés par Open-Meteo. */
enum class WeatherKind { CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM, UNKNOWN }

object WeatherCodes {
    fun kind(code: Int): WeatherKind = when (code) {
        0 -> WeatherKind.CLEAR
        1, 2 -> WeatherKind.PARTLY_CLOUDY
        3 -> WeatherKind.CLOUDY
        45, 48 -> WeatherKind.FOG
        51, 53, 55, 56, 57 -> WeatherKind.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherKind.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherKind.SNOW
        95, 96, 99 -> WeatherKind.STORM
        else -> WeatherKind.UNKNOWN
    }

    @StringRes
    fun label(code: Int): Int = when (kind(code)) {
        WeatherKind.CLEAR -> R.string.wx_clear
        WeatherKind.PARTLY_CLOUDY -> R.string.wx_partly
        WeatherKind.CLOUDY -> R.string.wx_cloudy
        WeatherKind.FOG -> R.string.wx_fog
        WeatherKind.DRIZZLE -> R.string.wx_drizzle
        WeatherKind.RAIN -> R.string.wx_rain
        WeatherKind.SNOW -> R.string.wx_snow
        WeatherKind.STORM -> R.string.wx_storm
        WeatherKind.UNKNOWN -> R.string.wx_unknown
    }
}

class WeatherException(val reason: Reason, val httpCode: Int? = null) : Exception(if (httpCode != null) "${reason.name} (HTTP $httpCode)" else reason.name) {
    enum class Reason { NETWORK, SERVICE, INVALID_RESPONSE }
}

object OpenMeteo {
    const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
    const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
    const val MAX_QUERY = 80

    private val json = Json { ignoreUnknownKeys = true }

    /** Coordonnée arrondie à 0,01° (≈ 1 km), séparateur décimal point quelle que soit la langue. */
    fun coordinate(value: Double): String = String.format(Locale.ROOT, "%.2f", value)

    fun searchUrl(query: String, language: String = "fr"): String {
        val name = URLEncoder.encode(query.trim().take(MAX_QUERY), "UTF-8")
        return "$GEOCODING_URL?name=$name&count=8&language=$language&format=json"
    }

    fun forecastUrl(city: WeatherCity): String =
        "$FORECAST_URL?latitude=${coordinate(city.latitude)}&longitude=${coordinate(city.longitude)}" +
            "&current=temperature_2m,weather_code,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=3"

    fun parseCities(body: String): List<WeatherCity> {
        val response = try {
            json.decodeFromString(GeoResponse.serializer(), body)
        } catch (_: Exception) {
            throw WeatherException(WeatherException.Reason.INVALID_RESPONSE)
        }
        return response.results.orEmpty()
            .filter { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 && it.name.isNotBlank() }
            .map { WeatherCity(it.name.take(80), it.admin1?.take(80), it.country?.take(80), it.latitude, it.longitude) }
    }

    fun parseForecast(body: String, city: WeatherCity, now: Long): WeatherSnapshot {
        val r = try {
            json.decodeFromString(ForecastResponse.serializer(), body)
        } catch (_: Exception) {
            throw WeatherException(WeatherException.Reason.INVALID_RESPONSE)
        }
        val current = r.current ?: throw WeatherException(WeatherException.Reason.INVALID_RESPONSE)
        val temperature = current.temperature ?: throw WeatherException(WeatherException.Reason.INVALID_RESPONSE)
        val d = r.daily
        val days = if (d == null) {
            emptyList()
        } else {
            d.time.indices.mapNotNull { i ->
                val code = d.code.getOrNull(i) ?: return@mapNotNull null
                val max = d.max.getOrNull(i) ?: return@mapNotNull null
                val min = d.min.getOrNull(i) ?: return@mapNotNull null
                DayForecast(d.time[i], code, min, max)
            }
        }
        return WeatherSnapshot(city, temperature, current.code ?: -1, current.isDay != 0, days, now)
    }

    @Serializable
    private data class GeoResponse(val results: List<GeoResult>? = null)

    @Serializable
    private data class GeoResult(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val country: String? = null,
        val admin1: String? = null,
    )

    @Serializable
    private data class ForecastResponse(val current: Current? = null, val daily: Daily? = null)

    @Serializable
    private data class Current(
        @SerialName("temperature_2m") val temperature: Double? = null,
        @SerialName("weather_code") val code: Int? = null,
        @SerialName("is_day") val isDay: Int = 1,
    )

    @Serializable
    private data class Daily(
        val time: List<String> = emptyList(),
        @SerialName("weather_code") val code: List<Int?> = emptyList(),
        @SerialName("temperature_2m_max") val max: List<Double?> = emptyList(),
        @SerialName("temperature_2m_min") val min: List<Double?> = emptyList(),
    )
}
