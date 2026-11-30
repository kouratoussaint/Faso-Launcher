package org.fasolauncher.app.core.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Erreur d'accès à un service en ligne facultatif (météo, packs). */
class NetworkException(val reason: Reason, val httpCode: Int? = null) :
    Exception(if (httpCode != null) "${reason.name} (HTTP $httpCode)" else reason.name) {
    enum class Reason { NETWORK, SERVICE, INVALID_RESPONSE }
}

/** Accès réseau minimal : HTTPS uniquement, délais courts, taille de réponse bornée, aucun cookie. */
interface HttpGet {
    /** Corps de la réponse 200 ; lève [NetworkException] sinon. */
    fun get(url: String, maxBytes: Int = DEFAULT_MAX_BYTES): String

    companion object {
        const val DEFAULT_MAX_BYTES = 256 * 1024
    }
}

class HttpsGet(private val userAgent: String) : HttpGet {
    override fun get(url: String, maxBytes: Int): String {
        require(url.startsWith("https://")) { "HTTPS obligatoire" }
        val connection = try {
            URL(url).openConnection() as HttpsURLConnection
        } catch (_: IOException) {
            throw NetworkException(NetworkException.Reason.NETWORK)
        }
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.useCaches = false
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw NetworkException(NetworkException.Reason.SERVICE, code)
            return connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > maxBytes) throw NetworkException(NetworkException.Reason.INVALID_RESPONSE)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } catch (e: NetworkException) {
            throw e
        } catch (_: IOException) {
            throw NetworkException(NetworkException.Reason.NETWORK)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
