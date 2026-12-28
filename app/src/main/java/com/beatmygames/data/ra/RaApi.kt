package com.beatmygames.data.ra

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class RaApiException(message: String) : Exception(message)

class RaApi {
    fun getUserProfile(username: String, apiKey: String): JSONObject =
        getObject("API_GetUserProfile.php", apiKey, mapOf("u" to username))

    fun getGameList(consoleId: Int, apiKey: String): JSONArray =
        getArray("API_GetGameList.php", apiKey, mapOf("i" to consoleId.toString(), "f" to "1"))

    fun getUserCompletionProgress(username: String, apiKey: String, offset: Int, count: Int): JSONObject =
        getObject(
            "API_GetUserCompletionProgress.php",
            apiKey,
            mapOf("u" to username, "o" to offset.toString(), "c" to count.toString())
        )

    fun getGameInfoAndUserProgress(username: String, gameId: Int, apiKey: String): JSONObject =
        getObject(
            "API_GetGameInfoAndUserProgress.php",
            apiKey,
            mapOf("u" to username, "g" to gameId.toString())
        )

    private fun getObject(endpoint: String, apiKey: String, params: Map<String, String>): JSONObject {
        val text = get(endpoint, apiKey, params)
        if (text.isBlank()) throw RaApiException("empty")
        val trimmed = text.trim()
        if (trimmed.startsWith("[")) throw RaApiException("unexpected")
        val json = JSONObject(trimmed)
        val error = json.optString("Error").ifBlank { json.optString("error") }
        if (error.isNotBlank()) throw RaApiException(error)
        return json
    }

    private fun getArray(endpoint: String, apiKey: String, params: Map<String, String>): JSONArray {
        val text = get(endpoint, apiKey, params)
        if (text.isBlank()) throw RaApiException("empty")
        val trimmed = text.trim()
        if (trimmed.startsWith("{")) {
            val json = JSONObject(trimmed)
            val error = json.optString("Error").ifBlank { json.optString("error") }
            throw RaApiException(error.ifBlank { "unexpected" })
        }
        return JSONArray(trimmed)
    }

    private fun get(endpoint: String, apiKey: String, params: Map<String, String>): String {
        val query = buildString {
            append("y=").append(encode(apiKey))
            params.forEach { (key, value) ->
                append('&').append(encode(key)).append('=').append(encode(value))
            }
        }
        val connection = URL("https://retroachievements.org/API/$endpoint?$query")
            .openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "BeatMyGames/1.3")
        val code = connection.responseCode
        val text = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
        if (code == 401 || code == 403) throw RaApiException("unauthorized")
        if (code !in 200..299) throw RaApiException("http_$code")
        return text
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
}
