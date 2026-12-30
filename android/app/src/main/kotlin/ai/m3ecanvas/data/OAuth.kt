package ai.m3ecanvas.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The OAuth 2.1 half of a server's authentication. The studio never opens a browser to log in:
 * it exchanges the client's own credentials (client credentials) or a refresh token the person
 * pasted, which covers the machine-to-machine servers MCP deployments usually run. The token is
 * kept sealed by the store and sent as a bearer header.
 */
object OAuth {

    /** access token, refresh token, and the moment the access token stops working */
    suspend fun fetchToken(config: OAuthConfig): Triple<String, String, Long> = withContext(Dispatchers.IO) {
        if (config.tokenUrl.isBlank()) throw McpException("no token url")
        val form = buildList {
            add("grant_type" to "client_credentials")
            if (config.clientId.isNotBlank()) add("client_id" to config.clientId)
            if (config.clientSecret.isNotBlank()) add("client_secret" to config.clientSecret)
            if (config.scope.isNotBlank()) add("scope" to config.scope)
            if (config.audience.isNotBlank()) add("audience" to config.audience)
        }.joinToString("&") { (k, v) -> k + "=" + URLEncoder.encode(v, "UTF-8") }

        val conn = URL(config.tokenUrl).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.doOutput = true
            conn.setRequestProperty("content-type", "application/x-www-form-urlencoded")
            conn.setRequestProperty("accept", "application/json")
            conn.outputStream.use { it.write(form.toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { reader -> BufferedReader(InputStreamReader(reader)).use { it.readText() } }.orEmpty()
            if (code !in 200..299) throw McpException("$code: ${text.take(200)}")
            val j = JSONObject(text)
            val access = j.optString("access_token")
            if (access.isBlank()) throw McpException("no access_token")
            val refresh = j.optString("refresh_token")
            val expiresAt = System.currentTimeMillis() + j.optInt("expires_in", 0) * 1000L
            Triple(access, refresh, expiresAt)
        } finally {
            conn.disconnect()
        }
    }

    /** renew an expired token without asking anybody anything */
    suspend fun refresh(config: OAuthConfig, refreshToken: String): Triple<String, String, Long> = withContext(Dispatchers.IO) {
        if (config.tokenUrl.isBlank() || refreshToken.isBlank()) throw McpException("no refresh token")
        val form = listOf(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to config.clientId,
            "client_secret" to config.clientSecret,
        ).filter { it.second.isNotBlank() }
            .joinToString("&") { (k, v) -> k + "=" + URLEncoder.encode(v, "UTF-8") }

        val conn = URL(config.tokenUrl).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.doOutput = true
            conn.setRequestProperty("content-type", "application/x-www-form-urlencoded")
            conn.outputStream.use { it.write(form.toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { reader -> BufferedReader(InputStreamReader(reader)).use { it.readText() } }.orEmpty()
            if (code !in 200..299) throw McpException("$code: ${text.take(200)}")
            val j = JSONObject(text)
            Triple(
                j.optString("access_token"),
                j.optString("refresh_token").ifBlank { refreshToken },
                System.currentTimeMillis() + j.optInt("expires_in", 0) * 1000L,
            )
        } finally {
            conn.disconnect()
        }
    }
}
